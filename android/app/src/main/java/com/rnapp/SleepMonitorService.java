package com.rnapp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.modules.core.DeviceEventManagerModule;
import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.WritableMap;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import android.os.Environment;

public class SleepMonitorService extends Service {
  private static final String TAG = "SleepMonitorService";
  public static final String ACTION_START = "com.rnapp.action.START_SLEEP_MONITORING";
  public static final String ACTION_STOP = "com.rnapp.action.STOP_SLEEP_MONITORING";
  private static final String CHANNEL_ID = "sleep_monitor_channel";
  private static final int NOTIFICATION_ID = 1212;
  private static final int MONITOR_DURATION = 60; // 默认60秒
  private int currentDuration = MONITOR_DURATION;
  private static final String PREFS_NAME = "SleepMonitorPrefs";
  private static final String KEY_START_TIME = "monitoring_start_time";
  private static final String KEY_IS_MONITORING = "is_monitoring";
  private static final String KEY_DURATION = "monitoring_duration";

  // 音频录制参数
  private static final int SAMPLE_RATE = 44100;
  private static final int CHANNELS = AudioFormat.CHANNEL_IN_MONO;
  private static final int AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT;
  private static final int BUFFER_SIZE = getBufferSize();
  
  private static int getBufferSize() {
    int minBufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNELS, AUDIO_FORMAT);
    return (minBufferSize > 0) ? minBufferSize : 4096;
  }

  private final Handler handler = new Handler(Looper.getMainLooper());
  private int countdownSeconds = MONITOR_DURATION;
  private static ReactApplicationContext staticReactContext;
  
  private AudioRecord audioRecord;
  private Thread recordingThread;
  private boolean isRecording = false;
  private File audioFile;
  private PowerManager.WakeLock wakeLock;
  private SharedPreferences prefs;
  private long monitoringStartTime = -1;

  private final Runnable countdownRunnable = new Runnable() {
    @Override
    public void run() {
      if (countdownSeconds > 0) {
        int elapsedSeconds = currentDuration - countdownSeconds;
        Log.i(TAG, "倒计时: " + countdownSeconds + " 秒, 已监测: " + elapsedSeconds + " 秒");
        sendCountdownEvent(countdownSeconds, elapsedSeconds);
        countdownSeconds--;
        handler.postDelayed(this, 1000); // 每秒更新一次
      } else {
        Log.i(TAG, "监测时间已结束");
        handleMonitoringComplete();
      }
    }
  };

  public static void setReactContext(ReactApplicationContext context) {
    staticReactContext = context;
  }

  @Override
  public void onCreate() {
    super.onCreate();
    createNotificationChannel();
    prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
  }

  @Override
  public int onStartCommand(Intent intent, int flags, int startId) {
    boolean wasStopped = intent != null && intent.getBooleanExtra("from_restart", false);
    
    if (intent != null && ACTION_STOP.equals(intent.getAction())) {
      Log.i(TAG, "收到停止监测命令");
      stopMonitoring();
      stopForeground(true);
      stopSelf();
      return START_NOT_STICKY;
    }

    if (intent != null && intent.hasExtra("duration")) {
      currentDuration = intent.getIntExtra("duration", MONITOR_DURATION);
      Log.i(TAG, "设置监测时长: " + currentDuration + " 秒");
    }

    if (wasStopped) {
      Log.i(TAG, "服务被系统重启，恢复监测状态");
      restoreMonitoringState();
    } else {
      Notification notification = buildNotification();
      startForeground(NOTIFICATION_ID, notification);
      startMonitoring();
    }
    return START_STICKY;
  }

  @Override
  public void onDestroy() {
    super.onDestroy();
    stopMonitoring();
    releaseAudioResources();
    releaseWakeLock();
  }

  @Nullable
  @Override
  public IBinder onBind(Intent intent) {
    return null;
  }

  private void startMonitoring() {
    Log.i(TAG, "启动睡眠监测服务");
    countdownSeconds = currentDuration;
    monitoringStartTime = System.currentTimeMillis();
    
    saveMonitoringState(true, monitoringStartTime, currentDuration);
    
    handler.removeCallbacks(countdownRunnable);
    
    acquireWakeLock();
    
    try {
      startAudioRecording();
    } catch (Exception e) {
      Log.e(TAG, "启动录音失败: ", e);
      releaseWakeLock();
      sendErrorEvent("启动录音失败: " + e.getMessage());
      return;
    }
    
    handler.post(countdownRunnable);
    
    sendMonitoringStateEvent(true, 0);
  }

  private void stopMonitoring() {
    Log.i(TAG, "停止睡眠监测服务");
    handler.removeCallbacks(countdownRunnable);
    stopAudioRecording();
    releaseWakeLock();
    saveMonitoringState(false, -1, MONITOR_DURATION);
    sendMonitoringStateEvent(false, 0);
  }

  private void saveMonitoringState(boolean isMonitoring, long startTime, int duration) {
    if (prefs != null) {
      prefs.edit()
          .putBoolean(KEY_IS_MONITORING, isMonitoring)
          .putLong(KEY_START_TIME, startTime)
          .putInt(KEY_DURATION, duration)
          .apply();
      Log.i(TAG, "保存监测状态: isMonitoring=" + isMonitoring + ", startTime=" + startTime + ", duration=" + duration);
    }
  }

  private void restoreMonitoringState() {
    if (prefs != null) {
      boolean isMonitoring = prefs.getBoolean(KEY_IS_MONITORING, false);
      long startTime = prefs.getLong(KEY_START_TIME, -1);
      int duration = prefs.getInt(KEY_DURATION, MONITOR_DURATION);
      
      if (isMonitoring && startTime > 0) {
        long elapsedSeconds = (System.currentTimeMillis() - startTime) / 1000;
        long remainingSeconds = duration - elapsedSeconds;
        
        Log.i(TAG, "恢复监测状态: 已监测 " + elapsedSeconds + " 秒, 剩余 " + remainingSeconds + " 秒, 总时长 " + duration + " 秒");
        
        if (remainingSeconds > 0) {
          currentDuration = duration;
          monitoringStartTime = startTime;
          countdownSeconds = (int) remainingSeconds;
          
          acquireWakeLock();
          startAudioRecording();
          
          Notification notification = buildNotification();
          startForeground(NOTIFICATION_ID, notification);
          
          handler.post(countdownRunnable);
          sendMonitoringStateEvent(true, (int) elapsedSeconds);
        } else {
          saveMonitoringState(false, -1, MONITOR_DURATION);
          stopSelf();
        }
      } else {
        stopSelf();
      }
    }
  }

  public static boolean isMonitoring(Context context) {
    SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    return prefs.getBoolean(KEY_IS_MONITORING, false);
  }

  public static long getMonitoringStartTime(Context context) {
    SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    return prefs.getLong(KEY_START_TIME, -1);
  }

  private void sendMonitoringStateEvent(boolean isMonitoring, int elapsedSeconds) {
    if (staticReactContext != null) {
      WritableMap params = Arguments.createMap();
      params.putBoolean("isMonitoring", isMonitoring);
      params.putInt("elapsedSeconds", elapsedSeconds);
      staticReactContext
          .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter.class)
          .emit("onMonitoringStateChanged", params);
    }
  }

  private void acquireWakeLock() {
    if (wakeLock == null) {
      PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
      wakeLock = powerManager.newWakeLock(
          PowerManager.PARTIAL_WAKE_LOCK,
          "SleepMonitorService::RecordingWakeLock"
      );
    }
    if (!wakeLock.isHeld()) {
      wakeLock.acquire(currentDuration * 1000L + 10000L);
      Log.i(TAG, "WakeLock 已获取");
    }
  }

  private void releaseWakeLock() {
    if (wakeLock != null && wakeLock.isHeld()) {
      wakeLock.release();
      Log.i(TAG, "WakeLock 已释放");
    }
  }

  private void handleMonitoringComplete() {
    Log.i(TAG, "监测完成，停止录音");
    stopAudioRecording();
    saveMonitoringState(false, -1, MONITOR_DURATION);
    releaseWakeLock();
    stopForeground(true);
    stopSelf();
  }

  private void createTempFileAndLog(String reason) {
    try {
      // 创建外部存储目录（可访问的位置）
      File documentsDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "SleepMonitor");
      
      if (!documentsDir.exists()) {
        boolean created = documentsDir.mkdirs();
        if (!created) {
          Log.e(TAG, "无法创建外部存储目录");
          // 如果无法访问外部存储，使用缓存目录作为备选
          documentsDir = new File(getCacheDir(), "SleepMonitor");
          documentsDir.mkdirs();
        }
      }
      
      SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
      String timestamp = sdf.format(new Date());
      String filename = "sleep_monitor_" + reason + "_" + timestamp + ".txt";
      File monitorFile = new File(documentsDir, filename);
      
      FileWriter writer = new FileWriter(monitorFile);
      writer.write("睡眠监测记录\n");
      writer.write("原因: " + reason + "\n");
      writer.write("时间: " + new Date() + "\n");
      writer.close();
      
      String filePath = monitorFile.getAbsolutePath();
      Log.i(TAG, "监测文件已创建: " + filePath);
      sendFilePathEvent(filePath);
    } catch (IOException e) {
      Log.e(TAG, "创建监测文件失败: ", e);
      sendErrorEvent("创建文件失败: " + e.getMessage());
    }
  }

  private void sendCountdownEvent(int remainingSeconds, int elapsedSeconds) {
    if (staticReactContext != null) {
      WritableMap params = Arguments.createMap();
      params.putInt("remaining", remainingSeconds);
      params.putInt("elapsed", elapsedSeconds);
      staticReactContext
          .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter.class)
          .emit("onCountdownUpdate", params);
    }
  }

  private void sendFilePathEvent(String filePath) {
    if (staticReactContext != null) {
      staticReactContext
          .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter.class)
          .emit("onMonitoringComplete", filePath);
    }
  }

  private void sendErrorEvent(String errorMessage) {
    if (staticReactContext != null) {
      staticReactContext
          .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter.class)
          .emit("onMonitoringError", errorMessage);
    }
  }

  public static File getMonitoringFilesDir() {
    return new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "SleepMonitor");
  }

  private Notification buildNotification() {
    return new NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle("睡眠监测")
        .setContentText("后台持续监测用户睡眠")
        .setSmallIcon(R.mipmap.ic_launcher)
        .setOngoing(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .build();
  }

  private void createNotificationChannel() {
    NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
    if (notificationManager == null) {
      return;
    }
    NotificationChannel channel = new NotificationChannel(
        CHANNEL_ID,
        "睡眠监测通道",
        NotificationManager.IMPORTANCE_LOW);
    channel.setDescription("保持睡眠监测服务在后台运行");
    notificationManager.createNotificationChannel(channel);
  }

  /**
   * 启动音频录制
   */
  private void startAudioRecording() {
    try {
      // 创建输出文件（PCM格式）
      File audioDir = new File(
          Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
          "SleepMonitor"
      );
      if (!audioDir.exists()) {
        audioDir.mkdirs();
      }

      SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
      String timestamp = sdf.format(new Date());
      audioFile = new File(audioDir, "sleep_recording_" + timestamp + ".wav");

      // 初始化AudioRecord
      audioRecord = new AudioRecord(
          MediaRecorder.AudioSource.MIC,
          SAMPLE_RATE,
          CHANNELS,
          AUDIO_FORMAT,
          BUFFER_SIZE
      );

      // 启动录音
      audioRecord.startRecording();
      isRecording = true;

      // 在后台线程中录制音频
      recordingThread = new Thread(() -> recordAudio(audioFile), "AudioRecordingThread");
      recordingThread.start();

      Log.i(TAG, "音频录制已启动: " + audioFile.getAbsolutePath());
    } catch (Exception e) {
      Log.e(TAG, "启动音频录制失败: ", e);
      releaseAudioResources();
      sendErrorEvent("启动录音失败: " + e.getMessage());
    }
  }

  /**
   * 停止音频录制
   */
  private void stopAudioRecording() {
    try {
      isRecording = false;

      if (audioRecord != null) {
        if (audioRecord.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
          audioRecord.stop();
        }
      }

      // 等待录制线程完成
      if (recordingThread != null) {
        try {
          recordingThread.join(5000); // 最多等待5秒
        } catch (InterruptedException e) {
          Log.w(TAG, "等待录制线程中断: ", e);
        }
      }

      Log.i(TAG, "音频录制已停止");
      if (audioFile != null && audioFile.exists()) {
        sendFilePathEvent(audioFile.getAbsolutePath());
      }
    } catch (Exception e) {
      Log.e(TAG, "停止音频录制失败: ", e);
    } finally {
      releaseAudioResources();
    }
  }

  /**
   * 后台线程中的录音处理
   */
  private void recordAudio(File outputFile) {
    try {
      // 临时PCM文件
      File tempPcmFile = new File(outputFile.getParent(), outputFile.getName().replace(".wav", ".pcm"));

      try (FileOutputStream fos = new FileOutputStream(tempPcmFile)) {
        byte[] buffer = new byte[BUFFER_SIZE];

        while (isRecording && audioRecord != null) {
          int read = audioRecord.read(buffer, 0, BUFFER_SIZE);
          if (read > 0) {
            fos.write(buffer, 0, read);
          }
        }
      }

      // PCM转换为WAV格式
      Log.i(TAG, "开始转换PCM为WAV格式");
      boolean success = WavFileWriter.convertPcmToWav(
          tempPcmFile,
          outputFile,
          SAMPLE_RATE,
          CHANNELS == AudioFormat.CHANNEL_IN_STEREO ? 2 : 1, // 根据实际声道数
          16  // 16-bit
      );

      if (success) {
        Log.i(TAG, "WAV文件创建成功: " + outputFile.getAbsolutePath());
        // 删除临时PCM文件
        if (tempPcmFile.exists()) {
          tempPcmFile.delete();
        }
      } else {
        Log.e(TAG, "WAV文件创建失败");
        if (outputFile.exists()) {
          outputFile.delete();
        }
      }
    } catch (Exception e) {
      Log.e(TAG, "录音处理失败: ", e);
    }
  }

  /**
   * 释放音频资源
   */
  private void releaseAudioResources() {
    try {
      if (audioRecord != null) {
        audioRecord.release();
        audioRecord = null;
      }
      isRecording = false;
    } catch (Exception e) {
      Log.e(TAG, "释放音频资源失败: ", e);
    }
  }
}
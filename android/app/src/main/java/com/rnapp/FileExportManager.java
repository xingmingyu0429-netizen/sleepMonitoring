package com.rnapp;

import android.content.Context;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * 文件导出管理器 - 处理睡眠监测文件的导出和管理
 */
public class FileExportManager {
  private static final String TAG = "FileExportManager";
  private static final String APP_FOLDER = "SleepMonitor";

  /**
   * 获取监测文件存储目录
   */
  public static File getMonitoringDirectory() {
    File dir = new File(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
        APP_FOLDER
    );
    if (!dir.exists()) {
      dir.mkdirs();
    }
    return dir;
  }

  /**
   * 获取所有监测文件列表（包括WAV音频和日志）
   */
  public static List<File> getMonitoringFiles() {
    List<File> files = new ArrayList<>();
    File dir = getMonitoringDirectory();
    
    if (dir.exists() && dir.isDirectory()) {
      File[] fileList = dir.listFiles((file) -> 
          file.getName().endsWith(".wav") || file.getName().endsWith(".txt")
      );
      if (fileList != null) {
        for (File file : fileList) {
          files.add(file);
        }
      }
    }
    
    return files;
  }

  /**
   * 获取文件信息（用于展示给用户）
   */
  public static String getFileInfo(File file) {
    if (file == null || !file.exists()) {
      return null;
    }
    
    return file.getName() + " (" + formatFileSize(file.length()) + ")";
  }

  /**
   * 格式化文件大小
   */
  public static String formatFileSize(long bytes) {
    if (bytes <= 0) {
      return "0 B";
    }
    
    final String[] units = new String[]{"B", "KB", "MB", "GB"};
    int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
    
    return String.format("%.2f %s", bytes / Math.pow(1024, digitGroups), units[digitGroups]);
  }

  /**
   * 删除文件
   */
  public static boolean deleteFile(File file) {
    if (file != null && file.exists()) {
      return file.delete();
    }
    return false;
  }

  /**
   * 清空所有监测文件
   */
  public static void clearAllFiles() {
    List<File> files = getMonitoringFiles();
    for (File file : files) {
      if (!deleteFile(file)) {
        Log.w(TAG, "无法删除文件: " + file.getAbsolutePath());
      }
    }
  }

  /**
   * 导出文件到指定路径（通常用于云同步或备份）
   */
  public static boolean exportFile(File sourceFile, File destFile) {
    if (sourceFile == null || !sourceFile.exists()) {
      Log.e(TAG, "源文件不存在: " + (sourceFile != null ? sourceFile.getAbsolutePath() : "null"));
      return false;
    }

    try {
      // 确保目标目录存在
      File destDir = destFile.getParentFile();
      if (destDir != null && !destDir.exists()) {
        destDir.mkdirs();
      }

      // 复制文件
      try (FileInputStream fis = new FileInputStream(sourceFile);
           FileOutputStream fos = new FileOutputStream(destFile)) {
        byte[] buffer = new byte[1024];
        int length;
        while ((length = fis.read(buffer)) > 0) {
          fos.write(buffer, 0, length);
        }
      }

      Log.i(TAG, "文件导出成功: " + destFile.getAbsolutePath());
      return true;
    } catch (IOException e) {
      Log.e(TAG, "文件导出失败: ", e);
      return false;
    }
  }

  /**
   * 批量导出文件
   */
  public static int exportAllFiles(File destDirectory) {
    if (!destDirectory.exists()) {
      destDirectory.mkdirs();
    }

    List<File> files = getMonitoringFiles();
    int successCount = 0;

    for (File file : files) {
      File destFile = new File(destDirectory, file.getName());
      if (exportFile(file, destFile)) {
        successCount++;
      }
    }

    Log.i(TAG, "批量导出完成: " + successCount + "/" + files.size() + " 文件");
    return successCount;
  }

  /**
   * 获取所有文件的总大小
   */
  public static long getTotalFileSize() {
    List<File> files = getMonitoringFiles();
    long totalSize = 0;

    for (File file : files) {
      totalSize += file.length();
    }

    return totalSize;
  }

  /**
   * 获取文件的MIME类型
   */
  public static String getFileMimeType(File file) {
    if (file == null) {
      return "application/octet-stream";
    }
    
    String name = file.getName().toLowerCase();
    if (name.endsWith(".wav")) {
      return "audio/wav";
    } else if (name.endsWith(".txt")) {
      return "text/plain";
    }
    return "application/octet-stream";
  }

  /**
   * 判断文件是否为音频文件
   */
  public static boolean isAudioFile(File file) {
    if (file == null) {
      return false;
    }
    String name = file.getName().toLowerCase();
    return name.endsWith(".wav") || name.endsWith(".mp3") || name.endsWith(".m4a");
  }

  /**
   * 获取文件类型
   */
  public static String getFileType(File file) {
    if (file == null) {
      return "unknown";
    }
    if (isAudioFile(file)) {
      return "audio";
    } else if (file.getName().toLowerCase().endsWith(".txt")) {
      return "text";
    }
    return "unknown";
  }
}

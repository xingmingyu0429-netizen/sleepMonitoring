package com.rnapp;

import android.content.Intent;
import androidx.core.content.ContextCompat;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactContextBaseJavaModule;
import com.facebook.react.bridge.ReactMethod;
import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.bridge.Arguments;
import com.facebook.react.modules.core.DeviceEventManagerModule;

public class SleepMonitorModule extends ReactContextBaseJavaModule {
  private final ReactApplicationContext reactContext;

  public SleepMonitorModule(ReactApplicationContext reactContext) {
    super(reactContext);
    this.reactContext = reactContext;
    SleepMonitorService.setReactContext(reactContext);
  }

  @Override
  public String getName() {
    return "SleepMonitorModule";
  }

  @ReactMethod
  public void startSleepMonitoring(int duration) {
    Intent intent = new Intent(reactContext, SleepMonitorService.class);
    intent.setAction(SleepMonitorService.ACTION_START);
    intent.putExtra("duration", duration);
    ContextCompat.startForegroundService(reactContext, intent);
  }

  @ReactMethod
  public void stopSleepMonitoring() {
    Intent intent = new Intent(reactContext, SleepMonitorService.class);
    intent.setAction(SleepMonitorService.ACTION_STOP);
    reactContext.startService(intent);
  }

  @ReactMethod
  public void getMonitoringInfo(Promise promise) {
    try {
      boolean isMonitoring = SleepMonitorService.isMonitoring(reactContext);
      long startTime = SleepMonitorService.getMonitoringStartTime(reactContext);
      long elapsedSeconds = 0;
      
      if (isMonitoring && startTime > 0) {
        elapsedSeconds = (System.currentTimeMillis() - startTime) / 1000;
      }
      
      WritableMap result = Arguments.createMap();
      result.putBoolean("isMonitoring", isMonitoring);
      result.putDouble("elapsedSeconds", elapsedSeconds);
      
      promise.resolve(result);
    } catch (Exception e) {
      promise.reject("ERROR", e.getMessage());
    }
  }

  @ReactMethod
  public void addListener(String eventName) {
  }

  @ReactMethod
  public void removeListeners(Integer count) {
  }
}
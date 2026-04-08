package com.rnapp;

import androidx.annotation.NonNull;

import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactContextBaseJavaModule;
import com.facebook.react.bridge.ReactMethod;
import com.facebook.react.bridge.WritableArray;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.bridge.Arguments;

import java.io.File;
import java.util.List;

/**
 * React Native 模块 - 提供文件管理和导出功能
 */
public class MonitoringFileModule extends ReactContextBaseJavaModule {
  private static final String NAME = "MonitoringFileModule";

  public MonitoringFileModule(ReactApplicationContext reactContext) {
    super(reactContext);
  }

  @Override
  @NonNull
  public String getName() {
    return NAME;
  }

  /**
   * 获取所有监测文件列表
   */
  @ReactMethod
  public void getMonitoringFiles(Promise promise) {
    try {
      List<File> files = FileExportManager.getMonitoringFiles();
      WritableArray array = Arguments.createArray();

      for (File file : files) {
        WritableMap map = Arguments.createMap();
        map.putString("name", file.getName());
        map.putString("path", file.getAbsolutePath());
        map.putDouble("size", file.length());
        map.putDouble("lastModified", file.lastModified());
        map.putString("sizeFormatted", FileExportManager.formatFileSize(file.length()));
        map.putString("type", FileExportManager.getFileType(file));
        map.putString("mimeType", FileExportManager.getFileMimeType(file));
        array.pushMap(map);
      }

      promise.resolve(array);
    } catch (Exception e) {
      promise.reject("ERROR", "获取文件列表失败: " + e.getMessage());
    }
  }

  /**
   * 获取监测文件目录路径
   */
  @ReactMethod
  public void getMonitoringDirectory(Promise promise) {
    try {
      File dir = FileExportManager.getMonitoringDirectory();
      promise.resolve(dir.getAbsolutePath());
    } catch (Exception e) {
      promise.reject("ERROR", "获取目录失败: " + e.getMessage());
    }
  }

  /**
   * 删除单个文件
   */
  @ReactMethod
  public void deleteFile(String filePath, Promise promise) {
    try {
      File file = new File(filePath);
      if (FileExportManager.deleteFile(file)) {
        promise.resolve(true);
      } else {
        promise.reject("ERROR", "删除文件失败");
      }
    } catch (Exception e) {
      promise.reject("ERROR", "删除文件异常: " + e.getMessage());
    }
  }

  /**
   * 清空所有文件
   */
  @ReactMethod
  public void clearAllFiles(Promise promise) {
    try {
      FileExportManager.clearAllFiles();
      promise.resolve(true);
    } catch (Exception e) {
      promise.reject("ERROR", "清空文件失败: " + e.getMessage());
    }
  }

  /**
   * 获取所有文件的总大小
   */
  @ReactMethod
  public void getTotalFileSize(Promise promise) {
    try {
      long size = FileExportManager.getTotalFileSize();
      WritableMap map = Arguments.createMap();
      map.putDouble("bytes", size);
      map.putString("formatted", FileExportManager.formatFileSize(size));
      promise.resolve(map);
    } catch (Exception e) {
      promise.reject("ERROR", "获取文件大小失败: " + e.getMessage());
    }
  }

  /**
   * 导出文件到指定路径
   */
  @ReactMethod
  public void exportFile(String sourceFilePath, String destFilePath, Promise promise) {
    try {
      File sourceFile = new File(sourceFilePath);
      File destFile = new File(destFilePath);
      
      if (FileExportManager.exportFile(sourceFile, destFile)) {
        promise.resolve(destFile.getAbsolutePath());
      } else {
        promise.reject("ERROR", "导出文件失败");
      }
    } catch (Exception e) {
      promise.reject("ERROR", "导出文件异常: " + e.getMessage());
    }
  }

  /**
   * 批量导出所有文件到指定目录
   */
  @ReactMethod
  public void exportAllFiles(String destDirectoryPath, Promise promise) {
    try {
      File destDir = new File(destDirectoryPath);
      int successCount = FileExportManager.exportAllFiles(destDir);
      
      WritableMap result = Arguments.createMap();
      result.putInt("successCount", successCount);
      result.putString("destPath", destDir.getAbsolutePath());
      promise.resolve(result);
    } catch (Exception e) {
      promise.reject("ERROR", "批量导出失败: " + e.getMessage());
    }
  }

  /**
   * 获取文件内容（用于预览）
   */
  @ReactMethod
  public void readFileContent(String filePath, Promise promise) {
    try {
      File file = new File(filePath);
      if (!file.exists()) {
        promise.reject("ERROR", "文件不存在");
        return;
      }

      byte[] encoded = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(filePath));
      String content = new String(encoded, "UTF-8");
      promise.resolve(content);
    } catch (Exception e) {
      promise.reject("ERROR", "读取文件失败: " + e.getMessage());
    }
  }
}

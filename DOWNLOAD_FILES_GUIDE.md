# 录音文件下载功能文档

## 功能概述

本文档介绍如何在React Native应用中实现生成的录音文件（日志文件）的下载和导出功能。该功能允许用户：

- 📋 查看所有生成的监测文件
- 💾 将文件导出到本地存储
- 🗑️ 删除单个或所有文件
- 📊 查看文件大小和修改时间
- 👁️ 预览文件内容

## 系统架构

### Android原生层
```
├── SleepMonitorService.java      # 服务类，生成监测文件
├── FileExportManager.java        # 文件管理工具类
├── MonitoringFileModule.java     # React Native Native Module
└── RNAppPackage.java             # Native Module 包注册
```

### React Native层
```
├── hooks/useMonitoringFiles.ts   # React Hook，提供文件管理API
└── screens/MonitoringFilesScreen.tsx # 示例UI组件
```

## 安装和配置

### 1. 权限配置
原生权限已在 `AndroidManifest.xml` 中添加：
```xml
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />
```

### 2. Module注册
已在 `MainApplication.java` 中自动注册：
```java
packages.add(new RNAppPackage());
```

## 文件位置

所有生成的监测文件存储在以下位置：
```
/sdcard/Documents/SleepMonitor/
```

文件命名格式：
```
sleep_monitor_[reason]_[YYYYMMdd_HHmmss].txt
```

例如：
```
sleep_monitor_completed_20260408_143025.txt
sleep_monitor_stopped_20260408_142000.txt
```

## 使用方法

### 基础使用 (Hook)

```typescript
import useMonitoringFiles from '../hooks/useMonitoringFiles';

function MyComponent() {
  const {
    files,           // 文件列表
    loading,         // 加载状态
    error,           // 错误信息
    totalSize,       // 总大小
    refreshFiles,    // 刷新列表
    deleteFile,      // 删除单个文件
    clearAllFiles,   // 清空所有文件
    exportFile,      // 导出单个文件
    exportAllFiles,  // 批量导出
    readFileContent, // 读取文件内容
    getMonitoringDirectory, // 获取文件目录
  } = useMonitoringFiles();

  // 使用文件列表
  return (
    <View>
      {files.map(file => (
        <Text key={file.path}>{file.name}</Text>
      ))}
    </View>
  );
}
```

### API 详解

#### 获取文件列表
```typescript
const files = await refreshFiles();
// 返回: MonitoringFile[]
// {
//   name: string,           // 文件名
//   path: string,           // 完整路径
//   size: number,           // 字节大小
//   lastModified: number,   // 修改时间戳
//   sizeFormatted: string   // 格式化大小（如 "1.5 KB"）
// }
```

#### 获取总大小
```typescript
const result = await MonitoringFileModule.getTotalFileSize();
// {
//   bytes: number,      // 字节数
//   formatted: string   // 格式化字符串 (如 "5.2 MB")
// }
```

#### 删除文件
```typescript
// 删除单个文件
const success = await deleteFile(filePath);

// 清空所有文件
const success = await clearAllFiles();
```

#### 导出文件
```typescript
// 导出单个文件到指定位置
const newPath = await exportFile(sourceFilePath, destFilePath);

// 批量导出所有文件
const result = await exportAllFiles(destDirectoryPath);
// {
//   successCount: number,     // 成功导出的文件数
//   destPath: string         // 目标目录
// }
```

#### 读取文件内容
```typescript
const content = await readFileContent(filePath);
// 返回文件的完整文本内容
```

#### 获取文件目录
```typescript
const dir = await getMonitoringDirectory();
// 返回: "/storage/emulated/0/Documents/SleepMonitor"
```

## 完整示例

### 查看所有文件
```typescript
import React from 'react';
import { View, Text, FlatList } from 'react-native';
import useMonitoringFiles from '../hooks/useMonitoringFiles';

export default function FileListScreen() {
  const { files, loading, refreshFiles } = useMonitoringFiles();

  return (
    <View>
      {loading ? (
        <Text>加载中...</Text>
      ) : (
        <FlatList
          data={files}
          keyExtractor={item => item.path}
          renderItem={({ item }) => (
            <Text>
              {item.name} ({item.sizeFormatted}) - 
              {new Date(item.lastModified).toLocaleDateString('zh-CN')}
            </Text>
          )}
          refreshing={loading}
          onRefresh={refreshFiles}
        />
      )}
    </View>
  );
}
```

### 导出文件到PC
使用脚本将文件从设备拉取到PC：

**Windows (PowerShell):**
```powershell
$devicePath = "/storage/emulated/0/Documents/SleepMonitor/"
$pcPath = "C:\Downloads\SleepMonitor\"
adb pull $devicePath $pcPath
```

**macOS/Linux:**
```bash
device_path="/storage/emulated/0/Documents/SleepMonitor/"
pc_path="~/Downloads/SleepMonitor/"
adb pull $device_path $pc_path
```

### 在应用中导出
```typescript
import { NativeModules } from 'react-native';
const { MonitoringFileModule } = NativeModules;

async function exportFilesToBackup() {
  try {
    // 导出所有文件到备份目录
    const result = await MonitoringFileModule.exportAllFiles(
      '/storage/emulated/0/Download/backup/'
    );
    console.log(`导出成功: ${result.successCount} 个文件`);
  } catch (error) {
    console.error('导出失败:', error);
  }
}
```

## 故障排除

### 文件无法保存
**问题**: 文件保存到Documents失败，自动回退到缓存目录
**解决**: 检查设备是否授予了存储权限

```typescript
import { PermissionsAndroid } from 'react-native';

async function requestStoragePermission() {
  try {
    const permission = await PermissionsAndroid.request(
      PermissionsAndroid.PERMISSIONS.WRITE_EXTERNAL_STORAGE
    );
    return permission === PermissionsAndroid.RESULTS.GRANTED;
  } catch (err) {
    console.error('权限请求失败:', err);
    return false;
  }
}
```

### 文件不显示
**问题**: 刷新后仍未显示新文件
**解决**: 手动调用 `refreshFiles()`

```typescript
const { refreshFiles } = useMonitoringFiles();

useEffect(() => {
  const interval = setInterval(refreshFiles, 5000); // 每5秒刷新一次
  return () => clearInterval(interval);
}, []);
```

### ADB命令无法执行
**问题**: `adb pull` 返回错误
**检查**:
1. ADB是否安装: `adb --version`
2. 设备是否连接: `adb devices`
3. 目标路径是否存在: `adb shell ls /storage/emulated/0/Documents/SleepMonitor/`

## 使用建议

1. **定期导出**: 定期将文件导出到云存储或PC，避免设备存储空间不足
2. **监控大小**: 使用 `getTotalFileSize()` 监控文件总大小
3. **清理过期文件**: 定期清理不需要的文件
4. **后台导出**: 可在后台service中实现自动导出功能

## 技术细节

### 文件存储位置选择

系统采用以下优先级：
1. **首选**: `/storage/emulated/0/Documents/SleepMonitor/`
   - 用户可访问，不需要特殊权限
   - ADB可直接访问
   
2. **备选**: `/data/data/com.rnapp/cache/SleepMonitor/`
   - 当外部存储不可用时使用
   - 应用特有目录，更安全

### 线程安全

- 所有文件操作都在Android主线程执行
- React Native Promise自动处理线程切换
- 支持并发操作

### 错误处理

所有Native Module方法都返回Promise，支持标准的 `.catch()` 处理：

```typescript
try {
  await deleteFile(path);
} catch (error) {
  console.error('删除失败:', error.message);
}
```

## 未来改进

- [ ] 添加文件压缩功能
- [ ] 支持云存储集成（Google Drive、OneDrive等）
- [ ] 实现文件加密
- [ ] 添加文件搜索和过滤
- [ ] 支持定时自动导出

## 联系支持

如遇到问题，请提供：
1. 错误日志
2. Android版本号
3. 应用版本号
4. 具体操作步骤

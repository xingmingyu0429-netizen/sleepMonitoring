/**
 * MonitoringFilesScreen.tsx - Example UI component for managing monitoring files
 * 
 * This screen demonstrates how to:
 * - List all generated recording files (WAV audio) and logs
 * - Play audio files
 * - View file details
 * - Delete individual files
 * - Export files to a destination
 * - Clear all files
 */

import React, { useState } from 'react';
import {
  View,
  Text,
  ScrollView,
  StyleSheet,
  TouchableOpacity,
  Button,
  Alert,
  ActivityIndicator,
} from 'react-native';
import useMonitoringFiles from '../hooks/useMonitoringFiles';

export default function MonitoringFilesScreen() {
  const {
    files,
    loading,
    error,
    totalSize,
    refreshFiles,
    deleteFile,
    clearAllFiles,
    readFileContent,
    getMonitoringDirectory,
  } = useMonitoringFiles();

  const [selectedFile, setSelectedFile] = useState<string | null>(null);
  const [fileContent, setFileContent] = useState<string | null>(null);
  const [isPlayingAudio, setIsPlayingAudio] = useState<string | null>(null);

  const handleViewFile = async (file: any) => {
    try {
      if (file.type === 'audio') {
        // 对于音频文件，直接设置为播放
        setSelectedFile(file.path);
        setFileContent(null);
        setIsPlayingAudio(file.path);
      } else {
        // 对于文本文件，读取内容
        const content = await readFileContent(file.path);
        setFileContent(content);
        setSelectedFile(file.path);
      }
    } catch (err) {
      Alert.alert('错误', '无法读取文件内容');
    }
  };

  const handleDeleteFile = (filePath: string, fileName: string) => {
    Alert.alert(
      '确认删除',
      `确定要删除 ${fileName} 吗？`,
      [
        { text: '取消', style: 'cancel' },
        {
          text: '删除',
          style: 'destructive',
          onPress: async () => {
            const success = await deleteFile(filePath);
            if (success) {
              Alert.alert('成功', '文件已删除');
              setSelectedFile(null);
              setFileContent(null);
            } else {
              Alert.alert('失败', '删除文件失败');
            }
          },
        },
      ]
    );
  };

  const handleClearAll = () => {
    Alert.alert(
      '确认清空',
      '确定要删除所有监测文件吗？此操作无法撤销！',
      [
        { text: '取消', style: 'cancel' },
        {
          text: '清空',
          style: 'destructive',
          onPress: async () => {
            const success = await clearAllFiles();
            if (success) {
              Alert.alert('成功', '所有文件已清空');
              setSelectedFile(null);
              setFileContent(null);
            }
          },
        },
      ]
    );
  };

  const handleShowDirectory = async () => {
    try {
      const dir = await getMonitoringDirectory();
      Alert.alert('文件位置', `文件保存在:\n${dir}`);
    } catch (err) {
      Alert.alert('错误', '无法获取文件位置');
    }
  };

  if (loading && files.length === 0) {
    return (
      <View style={styles.container}>
        <ActivityIndicator size="large" color="#0000ff" />
      </View>
    );
  }

  if (selectedFile && (fileContent || isPlayingAudio)) {
    return (
      <View style={styles.container}>
        <View style={styles.header}>
          <TouchableOpacity
            style={styles.backButton}
            onPress={() => {
              setSelectedFile(null);
              setFileContent(null);
              setIsPlayingAudio(null);
            }}
          >
            <Text style={styles.backButtonText}>← 返回</Text>
          </TouchableOpacity>
          <Text style={styles.title}>
            {isPlayingAudio ? '播放音频' : '文件内容'}
          </Text>
          <View style={{ width: 60 }}></View>
        </View>

        {isPlayingAudio ? (
          <View style={styles.audioPlayerContainer}>
            <View style={styles.audioIconContainer}>
              <Text style={styles.audioIcon}>🔊</Text>
            </View>
            <Text style={styles.audioFileName}>
              {files.find((f) => f.path === isPlayingAudio)?.name || '音频文件'}
            </Text>
            <Text style={styles.audioFileSize}>
              {files.find((f) => f.path === isPlayingAudio)?.sizeFormatted || ''}
            </Text>
            
            <View style={styles.playerControls}>
              <TouchableOpacity
                style={[styles.playerButton, styles.playButton]}
                onPress={() => {
                  Alert.alert('提示', '音频播放功能需要集成音频播放库\n建议使用 react-native-sound 或 expo-av');
                }}
              >
                <Text style={styles.playerButtonText}>▶ 播放</Text>
              </TouchableOpacity>
              <TouchableOpacity
                style={[styles.playerButton, styles.pauseButton]}
                onPress={() => {
                  Alert.alert('提示', '暂停播放');
                }}
              >
                <Text style={styles.playerButtonText}>⏸ 暂停</Text>
              </TouchableOpacity>
            </View>

            <View style={styles.audioInfo}>
              <Text style={styles.infoLabel}>文件位置:</Text>
              <Text style={styles.infoValue} numberOfLines={2}>{isPlayingAudio}</Text>
            </View>
          </View>
        ) : (
          <ScrollView style={styles.contentContainer}>
            <Text style={styles.fileContent}>{fileContent}</Text>
          </ScrollView>
        )}

        <View style={styles.actionButtons}>
          <Button
            title="删除"
            color="red"
            onPress={() => {
              const fileName = files.find((f) => f.path === selectedFile)?.name || '';
              handleDeleteFile(selectedFile, fileName);
            }}
          />
          <Button
            title="刷新"
            onPress={() => {
              if (isPlayingAudio) {
                handleViewFile(files.find((f) => f.path === selectedFile) || {});
              } else {
                handleViewFile(files.find((f) => f.path === selectedFile) || {});
              }
            }}
          />
        </View>
      </View>
    );
  }

  return (
    <View style={styles.container}>
      <View style={styles.header}>
        <Text style={styles.title}>监测文件</Text>
      </View>

      {error && (
        <View style={styles.errorContainer}>
          <Text style={styles.errorText}>{error}</Text>
        </View>
      )}

      <View style={styles.statsContainer}>
        <Text style={styles.statsText}>
          文件数量: {files.length}
        </Text>
        {totalSize && (
          <Text style={styles.statsText}>
            总大小: {totalSize.formatted}
          </Text>
        )}
      </View>

      {files.length > 0 ? (
        <>
          <ScrollView style={styles.filesList}>
            {files.map((file) => (
              <View key={file.path} style={styles.fileItem}>
                <View style={styles.fileInfo}>
                  <View style={styles.fileNameRow}>
                    <Text style={styles.fileIcon}>
                      {file.type === 'audio' ? '🔊' : '📄'}
                    </Text>
                    <Text style={styles.fileName}>{file.name}</Text>
                  </View>
                  <Text style={styles.fileDetails}>
                    {file.sizeFormatted} • {new Date(file.lastModified).toLocaleString('zh-CN')}
                  </Text>
                </View>
                <TouchableOpacity
                  style={styles.viewButton}
                  onPress={() => handleViewFile(file)}
                >
                  <Text style={styles.viewButtonText}>
                    {file.type === 'audio' ? '播放' : '查看'}
                  </Text>
                </TouchableOpacity>
              </View>
            ))}
          </ScrollView>

          <View style={styles.bottomButtons}>
            <TouchableOpacity
              style={[styles.button, styles.secondaryButton]}
              onPress={handleShowDirectory}
            >
              <Text style={styles.buttonText}>文件位置</Text>
            </TouchableOpacity>
            <TouchableOpacity
              style={[styles.button, styles.primaryButton]}
              onPress={refreshFiles}
            >
              <Text style={styles.buttonText}>刷新</Text>
            </TouchableOpacity>
            <TouchableOpacity
              style={[styles.button, styles.dangerButton]}
              onPress={handleClearAll}
            >
              <Text style={styles.buttonText}>清空所有</Text>
            </TouchableOpacity>
          </View>
        </>
      ) : (
        <View style={styles.emptyContainer}>
          <Text style={styles.emptyText}>暂无文件</Text>
          <Button title="刷新" onPress={refreshFiles} />
        </View>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#f5f5f5',
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 16,
    paddingVertical: 12,
    backgroundColor: '#fff',
    borderBottomWidth: 1,
    borderBottomColor: '#eee',
  },
  title: {
    fontSize: 18,
    fontWeight: 'bold',
    color: '#333',
  },
  backButton: {
    padding: 8,
  },
  backButtonText: {
    fontSize: 16,
    color: '#007AFF',
  },
  statsContainer: {
    paddingHorizontal: 16,
    paddingVertical: 12,
    backgroundColor: '#fff',
    marginBottom: 8,
  },
  statsText: {
    fontSize: 14,
    color: '#666',
    marginBottom: 4,
  },
  errorContainer: {
    backgroundColor: '#ffebee',
    padding: 12,
    marginHorizontal: 16,
    marginTop: 8,
    borderRadius: 4,
  },
  errorText: {
    color: '#c62828',
    fontSize: 14,
  },
  filesList: {
    flex: 1,
    paddingHorizontal: 16,
    paddingVertical: 8,
  },
  fileItem: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingVertical: 12,
    paddingHorizontal: 12,
    marginBottom: 8,
    backgroundColor: '#fff',
    borderRadius: 4,
    elevation: 1,
  },
  fileInfo: {
    flex: 1,
  },
  fileNameRow: {
    flexDirection: 'row',
    alignItems: 'center',
    marginBottom: 4,
  },
  fileIcon: {
    fontSize: 18,
    marginRight: 8,
  },
  fileName: {
    fontSize: 14,
    fontWeight: '500',
    color: '#333',
    flex: 1,
  },
  fileDetails: {
    fontSize: 12,
    color: '#999',
  },
  viewButton: {
    paddingHorizontal: 12,
    paddingVertical: 6,
    backgroundColor: '#007AFF',
    borderRadius: 4,
  },
  viewButtonText: {
    color: '#fff',
    fontSize: 12,
    fontWeight: '500',
  },
  contentContainer: {
    flex: 1,
    paddingHorizontal: 16,
    paddingVertical: 12,
  },
  fileContent: {
    fontSize: 13,
    color: '#333',
    lineHeight: 20,
    fontFamily: 'monospace',
    backgroundColor: '#f9f9f9',
    padding: 12,
    borderRadius: 4,
  },
  audioPlayerContainer: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    paddingHorizontal: 16,
    paddingVertical: 20,
  },
  audioIconContainer: {
    width: 120,
    height: 120,
    borderRadius: 60,
    backgroundColor: '#f0f0f0',
    justifyContent: 'center',
    alignItems: 'center',
    marginBottom: 20,
  },
  audioIcon: {
    fontSize: 60,
  },
  audioFileName: {
    fontSize: 18,
    fontWeight: '600',
    color: '#333',
    marginBottom: 8,
    textAlign: 'center',
  },
  audioFileSize: {
    fontSize: 14,
    color: '#999',
    marginBottom: 30,
  },
  playerControls: {
    flexDirection: 'row',
    gap: 16,
    marginBottom: 30,
  },
  playerButton: {
    paddingHorizontal: 20,
    paddingVertical: 12,
    borderRadius: 8,
    minWidth: 100,
    alignItems: 'center',
  },
  playButton: {
    backgroundColor: '#007AFF',
  },
  pauseButton: {
    backgroundColor: '#999',
  },
  playerButtonText: {
    color: '#fff',
    fontSize: 14,
    fontWeight: '600',
  },
  audioInfo: {
    width: '100%',
    paddingHorizontal: 16,
    paddingVertical: 12,
    backgroundColor: '#f9f9f9',
    borderRadius: 8,
  },
  infoLabel: {
    fontSize: 12,
    color: '#999',
    marginBottom: 4,
  },
  infoValue: {
    fontSize: 12,
    color: '#333',
    fontFamily: 'monospace',
  },
  actionButtons: {
    flexDirection: 'row',
    padding: 12,
    gap: 8,
  },
  bottomButtons: {
    flexDirection: 'row',
    paddingHorizontal: 16,
    paddingVertical: 12,
    gap: 8,
  },
  button: {
    flex: 1,
    paddingVertical: 12,
    borderRadius: 6,
    alignItems: 'center',
    justifyContent: 'center',
  },
  primaryButton: {
    backgroundColor: '#007AFF',
  },
  secondaryButton: {
    backgroundColor: '#666',
  },
  dangerButton: {
    backgroundColor: '#FF3B30',
  },
  buttonText: {
    color: '#fff',
    fontSize: 14,
    fontWeight: '600',
  },
  emptyContainer: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
  },
  emptyText: {
    fontSize: 16,
    color: '#999',
    marginBottom: 16,
  },
});

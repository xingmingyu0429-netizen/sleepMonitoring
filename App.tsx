/**
 * Sample React Native App
 * https://github.com/facebook/react-native
 *
 * @format
 */

import React, {useState, useEffect} from 'react';
import type {PropsWithChildren} from 'react';
import {
  Button,
  SafeAreaView,
  ScrollView,
  StatusBar,
  StyleSheet,
  Text,
  useColorScheme,
  View,
  NativeModules,
  NativeEventEmitter,
  PermissionsAndroid,
  Platform,
  Alert,
  TextInput,
} from 'react-native';

import {
  Colors,
  DebugInstructions,
  Header,
} from 'react-native/Libraries/NewAppScreen';

type SectionProps = PropsWithChildren<{
  title: string;
}>;

function Section({children, title}: SectionProps): JSX.Element {
  const isDarkMode = useColorScheme() === 'dark';
  return (
    <View style={styles.sectionContainer}>
      <Text
        style={[
          styles.sectionTitle,
          {
            color: isDarkMode ? Colors.white : Colors.black,
          },
        ]}>
        {title}
      </Text>
      <Text
        style={[
          styles.sectionDescription,
          {
            color: isDarkMode ? Colors.light : Colors.dark,
          },
        ]}>
        {children}
      </Text>
    </View>
  );
}

function App(): JSX.Element {
  const isDarkMode = useColorScheme() === 'dark';
  const [monitoring, setMonitoring] = useState(false);
  const [elapsedTime, setElapsedTime] = useState(0);
  const [filePath, setFilePath] = useState('');
  const [monitoringDuration, setMonitoringDuration] = useState('60');
  const {SleepMonitorModule} = NativeModules;
  const [emitter] = React.useState(() => new NativeEventEmitter(SleepMonitorModule));
  

  useEffect(() => {
    checkInitialStatus();
    
    const countdownListener = emitter.addListener(
      'onCountdownUpdate',
      (seconds) => {
        setMonitoring(true);
        setElapsedTime(seconds.elapsed);
        console.log('倒计时更新:', seconds);
        // setCountdown(seconds);
      }
    );

    const completeListener = emitter.addListener(
      'onMonitoringComplete',
      (path) => {
        setFilePath(path);
        setMonitoring(false);
        setElapsedTime(0);
      }
    );

    return () => {
      countdownListener.remove();
      completeListener.remove();
    };
  }, [emitter]);



  const checkInitialStatus = async () => {
    if (SleepMonitorModule?.getMonitoringInfo) {
      try {
        const info = await SleepMonitorModule.getMonitoringInfo();
        console.log('检查初始监测状态:', info);
        
        if (info && info.isMonitoring) {
          setMonitoring(true);
        }
      } catch (e) {
        console.error('获取监测状态失败:', e);
      }
    }
  };

  const backgroundStyle = {
    backgroundColor: isDarkMode ? Colors.darker : Colors.lighter,
  };

  const startMonitoring = async () => {
    console.log('Starting sleep monitoring...', SleepMonitorModule?.startSleepMonitoring);
    
    // 检查监测时长
    const duration = parseInt(monitoringDuration);
    if (isNaN(duration) || duration <= 0) {
      Alert.alert('输入错误', '请输入有效的监测时长（大于0的整数）');
      return;
    }
    
    if (Platform.OS === 'android') {
      try {
        const granted = await requestPermissions();
        console.log('权限请求结果:', granted);
        if (!granted) {
          Alert.alert('权限不足', '需要麦克风权限才能进行录音监测');
          return;
        }
      } catch (err) {
        console.error('请求权限失败:', err);
        return;
      }
    }
    
    if (SleepMonitorModule?.startSleepMonitoring) {
      SleepMonitorModule.startSleepMonitoring(duration);
      setMonitoring(true);
    }
  };

  const requestPermissions = async (): Promise<boolean> => {
    if (Platform.OS !== 'android') return true;
    
    try {
      const permissions = [
        PermissionsAndroid.PERMISSIONS.RECORD_AUDIO,
        PermissionsAndroid.PERMISSIONS.WRITE_EXTERNAL_STORAGE,
        PermissionsAndroid.PERMISSIONS.READ_EXTERNAL_STORAGE,
      ];
      
      const results = await PermissionsAndroid.requestMultiple(permissions);
      
      const audioGranted = results[PermissionsAndroid.PERMISSIONS.RECORD_AUDIO] === 
        PermissionsAndroid.RESULTS.GRANTED;
      const storageGranted = results[PermissionsAndroid.PERMISSIONS.WRITE_EXTERNAL_STORAGE] === 
        PermissionsAndroid.RESULTS.GRANTED;
      
      console.log('权限结果:', results);
      
      return audioGranted;
    } catch (err) {
      console.error('权限请求错误:', err);
      return false;
    }
  };

  const stopMonitoring = () => {
    if (SleepMonitorModule?.stopSleepMonitoring) {
      SleepMonitorModule.stopSleepMonitoring();
      setMonitoring(false);
      setElapsedTime(0);
    }
  };

  return (
    <SafeAreaView style={backgroundStyle}>
      <StatusBar
        barStyle={isDarkMode ? 'light-content' : 'dark-content'}
        backgroundColor={backgroundStyle.backgroundColor}
      />
      <ScrollView
        contentInsetAdjustmentBehavior="automatic"
        style={backgroundStyle}>
        <Header />
        <View
          style={{
            backgroundColor: isDarkMode ? Colors.black : Colors.white,
          }}>
          <Section title="睡眠监测">
            <Text style={styles.sectionDescription}>
              当前状态：{monitoring ? '正在监测' : '未监测'}
            </Text>
            {!monitoring && (
              <View style={{marginVertical: 10}}>
                <Text style={styles.sectionDescription}>监测时长（秒）：</Text>
                <TextInput
                  style={[
                    styles.input,
                    {backgroundColor: isDarkMode ? Colors.darker : Colors.lighter},
                    {color: isDarkMode ? Colors.white : Colors.black},
                  ]}
                  value={monitoringDuration}
                  onChangeText={setMonitoringDuration}
                  keyboardType="number-pad"
                  placeholder="请输入监测时长"
                  placeholderTextColor={isDarkMode ? '#888' : '#999'}
                />
              </View>
            )}
            {monitoring && (
              <Text style={[styles.sectionDescription, {color: '#FF6B6B', fontSize: 24, fontWeight: 'bold'}]}>
                已监测: {elapsedTime} 秒
              </Text>
            )}
            {filePath !== '' && (
              <Text style={[styles.sectionDescription, {color: '#4ECDC4'}]}>
                文件地址: {filePath}
              </Text>
            )}
            <Button
              title={monitoring ? '停止睡眠监测' : '开始睡眠监测'}
              onPress={monitoring ? stopMonitoring : startMonitoring}
            />
          </Section>
          <Section title="说明">
            应用进入后台后，服务会以前台服务方式运行，保证在多数 Android 机型上即使关闭后台也继续监控。
          </Section>
          
          <Section title="调试">
            <DebugInstructions />
          </Section>
          <Section title="更多信息">
            Read the docs to discover what to do next:
          </Section>
          {/* <LearnMoreLinks /> */}
        </View>
      </ScrollView>
      
      {/* 全屏闹钟模态框 */}
      {/* <Modal
        visible={alarmModalVisible}
        transparent={false}
        animationType="fade"
      >
        <View style={[styles.alarmModal, {backgroundColor: isDarkMode ? Colors.darker : Colors.lighter}]}>
          <StatusBar
            barStyle={isDarkMode ? 'light-content' : 'dark-content'}
            backgroundColor={isDarkMode ? Colors.darker : Colors.lighter}
          />
          <Text style={[styles.alarmTime, {color: isDarkMode ? Colors.white : Colors.black}]}>
            {formatTime(new Date())}
          </Text>
          <Text style={[styles.alarmTitle, {color: isDarkMode ? Colors.white : Colors.black}]}>
            闹钟响了！
          </Text>
          <TouchableOpacity
            style={[styles.alarmButton, {backgroundColor: '#FF6B6B'}]}
            onPress={stopAlarm}
          >
            <Text style={styles.alarmButtonText}>停止闹钟</Text>
          </TouchableOpacity>
        </View>
      </Modal> */}
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  sectionContainer: {
    marginTop: 32,
    paddingHorizontal: 24,
  },
  sectionTitle: {
    fontSize: 24,
    fontWeight: '600',
  },
  sectionDescription: {
    marginTop: 8,
    fontSize: 18,
    fontWeight: '400',
  },
  highlight: {
    fontWeight: '700',
  },
  input: {
    borderWidth: 1,
    borderColor: '#ddd',
    borderRadius: 4,
    padding: 10,
    fontSize: 16,
    marginTop: 5,
  },
  alarmModal: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    backgroundColor: '#fff',
  },
  alarmTime: {
    fontSize: 72,
    fontWeight: 'bold',
    marginBottom: 20,
  },
  alarmTitle: {
    fontSize: 36,
    marginBottom: 60,
  },
  alarmButton: {
    paddingHorizontal: 40,
    paddingVertical: 20,
    borderRadius: 30,
    backgroundColor: '#FF6B6B',
  },
  alarmButtonText: {
    fontSize: 24,
    color: '#fff',
    fontWeight: 'bold',
  },
});

export default App;
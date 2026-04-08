@echo off
setlocal enabledelayedexpansion
set "ANDROID_SDK_ROOT=C:\Users\22982\AppData\Local\Android\Sdk"
set "ANDROID_HOME=C:\Users\22982\AppData\Local\Android\Sdk"
set "JAVA_HOME=C:\Users\22982\.jdks\openjdk-25.0.1"
set "PATH=%PATH%;%ANDROID_SDK_ROOT%\platform-tools;%ANDROID_SDK_ROOT%\emulator;%JAVA_HOME%\bin"
cd /d D:\project\rn\RNApp

echo Using ANDROID_SDK_ROOT=%ANDROID_SDK_ROOT%
echo Using JAVA_HOME=%JAVA_HOME%

REM 如果没有 emulator 设备，则启动默认 AVD
adb devices | findstr /R /C:"^emulator-" >nul
if errorlevel 1 (
  echo No emulator device found. Starting AVD...
  start "" /b "%ANDROID_SDK_ROOT%\emulator\emulator.exe" -avd Pixel_3a_API_36_extension_level_19_x86_64 -netspeed full -netdelay none
  echo Waiting for emulator to appear...
  for /L %%i in (1,1,30) do (
    timeout /t 2 >nul
    adb devices | findstr /R /C:"^emulator-" >nul
    if not errorlevel 1 goto EMULATOR_READY
  )
  echo Emulator did not become ready in time.
  goto :EOF
)

:EMULATOR_READY
echo Emulator detected.

echo Waiting for Android boot completion...
for /L %%i in (1,1,60) do (
  for /f "delims=" %%s in ('adb shell getprop sys.boot_completed 2^>nul') do set "BOOT=%%s"
  if "!BOOT!"=="1" goto BOOT_COMPLETE
  timeout /t 2 >nul
)
echo Emulator boot timed out.
goto :EOF

:BOOT_COMPLETE
echo Emulator boot completed.

npx react-native run-android --deviceId emulator-5554

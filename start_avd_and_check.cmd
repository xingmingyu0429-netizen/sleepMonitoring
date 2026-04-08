@echo off
set ANDROID_SDK_ROOT=C:\Users\22982\AppData\Local\Android\Sdk
set ANDROID_HOME=C:\Users\22982\AppData\Local\Android\Sdk
set JAVA_HOME=C:\Users\22982\.jdks\openjdk-25.0.1
set PATH=%PATH%;C:\Users\22982\AppData\Local\Android\Sdk\platform-tools;C:\Users\22982\AppData\Local\Android\Sdk\emulator;C:\Users\22982\.jdks\openjdk-25.0.1\bin
start "" /b emulator -avd Pixel_3a_API_36_extension_level_19_x86_64 -netspeed full -netdelay none
timeout /t 25 /nobreak
adb devices

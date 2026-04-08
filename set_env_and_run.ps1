$androidSdk = 'C:\Users\22982\AppData\Local\Android\Sdk'
$javaHome = 'C:\Users\22982\.jdks\openjdk-25.0.1'
[Environment]::SetEnvironmentVariable('ANDROID_SDK_ROOT', $androidSdk, 'User')
[Environment]::SetEnvironmentVariable('ANDROID_HOME', $androidSdk, 'User')
[Environment]::SetEnvironmentVariable('JAVA_HOME', $javaHome, 'User')
$env:ANDROID_SDK_ROOT = $androidSdk
$env:ANDROID_HOME = $androidSdk
$env:JAVA_HOME = $javaHome
$env:PATH += ";$($androidSdk)\platform-tools;$($androidSdk)\emulator;$($javaHome)\bin"
Write-Host "Env vars set"
Write-Host "JAVA_HOME=$env:JAVA_HOME"
Write-Host "ANDROID_SDK_ROOT=$env:ANDROID_SDK_ROOT"
Write-Host "ANDROID_HOME=$env:ANDROID_HOME"
if (Get-Command java -ErrorAction SilentlyContinue) { Get-Command java -ErrorAction SilentlyContinue | ForEach-Object { Write-Host "java: $($_.Source)" } } else { Write-Host 'java: not found' }
if (Get-Command adb -ErrorAction SilentlyContinue) { Get-Command adb -ErrorAction SilentlyContinue | ForEach-Object { Write-Host "adb: $($_.Source)" } } else { Write-Host 'adb: not found' }
if (Get-Command emulator -ErrorAction SilentlyContinue) { Get-Command emulator -ErrorAction SilentlyContinue | ForEach-Object { Write-Host "emulator: $($_.Source)" } } else { Write-Host 'emulator: not found' }
Write-Host 'Attempting to run Android app...'
& npx react-native run-android

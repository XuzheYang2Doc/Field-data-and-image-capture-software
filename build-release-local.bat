@echo off
setlocal

set "PROJECT_DIR=%~dp0"
if "%PROJECT_DIR:~-1%"=="\" set "PROJECT_DIR=%PROJECT_DIR:~0,-1%"
set "JAVA_HOME=%PROJECT_DIR%\.tools\microsoft-jdk17\jdk-17.0.20+8"
set "GRADLE_HOME=E:\yolo11_sb_det_paper\ultralytics-main-0618\.android_toolchain\gradle-8.7"
set "GRADLE_USER_HOME=%PROJECT_DIR%\.gradle"
set "TMP=%PROJECT_DIR%\.tmp"
set "TEMP=%PROJECT_DIR%\.tmp"
set "PATH=%JAVA_HOME%\bin;%GRADLE_HOME%\bin;%PATH%"

if not exist "%JAVA_HOME%\bin\java.exe" (
  echo JDK 17 not found: %JAVA_HOME%
  exit /b 1
)

if not exist "%GRADLE_HOME%\bin\gradle.bat" (
  echo Gradle 8.7 not found: %GRADLE_HOME%
  exit /b 1
)

if not exist "%TMP%" mkdir "%TMP%"

call "%GRADLE_HOME%\bin\gradle.bat" -Dorg.gradle.java.home="%JAVA_HOME%" -p "%PROJECT_DIR%" :app:assembleRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease --offline --no-daemon

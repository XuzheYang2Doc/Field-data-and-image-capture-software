# 田间图像采集 Android

轻量原生 Android 应用，用于从 Excel 地图矩阵导入田间小区，按 S 形或按列路线调用系统相机采集原图，并支持连拍、语音播报和可选病害等级快评。

## 当前功能

- 多任务管理。
- 直接导入 `.xlsx` 田间地图矩阵。
- 支持 `缺失` 位置、重复小区名称和括号别名。
- S 形路线和按列顺序。
- 系统相机拍摄原图。
- 图片按日期、任务名、小区名、必要行列坐标命名。
- 任务级开关：快速勾选、连拍、语音播报。
- 地图可视化显示未完成、已拍、完成、跳过和缺失。
- CSV 记录导出和地图状态导出。

## 构建

本机已使用以下工具链构建通过：

- Android SDK：`E:\yolo11_sb_det_paper\ultralytics-main-0618\.android_toolchain\android-sdk`
- Gradle：`E:\yolo11_sb_det_paper\ultralytics-main-0618\.android_toolchain\gradle-8.7`
- JDK：`C:\Users\WINDOWS\AppData\Local\Programs\PyCharm 2025.1\jbr`

构建命令：

```powershell
$env:JAVA_HOME='C:\Users\WINDOWS\AppData\Local\Programs\PyCharm 2025.1\jbr'
$env:ANDROID_HOME='E:\yolo11_sb_det_paper\ultralytics-main-0618\.android_toolchain\android-sdk'
& 'E:\yolo11_sb_det_paper\ultralytics-main-0618\.android_toolchain\gradle-8.7\bin\gradle.bat' :app:assembleRelease
```


# 田间图像采集 Android

轻量 Android 应用，用于从 Excel 地图矩阵导入田间小区，按 S 形或按列路线调用系统相机采集原图，并支持连拍、语音播报和可选病害等级快评。

当前版本：2.0.2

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
- 语音播报优先使用系统中文 TTS；系统中文语音不可用时，自动使用 APK 内置离线中文音频片段播报。
- 内置离线播报支持“下一个”、完成提示、字母、数字，以及 `宁`、`缺失`、`小区`、行列等常用中文片段。

## 2.0 架构

- Kotlin 重写业务代码。
- Jetpack Compose + Material 3 构建界面。
- Room 管理任务、小区和照片数据。
- Activity Result API 处理 Excel 选择和系统相机拍照返回。
- 保留轻量 `.xlsx` ZIP/XML 解析，避免引入大型 Excel 库。
- 继续调用系统相机，保证成像质量、对焦和用户习惯稳定。

## 构建

本机已使用以下工具链构建通过：

- Android SDK：`E:\yolo11_sb_det_paper\ultralytics-main-0618\.android_toolchain\android-sdk`
- Gradle Wrapper：`gradlew.bat`
- JDK：17

构建命令：

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
```

## 正式签名

正式 APK 需要项目根目录存在 `keystore.properties`，并指向本机保存的 release keystore。

为安全起见，以下文件不要上传到公开 GitHub 仓库：

- `keystore.properties`
- `release-keystore/`
- `.tools/`
- `local.properties`
- `.gradle/`
- `app/build/`

本项目的正式签名 APK 已在本机生成，文件位于 `dist/field-image-capture-v2.0.2-official-release.apk`。

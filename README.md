# 田间图像采集 Android

面向田间小区拍照记录的 Android 应用。先导入 Excel 地图，再按 S 形或按列顺序逐个拍原图；需要快评时可以拍完勾等级，不需要快评时会直接进入下一张，适合现场连续采集。

当前版本：2.1.0

## 主要功能

- 支持多个任务，任务之间的数据、图片和设置分开保存。
- 直接导入 `.xlsx` 地图式小区表，支持不规则布局、空白列、缺失小区、重复小区名和括号别名。
- 支持 S 形路线和按列顺序两种采集方式。
- 调用系统相机拍摄原图，图片按日期、任务名和小区名自动命名。
- 采集地图可视化显示未完成、已拍、完成、跳过和缺失状态。
- 快评字段和等级选项可在任务中设置；关闭快评后可连续拍摄并自动进入下一小区。
- 中文语音播报下一个小区名，优先使用系统中文语音；系统语音不可用时自动使用内置离线中文音频。
- 支持复制旧任务，复用小区图和采集设置，复制后采集状态会重置。
- 支持导出任务包，包含 `records.csv`、`map_status.csv`、`task_info.txt`、`photos.csv` 和 `photos/` 原图目录。
- 支持选择导出保存位置，也可以结束任务后直接分享压缩包到 QQ、微信等应用。

## 基本用法

1. 新建任务，设置路线、快评、连拍和语音播报。
2. 选择 Excel 地图并导入。
3. 在任务首页点击继续采集或开始连拍。
4. 按语音提示和地图状态逐个拍摄小区。
5. 采集结束后导出任务包，或直接结束并分享。

## 构建

需要 JDK 17 和 Android SDK。调试包和正式包可以用下面的命令构建：

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
```

正式签名需要本地提供 `keystore.properties` 和对应 keystore。签名文件不要提交到公开仓库。

本次正式版 APK 已生成在：

```text
dist/field-image-capture-v2.1.0-official-release.apk
```

## 不提交的本地文件

这些文件只属于本机环境或签名环境，不应上传到公开仓库：

- `keystore.properties`
- `release-keystore/`
- `.tools/`
- `local.properties`
- `.gradle/`
- `app/build/`
- `dist/*.apk`

## 发布到 GitHub

第一次推送仓库时：

```powershell
git remote add origin https://github.com/你的账号/你的仓库.git
git add .
git commit -m "Release v2.1.0"
git push -u origin main
git tag v2.1.0
git push origin v2.1.0
```

如果安装了 GitHub CLI，可以把 APK 作为 Release 附件发布：

```powershell
gh release create v2.1.0 .\dist\field-image-capture-v2.1.0-official-release.apk --title "v2.1.0" --notes "田间图像采集 2.1.0 正式版：新增任务复制、任务包导出与分享，并优化中文语音播报。"
```

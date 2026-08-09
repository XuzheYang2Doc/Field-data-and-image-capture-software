# 田间图像采集 Android

这是给田间小区拍照采集用的 Android 软件。先把 Excel 地图导进来，再按 S 形或按列顺序逐个拍照。拍完可以顺手勾病害等级，也可以直接进入下一张。现场用起来尽量简单，打开就能干活。

当前版本：2.0.2

## 这版能做什么

- 多任务管理，多个试验任务可以分开保存。
- 直接导入 `.xlsx` 田间地图矩阵。
- 支持不规则布局、`缺失` 位置、重复小区名和括号别名。
- 支持 S 形路线和按列顺序。
- 调用系统相机拍原图。
- 图片按日期 + 任务名 + 小区名自动命名。
- 拍完可以快速勾选病害等级，也可以不勾直接去下一张。
- 地图页能看已完成、未完成、跳过和缺失。
- 支持导出 CSV 记录。
- 语音播报优先用系统中文 TTS；如果系统没有可用语音，就自动切到内置离线中文播报。

## 用法

1. 新建任务。
2. 导入 Excel 地图。
3. 选路线和拍照方式。
4. 开始采集。

## 构建

本机可直接用下面的命令构建：

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
```

## 发布到 GitHub

如果你已经配好远程仓库，直接这么做就行：

```powershell
git remote add origin https://github.com/你的账号/你的仓库.git
git add .
git commit -m "Release v2.0.2"
git push -u origin main
git tag v2.0.2
git push origin v2.0.2
```

如果你装了 GitHub CLI，可以把 APK 直接作为 Release 附件发上去：

```powershell
gh release create v2.0.2 .\dist\field-image-capture-v2.0.2-official-release.apk --title "v2.0.2" --notes "田间图像采集 2.0.2 正式版"
```

## 注意

不要把这些文件上传到公开仓库：

- `keystore.properties`
- `release-keystore/`
- `.tools/`
- `local.properties`
- `.gradle/`
- `app/build/`

正式签名 APK 已放在：

`dist/field-image-capture-v2.0.2-official-release.apk`

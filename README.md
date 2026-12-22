> [!IMPORTANT]
> **田间图像采集软件已升级为 [田研 FieldMind](https://github.com/XuzheYang2Doc/FieldMind-Hub)。**
>
> 请前往 [FieldMind-Hub](https://github.com/XuzheYang2Doc/FieldMind-Hub) 查看使用手册，或直接[下载最新版 Android 应用和 Windows 工作站](https://github.com/XuzheYang2Doc/FieldMind-Hub/releases/latest)。本仓库保留旧版应用、文档和历史安装包。

# 田间图像采集 Android

面向田间小区拍照记录的 Android 应用。先导入 Excel 地图，再按 S 形或按列顺序逐个拍原图；需要快评时可以拍完勾等级，不需要快评时会直接进入下一张，适合现场连续采集。

当前版本：2.2.1
旧版安装包：https://github.com/XuzheYang2Doc/Field-data-and-image-capture-software/releases

## 主要功能

- 支持多个任务，任务之间的数据、图片和设置分开保存。
- 直接导入 `.xlsx` 地图式小区表，支持不规则布局、空白列、缺失小区、重复小区名和括号别名。
- 支持 S 形路线和按列顺序两种采集方式，可从地图左上、右上、左下或右下开始。
- 可按任务关闭图像采集，只录入病害等级、株高等表型信息。
- 调用系统相机拍摄原图，图片按日期、任务名和小区名自动命名；同一小区可以快速追加多张照片。
- 采集地图可视化显示未完成、已拍、完成、跳过和缺失状态。
- 快评字段、等级选项、表型类别、字段、单位和是否拍照都可在任务中设置。
- 中文语音播报下一个小区名，优先使用系统中文语音；系统语音不可用时自动使用内置离线中文音频。
- 支持复制旧任务，复用小区图和采集设置，复制后采集状态会重置。
- 支持导出任务包，包含 `records.csv`、`map_status.csv`、`task_info.txt`、`photos.csv`、`phenotypes.csv`、`measurements.csv` 和 `photos/` 原图目录。
- 支持选择导出保存位置，也可以结束任务后直接分享压缩包到 QQ、微信等应用。

## 基本用法

1. 新建任务，设置路线、地图起点、是否拍照、表型字段、连拍和语音播报。
2. 选择 Excel 地图并导入。
3. 在任务首页点击继续采集或开始连拍。
4. 按语音提示和地图状态逐个拍摄小区。
5. 采集结束后导出任务包，或直接结束并分享。



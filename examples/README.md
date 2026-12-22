# 练习文件 · Practice files

[快速入门](../docs/quick-start.md) · [Quick start](../docs/quick-start.en.md) · [首页](../README.md) · [Home](../README.en.md)

这些文件用的是虚构的小区和数值。点击文件名后下载原文件，另存工作副本。网页预览不能直接导入。练习中两个试验的编号相同，不会因此自动合并。

| 文件 | 用在哪里 | 先看一眼 |
| --- | --- | --- |
| [phone-map.xlsx](phone-map.xlsx) | Android 独立调查 | 选 `Field 12`，4 行 6 列，无表头，左上 A001，右下 A024 |
| [plots-24.csv](plots-24.csv) | Windows 建试验 | UTF-8，保留列名，24 行数据，8 份材料各有 3 个重复 |
| [paired.csv](paired.csv) | 工作站配对练习或纸笔复核 | 与“配对 t 检验”的内置示例相同。第一列是配对编号，B 组换过顺序 |

## 只看地图，也能试一试

从左上开始，沿第一列走到底，再从下一列往上走。到 A020 之后，下一站是哪里？

|  |  |  |  |  |  |
| --- | --- | --- | --- | --- | --- |
| A001 | A002 | A003 | A004 | A005 | A006 |
| A007 | A008 | A009 | A010 | A011 | A012 |
| A013 | A014 | A015 | A016 | A017 | A018 |
| A019 | A020 | A021 | A022 | A023 | A024 |

走到 A020 后，往上是 A014。S 形路线每到下一列就换一次方向。

## English

Download the original files and work on copies. All codes and readings are fictional. Matching plot codes across two practice projects do not link them automatically.

| File | Use | Check |
| --- | --- | --- |
| [phone-map.xlsx](phone-map.xlsx) | Standalone Android survey | `Field 12`, 4 rows by 6 columns, no header, A001 at top left and A024 at bottom right |
| [plots-24.csv](plots-24.csv) | New Windows trial | UTF-8 with a header, 24 plots, 8 entries with 3 replicates each |
| [paired.csv](paired.csv) | Paired analysis or a paper check | Same data as the built-in paired example. The first column is the pair ID. Group B is out of order |

Try the map above. Start at A001, walk down the first column and turn into the next one. From A020, the next plot is A014. The serpentine route changes direction at each new column.

## 再做两个练习 · Two more exercises

[六小区称量表 · Six sample weights](rice-six.csv)

按文本导入第一列，保留 001 的前导零。对照与低氮各三份，第四袋鲜重是零，第五袋缺干重。用每袋干重除以同袋鲜重，换算成百分数，再按处理求均值。你应得到对照 **25.20%**、低氮 **22.70%**，各两份有效。表中只列更正后的读数。按[称量实例](../docs/field-guide.md#weighflow)复核计算，不能用这六行数据推断施肥效果。

Read the first column as text to preserve 001. For each bag, divide dry weight by fresh weight and express the result as a percentage. Plot 004 has zero fresh weight and 005 lacks a dry weight. The means are **25.20%** for control and **22.70%** for low nitrogen, two usable bags each. The file contains final readings only. [Check the calculations](../docs/field-guide.en.md#weighflow). These practice data cannot establish a treatment effect.

[周调查小区表 · Weekly survey layout](weekly-144.csv)

按练习 3 的方法另建试验。12 行 × 12 列，W001 至 W144。每小区固定 5 株，安排 6 轮。一共应排 864 次小区调查、4,320 个单株观察位置。表里只有布局，没有填入病斑值或照片。

Repeat exercise 3 in a separate trial. Set up five plants in each of 144 plots and six rounds. Expect 864 plot visits and 4,320 plant observations on the schedule. The file contains a layout only.

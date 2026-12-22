# FieldMind 田研

**Field trials, phenotyping and data analysis** · Android / Windows · English / 中文

[中文](README.md) · [Quick start](docs/quick-start.en.md) · [User guide](docs/field-guide.en.md) · [Practice files](examples/README.md)

**Download**　[Android · ARM64](https://github.com/XuzheYang2Doc/Field-data-and-image-capture-software/releases/latest/download/FieldMind-Android-arm64.apk)　·　[Windows · x64](https://github.com/XuzheYang2Doc/Field-data-and-image-capture-software/releases/latest/download/FieldMind-Workstation-x64.exe)　·　[Release & checksums](https://github.com/XuzheYang2Doc/Field-data-and-image-capture-software/releases/latest)

![FieldMind trial layout on Windows and conversation screen on Android. Natural Language Interaction supports spoken and written Chinese and English. Researchers can design their own workflows in plain language.](images/en-home.png)

Last season’s seed is growing in a different field. Which plot did it come from? What did the plants look like at full heading? Was the height measurement ever corrected? Start with this season’s sowing record and follow the seed lot back to the original plot.

FieldMind links observations, photographs, samples and seed lots to field plots. For a solo survey, load an Excel plot map on an Android phone and collect data offline. For a team trial, schedule visits and assign plots on the Windows workstation. Back in the lab, check each observer’s readings and original photos.

[Plot map](#field) · [Natural Language Interaction](#voice) · [Intelligent Workflows](#workflow) · [Imaging](#rice) · [Samples](#samples) · [Statistics](#analysis) · [Seed lots](#seed)

<a id="field"></a>
## Find the right plot before taking a reading

Three plots carry the same entry. Which one should you select? In this [24-plot trial](examples/plots-24.csv), A001, A002 and A003 all contain MAT1, each in a different replicate. Match the ID on the field marker to the map so that each reading and photo stays with its replicate.

![Plot layout and plant height recorded for A001](images/en-field.png)

Start in the upper left and follow a serpentine route down the columns. The first column runs from A001 through A007 and A013 to A019. Turn into A020 at the end of the column and walk back towards A014.

| Job | How it works |
| --- | --- |
| **Walk the plots** | Import an Excel map, pick the sheet and choose a corner. Walk columns in one direction or use a serpentine route. Tap the map, search a code or scan a field marker. Copy the layout and settings for the next round. |
| **Take photographs** | Keep the originals, add multiple views of a plot and score it as you go. Turn off photography for measurement-only visits. Check the map for gaps before leaving the field. |
| **Record traits** | Record by whole plot or individual plant with custom fields, choices, units and ranges. Type, tap a form or dictate several readings in succession. When recording a position, inspect its accuracy. |
| **Work as a team** | Set up the trial once on the workstation and invite colleagues to join on their phones. Collect data offline and sync back in the lab. Independent readings from two observers stay separate so you can compare them later. |
| **Schedule visits** | Plan sampling by actual heading or growth-stage dates, bag counts and criteria. For weekly surveys, return to the same tagged plants and track missed visits. |

[Walk the first column](docs/quick-start.en.md#map) · [Join a trial](docs/field-guide.en.md#pair) · [Plan repeated visits](docs/field-guide.en.md#series)

<a id="voice"></a>
## Natural Language Interaction

Open **Assistant** on Android. You can speak or type in Chinese or English. Select A001 and say “Take a photo of this plot.” Once you have measured plant height and panicle length, dictate both readings together.

For successive observations, turn on **Continuous** and keep the conversation on screen. The phone listens again after each spoken response. Tap the microphone to interrupt playback and continue.

| Say | Check |
| --- | --- |
| “Record height 85 cm and panicle length 12 cm for A001.” | Check both traits, readings and units for this visit. |
| “Show height for A002.” | The answer refers to the neighbouring plot. A001 remains selected. |
| “Actually, change the last height to 86 cm.” | Check that the previous reading was 85 cm in A001. Panicle length stays at 12 cm. |
| “Undo the last change.” | Read which entry would be reversed. |
| “Select A002.” | Check that the selection has changed before giving the next readings. |

A change awaiting confirmation leaves the original reading intact. If wind makes a number hard to hear, cancel and type it into the form. If you miss the save confirmation, reopen the record before repeating the command.

![Android assistant controls and two practice screens showing a height correction with an unchanged disease score.](images/en-assistant.png)

*The assistant is on the left. The other two screens show [Try a record](docs/quick-start.en.md#practice) on the Android home screen. Height in practice plot A1 changes from 85 to 86.5 cm. The disease score stays at zero.*

[Field commands and confirmation](docs/field-guide.en.md#entry)

<a id="workflow"></a>
## Design research workflows in plain language

Open **Create & share** on the workstation and select a trial. Describe what to observe, when to visit and how many samples to collect per plot. Choose **Local rules** or use a configured **Local model** to draft or revise the workflow.

Select **Create or edit draft** and review the fields, units and schedule. Use **Dry run and check permissions** to see which plots the changes would affect. Only after you confirm will the workstation add the fields or plan to the trial. Export the template to share the rules with colleagues.

### Choose fields for a species survey

Select **Species survey** to review the species, taxon ID, count, survey duration and phenological stage fields. If you survey the same quadrats on two days, check that both visits record survey duration in minutes.

### When plots reach full heading on different dates

> Collect two bags 7 days after full heading and one bag 14 days after full heading.

In this example, plot 001 reached full heading on 10 July. Its sampling dates are **17 and 24 July**. Plot 002 reached full heading two days later, so its dates are **19 and 26 July**. Both visits for plot 003 stay pending until someone records its full heading date.

![Survey calendar with two sampling dates each for 001 and 002. Both rows for 003 show Date missing.](images/en-schedule.png)

*The first four visits were already overdue when this example calendar was opened. The last two have no due date yet.*

### Return to the same five plants each week

> Starting on 17 July, survey the same five plants in each plot once a week for six weeks.

Apply this rule to the [144-plot layout](examples/weekly-144.csv). The preview should show **864 plot visits and 4,320 individual plant observations**. These are scheduled counts. Check the actual observations for missing plants after each visit.

[Repeated visits and disease progress](docs/field-guide.en.md#series) · [Reusing and sharing workflows](docs/field-guide.en.md#models)

<a id="rice"></a>
## Measuring a rice leaf in a field photograph

Follow the leaf held horizontally across the photograph. The long brown patch on its lower left edge blends into the shaded water. Compare that margin across the three views.

![A hand holds a rice leaf over paddy water, with an elongated brown patch along the lower left edge.](images/rice-photo.jpg)

| First pass | After checking the margin | Candidate spots |
| --- | --- | --- |
| ![Part of the lower margin is missing](images/rice-initial-black.png) | ![Visible tissue restored](images/rice-black.png) | ![Candidate spots on the same blade](images/rice-overlay.png) |

The first outline enclosed 126,601 pixels. After checking the margin against the photograph and adding a point, the visible blade covered 130,664 pixels. At a threshold of 128/255, the software flagged 6,685 of those pixels as possible lesions, or **5.12%**.

Moving the threshold 25 levels in either direction gave fractions ranging from 4.90% to 5.36%. Areas hidden by fingers or outside the frame cannot be measured. The fraction alone cannot identify the cause of the spots.

![The operator checks the original, inspects the missing edge, restores visible tissue and views candidate lesions. The result still awaits review.](images/en-rice.gif)

To link a measurement to a plot, visit and plant, open the trial photograph in **Image analysis**. A physical area measurement requires a reliable scale in the plane of the leaf. Keep a confirmed zero, an automated non-detection and a missed visit distinct.

[Repeat the leaf review step by step](docs/field-guide.en.md#rice)

<a id="samples"></a>
## When the samples reach the lab

Scan a sample bag and check its plot of origin before weighing or splitting it. Dictate a weight, correct it or ask for the saved reading. Before calculating treatment means, run a workflow to flag missing or invalid weights.

<details>
<summary>See the six-bag example with dictation, corrections, exclusions and dry matter calculations</summary>

### At the balance, scan the bag and start hands-free entry

![Continuous dictation on bag 001. Fresh weight is 12.6 g. Dry weight changes from 3.4 g to 3.2 g. A final query retrieves the corrected value.](images/en-voice.gif)

*Recorded in the sample book using prerecorded synthetic speech and local recognition. Pauses have been shortened. Here the first reading was already saved when the speaker said “Confirm.”*

Bag 001 weighed **12.6 g** fresh. The operator first said 3.4 g for dry weight, then corrected it to **3.2 g**. The earlier reading remains in the history. The bag contributes once to the mean below.

[Field commands and confirmation](docs/field-guide.en.md#entry) · [Work through the six bags](docs/field-guide.en.md#weighflow)

### Check the dry matter calculations

Open **Sample plugins and workflows** in the standalone sample book. Describe the checks you want a plugin to make.

> Flag missing fresh or dry weights and fresh weights at or below zero. Calculate mass lost during drying and dry matter percentage for each bag.

Preview the steps and save the plugin. Start a workflow with that plugin, group the results by treatment and add a review before export. The sample book handles these instructions offline with built-in rules. You can reuse the steps for the next batch.

![The operator previews the formulas, runs the workflow and checks the exclusions for 004 and 005 before enabling export.](images/en-workflow.gif)

**Check one bag first.** Bag 001 lost 12.6 − 3.2 = **9.4 g** during drying. Its dry matter content was 3.2 ÷ 12.6 × 100% ≈ **25.40%**.

| Treatment | Bags included | Retained for review | Mean dry matter |
| --- | --- | --- | ---: |
| Control | 001, 003 | 005 lacks a dry weight | 25.20% |
| Low nitrogen | 002, 006 | 004 has a fresh weight of zero, so the ratio is undefined | 22.70% |

Two of the three bags in each treatment have usable weights. Calculate the percentage for each bag, give each usable bag equal weight and round the final mean to two decimal places. These practice data cannot establish a nitrogen treatment effect.

[Download the six weights](examples/rice-six.csv) · [Check formulas and exclusions](docs/field-guide.en.md#weighflow) · [Models and shared workflows](docs/field-guide.en.md#models)

</details>

The field marker identifies a plot. The sample label links to weights and subsamples. The seed label identifies a seed lot and its stock movements. Both kinds of bag can be traced back to their plot of origin.

- **A printer jams.** Find the last intact label, set the partial one aside and resume from the next number. Collect any voided labels and scan the replacements.
- **One bag becomes two.** Give each subsample a distinct ID and retain the parent bag ID. For a mixture, record every source bag.

<a id="analysis"></a>
## After collection

- **Disease progress.** The affected area on the same plant was 20% on both visits. Seven days apart, the visits contribute 140 percent-days to the area under the disease progress curve (AUDPC). A one-day rain delay gives 160 percent-days. If the second observation is missing, leave the interval blank.
- **Paired readings.** Matching by ID gives differences of 4, 2, 3 and 1. Subtracting in file order gives 8, 2, 3 and −3. Both average 2.5, but the spread changes. Verify experimental unit IDs before a paired t-test.
- **Statistical analysis.** Use trial records or import a table. Choose paired or independent tests, one-way or blocked ANOVA, rank tests, post hoc comparisons or multiple linear regression to match the design. Check which entries and replicates each environment contributes to a multi-environment summary.
- **Figures and archives.** Assemble panels from originals and check scale bars, units and resolution. Give colleagues the inputs, settings and results so they can repeat the analysis. Before moving computers, make a separate full backup and try restoring it in an isolated location.

[Match four pairs](docs/quick-start.en.md#pairs) · [Statistics and figures](docs/field-guide.en.md#analysis) · [Plugins and workflows](docs/field-guide.en.md#models) · [Backup and recovery](docs/field-guide.en.md#backup)

<a id="seed"></a>
## Next season, follow the seed lot back to its plot

A packet in section B, rack 3, slot 12 held 365 seeds. The following spring, 150 were sown. With no other stock movements, **215 seeds** should remain.

Open the new plot’s sowing record, check the lot and follow it to the plot where the seed was harvested. From there, look up last season’s plant heights, original photographs and sampling records.

[Samples, harvest and next season’s plots](docs/field-guide.en.md#samples)

<a id="begin"></a>
## Where to start

| Equipment | First task |
| --- | --- |
| **Android 8.0+ (ARM64)** | [Correct a height](docs/quick-start.en.md#practice) from 85 to 86.5 and check that the score stays at zero, then try the [phone map](examples/phone-map.xlsx). |
| **Windows x64** | Download the [24-plot table](examples/plots-24.csv), [create a trial](docs/quick-start.en.md#trial) and walk through saving, cancelling and correcting an entry. |
| **Both** | Set up a trial on the computer, invite the phone, then [reassign a practice photograph](docs/quick-start.en.md#photo) and verify both devices. |

## Q&A

**Q　Will there be an iPhone app?**

**A**　One slip in a rice paddy and you’ve just planted an iPhone. Would you risk it? Pick up a used Android on Zhuanzhuan instead. (Zhuanzhuan, pay up!!!)

## From One Seed Packet to the Next Season

![Film cover for From One Seed Packet to the Next Season](images/en-film.png)

## Privacy and license

Field entry and photography work offline. Check project permissions and the content of any request before using an external service. Keep real trial databases, precise coordinates, pairing codes and keys out of public reports.

See the [FieldMind noncommercial license](licenses/FieldMind-NC.txt) for terms covering the software and documentation. Third-party components retain their own licenses.

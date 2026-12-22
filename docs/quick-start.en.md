# Quick start · Six exercises for FieldMind

[Home](../README.en.md) · [中文](quick-start.md) · [User guide](field-guide.en.md) · [Practice files](../examples/README.md)

Use an empty practice project. Plot IDs, entries and measurements are fictional. With just the files, you can still trace the route and check which readings form pairs.

| Exercise | What you need | What to check |
| --- | --- | --- |
| [1. Correct one of two readings](#practice) | Android | The score stays at zero |
| [2. Walk to the end of a column](#map) | Android and an Excel map | The turn from A019 to A020 |
| [3. Create a trial with 24 plots](#trial) | Windows and a plot table | Cancel, save, correct and reopen |
| [4. Weigh the same sample twice](#weigh) | Continue from 3 | Dry matter changes from 30% to 25% |
| [5. Match four pairs out of order](#pairs) | Windows or a pencil | The difference for each ID |
| [6. Move a photograph to its plot](#photo) | Exercise 3 and an authorized phone | Where the original, history and measurements go |

On a computer, start at exercise 3. The map in exercise 2 and the table in exercise 3 illustrate two ways to start. **Create a shared trial once.** In exercise 6, join the workstation trial from the phone. Keep the local practice project separate.

<a id="practice"></a>
## 1. Change the height and keep the zero

Tap **Try a record** on the Android home screen. The practice plot is **A1**. The map later in this guide uses **A001** for a different exercise.

1. Leave the suggested text as it is, “set A1 height to 85 cm and score to 0”. Tap **Save practice**.
2. Suppose a second look at the scale shows 86.5 cm. The box now says “set height to 86.5 cm”. Tap **Save practice** again.
3. Tap **Undo last edit**. Compare the readings at each step.

| After | Height | Disease score |
| --- | ---: | ---: |
| First save | 85 cm | 0 |
| Correction | 86.5 cm | 0 |
| Undo | 85 cm | 0 |

Close the practice window and open it again. Both readings should be empty. This exercise clears on close and never syncs. A zero means you checked the plant. Leave an unobserved trait blank.

<a id="map"></a>
## 2. Which plot comes after A019?

Open [phone-map.xlsx](../examples/phone-map.xlsx) and look at the sheet named `Field 12`. Each cell represents one plot. A title in the first row would become another plot.

1. Tap **New survey** on the phone. Name the project `Phone practice` and choose **Use sample fields · height + score 0–2**.
2. In the collection options, select **Serpentine route** and **Top left**. Turn off **Capture images** for the project and **Announce the next plot** for this exercise.
3. Tap **Create and import Excel map**. Select the workbook and check that it covers 4 rows, 6 columns and 24 plots. Tap **Start entry**.
4. Check the plot code before entering each pair of readings. Tap **Save and continue** after each plot. Pause after the fourth one.

| Stop | Plot | Height (cm) | Score |
| ---: | --- | ---: | ---: |
| 1 | A001 | 85 | 0 |
| 2 | A007 | 88 | 1 |
| 3 | A013 | 82 | 0 |
| 4 | A019 | 90 | 2 |

**A020 comes next.** You went down the first column and are about to go up the second. The next three plots after A020 are A014, A008 and A002. If your route differs, check the starting corner and direction before changing any plot codes. Leave the remaining plots blank. On the task page, open **Check plots · fill gaps**.

<a id="trial"></a>
## 3. Cancel the first time

On Windows, go to **Trials → New trial**. Download [plots-24.csv](../examples/plots-24.csv) and keep the column headings. The coordinates match the phone map. This file also lists material and replicate IDs.

1. Enter `Field 12` for the trial, `Station 1` for the site and `2027` for the year. Select the breeding template.
2. Use **Import plot table**, select the CSV and click **Check & preview**. Look for 24 plots and 8 entries with 3 replicates each. A001, A002 and A003 are separate plots of MAT1.
3. Check orientation, template and units. Tick the confirmation box, then click **Create trial with provenance**. Under **Field survey → Plots & entries**, select A001, visit **General**, target **Whole plot**.
4. Type `85` under **Plant height · cm**. Click **Save changes** and cancel the confirmation. The form still shows 85. No observation has been saved.
5. Click **Save changes** again. Check the plot, trait and unit before confirming. Look for A001 and 85 cm in the saved entry.
6. Change the reading to `86.5`. Under **Reason for correction or withdrawal**, enter “Misread the scale. Checked against the field reading.” Save and confirm. Refresh and return to the same visit, plot and target. You should see 86.5 cm.

![The Field 12 map after saving 85 cm for A001 and before making the correction.](../images/en-field.png)

If a colleague measured the plant independently, give their reading its own **Independent measurement** ID. That keeps both observations.

<a id="weigh"></a>
## 4. One bag, two dry weights

In `Field 12`, open **Samples & harvest → Samples & seed** and find **Samples & weights**.

1. Expand **New, split or mixed sample**. Select A001, General and Whole plot. Enter code `S-01` and type `leaf`. Leave the source list empty for a new sample. Click **Register sample**.
2. Check that **Current sample** reads `S-01 · A001`. Choose **Fresh**, enter `100` g and click **Save reading**.
3. Choose **Dry**, enter `30` g and save. The dry matter percentage is 30%.
4. After weighing the sample again, you establish that the correct dry weight is 25 g. Select **Dry** again, enter `25` g, click **Save reading** and give the reason “Reweighed and checked the balance reading.”

![S-01 with a fresh weight of 100 g, dry weight revision 2 of 25 g and a dry matter percentage of 25%.](../images/en-weights.png)

The fresh weight stays at revision 1. Dry weight is now at revision 2. Dry matter is **25 ÷ 100 × 100% = 25%**. The earlier 30 g reading is still in the history. Count this bag once. A missing or zero fresh weight cannot serve as the denominator.

<a id="pairs"></a>
## 5. Both groups have four rows. Can you subtract them in order?

Open [paired.csv](../examples/paired.csv). Group A starts with P1. Group B starts with P3. Find the B reading for P1 before doing any subtraction.

1. Open **Statistics & export → Statistics**. Check that the selected destination is a practice space. Use pasted or imported data and select **Paired t**.
2. Click **Load example**. The built-in example matches the CSV. Change the last row from `P1,B,4` to `P5,B,4`. Click **Preview sample**. Both groups have four rows, but their IDs differ. You should be unable to run the test.
3. Click **Load example** again and confirm replacement of the practice text. Preview the sample, check the design and exclusions, tick the review box and click **Run and save results**. This saves a run marked as an example.
4. Start with **Matched by ID**. The difference is B minus A.

| ID | A | B | B − A |
| --- | ---: | ---: | ---: |
| P1 | 0 | 4 | 4 |
| P2 | 2 | 4 | 2 |
| P3 | 5 | 8 | 3 |
| P4 | 7 | 8 | 1 |

The mean difference is **2.5**. Subtract in file order and you get 8, 2, 3 and −3. The mean is still 2.5. Reordering a complete column leaves its mean unchanged, but here it changes the spread of the paired differences and the test result. In a real trial, keep unmatched IDs visible until you can establish which observations belong together.

![Four units matched by ID, with a mean difference of 2.5. The report is marked as an example.](../images/en-paired.png)

<a id="photo"></a>
## 6. The marker says A002. The entry says A001.

Use two paper markers labelled A001 and A002. Keep this exercise separate from field data. You need a practice workstation and a phone [paired with it and invited to Field 12](field-guide.en.md#pair). Use the same visit and a whole-plot photo.

1. While entering data for A001, take a picture of the A002 practice marker. Note the filename and time. Save and sync. First open the original under A001 on the computer.
2. Check the original against the paper marker. On the phone, return to the A001 entry for that visit. Tap **Review, void or reassign photos**. Find the photo by thumbnail and time and tap **Void or reassign**.
3. Enter `A002` under **New plot code** and give a reason such as “Checked the original against the A002 practice marker.” The button should read **Reassign**. **An empty target changes the action to void.** If you are unsure, tap **Back**.
4. Choose **Sync & review → Resume sync**. Refresh the workstation and open both plots. A001 should still have its 86.5 cm reading and a history of the photo assignment. Find the original among the current photos for A002.
5. If a leaf measurement depended on the old assignment, check that it no longer appears in the formal results. Reopen the image under the correct plot and review the annotation and measurement. Reassignment clears the plant link. Check the individual plant separately.

If either device shows a pending review, failed transfer or conflict, keep the phone data and the original. Follow [the sync checks](field-guide.en.md#sync), then [verify a full backup](field-guide.en.md#backup).

[Home](../README.en.md) · [User guide](field-guide.en.md)

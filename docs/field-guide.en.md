# FieldMind user guide

[Home](../README.en.md) · [中文](field-guide.md) · [Six exercises](quick-start.en.md) · [Practice files](../examples/README.md)

Use the phone for observations and the workstation for scheduling, review and archiving. Work through the tables in a separate practice project. The last section uses a field photograph of a rice leaf.

| When | Where to look |
| --- | --- |
| Before leaving | [Devices](#start) · [Create a survey or trial](#create) · [Pair and join](#pair) |
| In the field | [Enter and correct readings](#entry) · [Photos and plants](#photos) · [Check and sync](#sync) |
| In the lab | [Samples, harvest and sowing](#samples) · [Leaf measurements](#leaves) · [Field photograph](#rice) · [Repeated visits](#series) |
| Preparing results | [Statistics, figures and archives](#analysis) · [Models and workflows](#models) · [Six bags](#weighflow) |
| Handing over | [Backup, recovery and replacement phones](#backup) · [Troubleshooting](#help) |

<a id="start"></a>
## 1. Check which trial you have open

One plot can have several visits, and a single visit can include several plants. When looking up a reading, check **trial and season → visit → plot → whole plot or individual plant → trait and unit**. For independent readings, check the measurement ID too.

| Device | Before you leave |
| --- | --- |
| Android | Use an ARM64 device with Android 8.0 or later. Check free space, camera, map, tasks and the original photos you need. Allow microphone and location access as needed. |
| Windows | Use an x64 computer. Open the local workstation from its launcher. Check the trial and storage location. Confirm that each phone has its assignment. |

Keep operating system protections on. Verify the source, signature and file digest through a trusted channel before installing. Stop if verification fails. Before changing devices, back up the workstation and preserve unsent phone records separately. Try a restore in an isolated location.

For an independent survey, follow the phone instructions below. For a shared trial, one person sets it up on the workstation and invites the others. Open browser sessions from the launcher. Never bookmark or forward a temporary session address.

<a id="create"></a>
## 2. Bring in the field layout

### An independent survey on a phone

Choose **Tasks → New survey** and enter a project name. Choose survey fields or tap **Use sample fields · height + score 0–2**. Under **Collection and traits (optional)**, check the route, corner, units, choices and valid range.

- Fields marked **Include in quick entry** are required to finish an entry. If a trait was not observed, leave it missing or document the skipped plot.
- For readings alone, turn off **Capture images** for the project. For photographs, check both the project switch and the relevant trait. Continuous capture and announcements have separate settings.
- Tap **Create and import Excel map**. Choose the sheet. Put one plot code in each cell. Store codes such as `007` as text. Mark unavailable positions `NA`. Keep titles, notes and totals off the map.
- **Serpentine route** changes direction at the end of each column. **Column order** starts every column from the same side. Check two corners and the first five plots before collecting. Resolve duplicate names against row, column, aliases and field markers.

[Walk through a practice map](quick-start.en.md#map)

### A shared trial on the workstation

Open **Trials → New trial**. Enter the name, site and season. Choose the template and examine **Fields and units**. Distinguish disease scores from percentages, and check the height unit and date format.

Choose **Import plot table** for Excel, CSV or TSV. Supply one row per plot. With no table, use **Create grid** and enter the rows, columns and prefix. Grid numbering runs across rows. The walking route is a separate choice.

| Column | Example | Check |
| --- | --- | --- |
| `plot_code` | A001 | A unique label in this trial, including leading zeros |
| `row`, `col` | 1, 1 | Orientation as seen from the edge of the field |
| `material` | MAT1 | The same material can occupy several plots |
| `treatment`, `block`, `replicate` | control, 1, 1 | Assignments from the trial design, independent of file order |

**Preview sends the entire file to the connected workstation.** If it contains unrelated sheets, first make a copy with just the one you intend to use. Click **Check & preview**, compare plot and material counts, replicates, gaps and units, then tick the review box and select **Create trial with provenance**. Fix problems in a copy and keep the source table.

After recording begins, use a design revision to change a code or a position. Record why it changed. If units or definitions change, create a new trait so that earlier readings keep their original meaning.

<a id="pair"></a>
## 3. Pair the phone, then join the trial

Pairing identifies the workstation. An invitation gives the investigator a role in a particular trial. A physical label identifies a plot, plant, sample or seed lot. Use the scanner for the task at hand.

1. Connect both devices to the same trusted private network. In the Windows launcher, choose **Phone pairing → Enable LAN → Show QR**.
2. On the phone, choose **Tasks → Connect computer → Scan pairing code**. Compare the address, station ID and certificate fingerprint with the workstation in front of you. Tap **Connect**. Manual pairing also requires a one-time code. Refresh expired codes on the workstation.
3. On the workstation, open the intended trial and click **Invite**. Assign a role for each person's tasks. On the phone, tap **Join existing trial** and scan the trial invitation from the connection page.
4. After the first sync, compare the trial, site, season, plot count and visit on both devices. Open the day's work. If you need original photos in the field, retrieve them and check that they open offline.
5. Check access to separate sample and harvest books individually. A new identity starts without the previous user's permissions. For a replacement phone, see [recovery](#backup).

Keep codes, QR screenshots and session addresses private. If the certificate changes, compare the new fingerprint with the person responsible for the station. Cancel if the address or identity differs.

<a id="entry"></a>
## 4. Read the field marker before entering a value

### Entry forms

Open the next pending plot from the task card or locate it on the **Map**. Check visit, coordinates, plot and target. Select the plant first for individual measurements. When you see a draft, check its original plot.

Use the units shown and follow the scoring scale for the trial. Tap **Save and continue**, or **Save & return to check** when filling a gap. Read the plot and value on the receipt before moving on. If you cannot observe a plot, tap **Skip → Skip plot** and record the reason in your notes. Saved entries and photos remain. Drafts stay unsubmitted. When returning, explicitly reopen the skipped entry and record the actual time.

### Assistant

Select a task with plots and open **Assistant**. Start by typing. Dictation needs microphone access. After noise, a screen lock or a headset disconnect, check the transcript and last receipt.

| Task | What to say | What to check |
| --- | --- | --- |
| Look up a neighbour | Show height for A002 | Your original plot remains selected. Say “Select A002” to move |
| Enter two traits | Record height 85 cm and panicle length 12 cm for A001 | Both traits must exist. Check the plot, both numbers and units |
| Write a note | Record a note for the current plot: see A002 | Select the plot first and enable the notes field. A002 belongs in the text |
| Correct the last reading | Actually, change the last height to 86 cm | Verify the last edit was for this plot and trait. Use the form if unsure |
| Undo an edit | Undo the last change | Read which entry will be affected |

While the proposed change is awaiting confirmation, the reading has not changed. Check the target, trait, previous value, new value and unit. Tap **Confirm operation** or **Cancel**. The workstation asks you to **Review this action** and offers **Back to edit** or **Confirm and submit**. You have two minutes. After a timeout, a change of target or an edit to the request, start again from the current record.

Resolve uncertain values such as “85 or 86” before submitting. Give each plot its own clear instruction. For long text, keep the original and split it into complete requests. If a response fails after you confirm, reopen the entry first to see whether it was saved.

### A second reading

A misread scale calls for a correction and a reason. A colleague taking a separate measurement needs another **Independent measurement** ID. A return visit next week needs a new visit. All three can refer to the same plot.

<a id="photos"></a>
## 5. Take, review or move a photo

Include the relevant plot marker when needed. Select the plant before a plant photograph. For a leaf, lay it flat, keep the ruler in the same plane and aim the camera squarely at it. Keep the unedited original.

Check the thumbnail, time and plot. Use **Take another photo of this plot** to add a view. If interrupted, open **Review pending photo** on the task page. Wait for the camera to finish writing and check the original target. A saved picture can still have an unfinished form.

| Situation | Action |
| --- | --- |
| The image belongs to another plot | On the old plot's entry screen, open **Review, void or reassign photos → Void or reassign**. Supply the new code and reason and tap **Reassign**. On Windows use **Plots & entries → Photos for this target → Reassign**. Make the correction on one device, then sync. |
| Accidental shutter release | Check the file, give a reason and void it. On Android a blank target changes the button to **Confirm void**. Use **Back** to leave. The original and history are kept. |
| The correct plot is unclear | Leave it for review and check with the photographer. |
| Someone else has moved the image, even back to its first plot | Refresh the workstation and review the current assignment and history before doing anything else. |

After a move, the old plot retains the history. The new plot counts the photo. The plant link is cleared. Check whether the old plot needs another photograph. Its height reading stays where it was. Exclude results tied to the previous assignment from formal outputs. Review the original, plant, scale and masks under the correct plot before accepting a new measurement.

<a id="sync"></a>
## 6. Check twice, once in the field and once at the workstation

**Before leaving the field**, open **Check plots · fill gaps**. Check pending and skipped plots, required fields and missing photos. Return to the original plot for a missing entry. Leave unobserved values blank. Open **Sync & review** to see what is still on the phone.

**Back at the workstation**, verify the station and investigator, connect to the trusted network and tap **Resume sync**. On the workstation open **Check phone sync**. Compare trial, visit, investigator, entries and original photos. Reopen recent corrections and verify each important original.

| Phone status | Next step |
| --- | --- |
| Draft on device | Return to the plot, finish the form and submit it. A draft is local |
| Queued or History queued | Keep the task. Resume transfer with the original workstation |
| Awaiting pull | Check receipts. Use **Receive without sending** if available before re-entering anything |
| Entries to review or Source reviews | Read the issue. Verify the author, target and order of changes. Document your decision before restoring or retrying |
| Transfer issues or Verify file transfer | Compare the original and the receipt. For an interrupted first upload, use **Check and restore** on the existing item. Avoid sending a second copy under another name |
| Archived | Automatic transfer has stopped. Check dependent edits before restoring the original item. Archiving does not establish receipt |
| Conflicts | Select **Load station conflicts**. Preserve both readings for review |

### Two people entered different heights

Open **Trace & review** on the workstation. Compare the earlier value, both readings, times, investigators, targets and units. If a value was entered incorrectly, use **Keep current**, **Accept submitted** or **Enter correct value** as appropriate. If the readings are independent, select **Save independently** and give the measurement an ID. Enter the reason and click **Resolve**. Sync again and reopen the plot on each device. If the evidence is inconclusive, leave the conflict open.

**If sync stops.** If the devices report an incompatibility, pause transfers. Keep the phone queue and an emergency copy. Confirm the station, trial and investigator before reconnecting. An image voided before the first transfer may exist only on the phone. Check for the original even if its correction has arrived.

<a id="samples"></a>
## 7. Trace a sample into the next season

### Check where the label goes

In **Labels & scan**, choose the object and template. Check media width, spacing, printer and quantity. Print one test label and scan it using the intended scanner. Match a field marker to a plot or plant, a sample label to a sample code and a seed label to a lot. Cover nearby codes so that the camera sees one at a time.

A print queue can report success before paper comes out. After a jam, find the last complete label. If label 35 is intact and 36 is half printed, set the damaged label aside and resume at 36. Pause if the sequence is unclear. Retrieve voided labels and scan their replacements.

### Weigh, split or mix

In the trial's **Samples & seed** tab, register the sample and its origin. Match **Current sample** to the bag before saving a field, value and unit. For a reweighing, select the original field and enter a reason. Use the same sample and units for both weights. [Try it with S-01](quick-start.en.md#weigh).

For a split, give each child a new code and select one source. For a mixture, select every source. Keep the original codes. Open independent sample or harvest books from **More tools**. Link an entry to a trial when the original evidence supports the match.

### Harvest, store and sow

Check the selected plot and the seed bag. Record lot, quantity, unit and storage location. Record a reason for each stock movement. At sowing, select the destination trial and plot for the new season. For example, a lot of 365 seeds with 150 sown and no other movements should have 215 remaining. Under **Trace & review**, trace the new plot back to the seed lot and the original plot. Then follow it forward from the original plot.

<a id="leaves"></a>
## 8. Check the outline before measuring lesions

1. In **Image analysis**, check where the record will be saved. To preserve field provenance, select the plot and original image from the trial using **Use photo**. Check the provenance of any separate upload to personal storage.
2. Open **Scale and white balance**. Choose **Mark two points**, enter the true distance and unit, mark the endpoints and click **Apply calibration**. Check another equal span if possible. Perspective, curling and a ruler above the leaf plane can bias area. If in doubt, keep the pixel counts and area fraction and withhold physical area.
3. Under **Leaf**, select **Manual · Draw or import** or an available segmentation model. A mask marks the pixels belonging to the leaf. Zoom in on the tip, edges and holes. Alternate between the original, the overlay and the black background. Look for dark lesions lost to the background.
4. Under **Lesions**, examine each region. Check suggestions by eye. Revising the leaf requires a fresh lesion mask. Divide the number of lesion pixels inside the leaf by the number of leaf pixels and multiply by 100%. Count overlapping areas once.
5. Record your reason and complete the checks. Select a **Review decision** and click **Record decision**. Under **History and export**, examine **Revisions**, then choose **Reviewed CSV · current leaf** or the batch export of reviewed results.

| Finding | Decision |
| --- | --- |
| Lesions are visible and their boundaries have been checked | **Confirm measured lesions** |
| The entire leaf is readable and the reviewer has established zero visible lesions | Create an **Empty lesion mask**, document the check and select **Confirmed zero (0%)** |
| The tool found none and you cannot confirm absence | **Not detected (no value)** |
| No assessment was made | **Not surveyed (no value)** |

When a photo is unreadable, calibration is doubtful or the underlying image has changed, keep the original and the reason for deferring the measurement. An area fraction describes visible regions in the image. It cannot identify the pathogen.

<a id="series"></a>
## 9. Record the date of each visit

**Schedule by growth stage.** Under **Plans & visits**, try two bags per plot at jointing, two at seven days after full heading, one at fourteen days after full heading and a seed harvest at maturity for selected plots. Review the date rule, offset, number of bags and selection for each round. Record full heading separately for each plot. Flag missing dates and recheck tasks and printed labels after changing a date.

**Follow disease over time.** Choose **Weekly survey**. Enter the start date, number of rounds, interval in days and plants per plot. Click **Review & save plan**. Saving fixes the cohort. For each round use **Record** and check the same plants, actual observation time and source of readings.

The area under the disease progress curve (AUDPC) uses actual dates. Click **Show curve** and check dates, means and missing counts. Suppose the same plant measured 20% on both June 1 and June 8 at the same time of day. The area is `(20 + 20) ÷ 2 × 7 = 140 %-days`. If the second visit took place on June 9, the interval is eight days.

For missing, skipped or unreviewed inputs, examine the plant records and revisions. Never fill a gap with zero or substitute planned dates for actual ones. When inputs are complete, an owner or reviewer can select **Save derived result** and **Trace saved result**. Recheck the curve after revising the inputs.

<a id="analysis"></a>
## 10. Prepare tables, figures and a research bundle

### Check which observations entered the analysis

Open **Statistics & export → Statistics**. Choose the destination, data source and method. For trial readings check trait, visits, grouping, units and review status. For a pasted or imported table check empty rows, duplicate IDs and groups. Sync recent phone corrections before running a workstation analysis.

Click **Preview sample**. Distinguish repeated readings on one plant from biological replicates. Check paired records by experimental unit. Review design and exclusions, then click **Run and save results**. Read inclusion and exclusion details, effect sizes and diagnostics. Keep example runs in the practice space. [Check four pairs](quick-start.en.md#pairs).

### Assemble a figure

Open **Statistics & export → Figure panels** or **More tools → Figures** in the launcher. Check the originals, revisions, scale bars, units and captions. Reopen the export to check pages, pixel dimensions, resolution and provenance. Use drafts for discussion. Review the source data before preparing a final figure. Keep draft markings intact.

### Pick the file for the job

| Goal | File or command | What else to keep |
| --- | --- | --- |
| Send a readable table | CSV from the measurement or analysis view | Units, visits, pairing keys and exclusion reasons |
| Preserve a phone task | **Export and share → Save on this device** | Check the scope, gaps and originals. Preserve pending transfers separately |
| Protect pending work offline | **Sync & review → Export emergency copy offline** | Use protected storage. Check the originals and history manifest |
| Let a colleague check the calculation | **Research archive** in the trial, or **Statistics & export → History & archives** | Original ZIP, a separately recorded SHA-256 digest, methods and revision history |
| Move the workstation | **Settings → Backup and restore** in the launcher | Full encrypted backup, separate digest and passphrase kept apart |

In the launcher select **More tools → Verify bundle**. Open the original ZIP and compare the reported digest with a trusted separate copy. Check file integrity, source records and recomputed results separately. Keep older results unverified where evidence is absent. Review sampling, annotations and conclusions independently. Check access rights before sharing a bundle that may contain photos, locations, trial identifiers or revision history.

<a id="models"></a>
## 11. Optional model services and workflows

Forms, maps and manual masks work without an external model. For a custom task, use practice data in **Create and share**. Check input fields, units, affected records and steps. Run a trial, check which entries changed, then save a separate copy.

- **Local model.** In **Settings → Local model**, check the endpoint, model and protocol. Test text and tools separately and verify where data go. Review each suggested change. Keep the original records when disabling the model.
- **External service.** Have the project owner review the provider, selected content and costs. Use it with explicit consent and the appropriate permissions. Recheck consent after restarting. Keep entire databases, pairing details and unauthorized sample data out of requests.
- **Imported workflows and plugins.** Check the source, revision history, digest and permissions. Try them in an isolated practice environment and examine every intended read or write. Stop if the runtime or approval is missing. Review generated code before execution.

<a id="backup"></a>
## 12. Test a restore before you need one

### On the original computer

1. Pause new entries. Check pending transfers and save an emergency copy on phones with unresolved work. Record counts for plots, samples and originals in each trial.
2. Open **Settings → Backup and restore** from the launcher. Leave the backup window open and close the workstation and any other writers. The daily database checkpoint omits original photographs.
3. Select **Create encrypted backup**. Check the source directory and choose a separate destination. Use a dedicated passphrase of at least 12 characters. Keep it apart from the backup. Record the SHA-256 digest from the receipt.
4. Select **Verify backup** and compare with the separate digest. Keep another copy on protected independent media. If verification fails, preserve both the source and failed copy.

### Restore to a new location

Choose **Restore to new profile**. Keep the original intact and leave phone connections off. Open the restored profile and check station, trials, investigators, readings, history, photos and samples. Open several original images. Check important readings against their revisions. **Only one workstation copy may receive field data at a time.**

Old device credentials and unused invitations expire on the restored copy. Handle private model configuration separately. Pair and grant access again after checking the copy. If the original station remains active, revoke any lost device on that station too.

### Replace a phone or change investigators

If the old phone is available, preserve and reconcile pending data. If lost, revoke access and document the missing scope. Start the replacement phone empty. After pairing, the owner checks the device and investigator before linking it to an existing identity. Stop if the new phone shows existing projects or history. Preserve prior authorship and grant the incoming investigator a separate identity.

<a id="help"></a>
## 13. What to check first

| Symptom | First check |
| --- | --- |
| A001 seems to have vanished | Distinguish practice A1 from trial A001. Check season, visit, plant, independent measurement and local drafts |
| One phone shows 85 but another does not | Find the save receipt, then the transfer and workstation receipt. The other phone must also receive updates |
| The phone paired but there is no trial | Check the trial invitation and role. Separate books have their own grants |
| The fingerprint or investigator changed | Pause transfers and verify the station and certificate with the owner |
| The exported table omits a measured leaf | Check current plot assignment, scale, mask revision and human decision. Find superseded results in history |
| Storage ran out or a save was interrupted | Stop writing. Preserve originals, drafts and the queue. Check whether the last entry was saved before retrying |
| The browser session expired | Reopen from the launcher. If necessary use **Settings → Export diagnostics**. Review logs for private data before sharing |

At handover, identify unresolved plots, photos that exist on the phone alone and the source records behind each export. Keep the app, local storage and current database intact until all records have been reconciled.

<a id="weighflow"></a>
## Worked example · From dictation to dry matter

### Check one bag

Open the standalone sample book from **More tools**. In a practice book, check bag 001 and choose **Weigh → Start hands-free**. Pause after each phrase and read the response.

| Say | Check |
| --- | --- |
| Fresh weight twelve point six grams. | Look for 12.6 g. If asked to confirm, check the value first. |
| Dry weight three point four grams. | Dry weight is 3.4 g. Fresh weight is unchanged. |
| No, make that three point two grams. | Check that this corrects dry weight. Ask “What is the dry weight?” |

If you have switched bags or lost track of the last change, stop listening and check the table and history. For trial samples, follow section 7. An ID shared by two books does not establish that two entries are the same weighing.

### Reuse the checks

1. Open the [six-bag table](../examples/rice-six.csv). Read IDs as text. The file holds final readings. Work on paper or check each bag’s treatment and weights in a practice book. Leave missing values blank.
2. In **Sample plugins and workflows**, describe a plugin to flag missing weights and fresh weights ≤ 0, then calculate mass loss and dry matter percentage. Select **Preview steps**. Both weights must be in grams. Check that loss is fresh minus dry weight and dry matter is dry weight divided by fresh weight times 100.
3. Save the plugin. Start a workflow with it, average dry matter by treatment and require review before export. These steps run offline. Run on the practice book and inspect the individual rows before reading group means.

| Check | Expected result |
| --- | --- |
| 001 | Mass loss 9.4 g and dry matter about 25.40% |
| 004 and 005 | Zero fresh weight and missing dry weight, respectively. Keep both rows and exclude both ratios from the means. |
| Control and low nitrogen | Two valid bags each. Equal weighting gives 25.20% and 22.70%, respectively. |

Round only the final means. In a real trial, identify the experimental unit from the design. Multiple bags from one plot may be subsamples of a single replicate.

<a id="rice"></a>
## Field photograph · Check the lower edge

Open the [rice photograph](../images/rice-photo.jpg) in **Rice quick review**. This tool saves a separate review. To link a measurement to a trial, start with the trial photograph as described in section 8.

1. Extract the leaf held across the middle. Switch between Photo and Black. Find the notch beside the long brown patch on the lower left.
2. Enter a reason and choose **SAM + Leaf**. The original point was near (388, 596) on the 1600 × 1200 analysis image. Compare all three flagged areas with the photo. Each contains visible tissue here. Check every new image separately.
3. At a threshold of 128/255 the fraction is 6,685 ÷ 130,664 ≈ **5.12%**. Moving the threshold 25 levels either way gives 4.90% to 5.36%. This shows sensitivity to the threshold. The hidden and off-frame parts of the leaf cannot be measured.

![The original field photograph after review of the leaf outline. Orange indicates possible lesions.](../images/en-leaf.png)

The review box is still clear. Inspect spots at the margin, shadows and glare before accepting a result.

[Back to the guide](#start) · [Exercises](quick-start.en.md) · [Check six samples](#weighflow)

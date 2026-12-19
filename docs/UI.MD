# Mobile — UI Specification

Layout, components and states for the Compose app. Tokens are shared with the web
(`docs/DESIGN.md` §2–§4); sizes here are dp/sp and Android-specific.

## 1. Colour usage

| Element | Fill | Border / line | Text |
|---|---|---|---|
| Screen background | `paper` `#F7F6F3` | — | `ink` |
| Card, sheet, list row | `surface` `#FFFFFF` | 1dp `line` `#C9C6BF` | `ink` |
| Primary text | — | — | `ink` `#12181B` |
| Secondary text, meta | — | — | `ink-muted` `#475569` |
| Focus ring, selected segment, active icon | — | 2dp `water` `#0E7C86` | `water-ink` `#0B5F66` |
| Filled accent under white text (active mode) | `water-ink` | — | `surface` |
| Primary button | `ink` | — | `surface` |
| Severity `severe` | 12% tint | 1dp `severe` | `severe` |
| Severity `moderate` | 12% tint | 1dp `moderate` | `moderate` |
| Severity `minor` | 12% tint | 1dp `minor` | `minor` |
| Severity `inconclusive` / no target defect | `paper` | 1dp `line` | `ink-muted` |
| Error / failed sync | — | — | `severe` |

`water` is never used as a background behind white text (it sits near 5:1). Filled accents
that carry white labels use `water-ink`. There is no green anywhere in the palette, and no
"success" colour: a scan with nothing found is neutral grey with an explicit sentence.

Severity is always icon + word + colour: ▲ severe, ● moderate, ○ minor, ? inconclusive.

## 2. Spacing and shape

- Grid 4dp. The only spacing values are **4, 8, 12, 16, 24, 32, 48**.
- Page horizontal padding 16dp; card inner padding 16dp; list row vertical padding 12dp.
- Gap between related items 8dp, between groups 24dp, above a sticky action 16dp.
- Radii: 12dp controls, buttons, fields, icon tiles, image thumbnails; 16dp cards, sheets, hero cards; 999 chips and pills.
- Borders 1dp `line`. Elevation is **0** everywhere. No `shadowElevation`, no tonal
  elevation, no `surfaceVariant` tints. A sheet may carry a 2dp top border in `line`.
- Minimum touch target 48dp, even when the visual is 32dp (chip, icon button, pill):
  wrap in `Modifier.size(48.dp)` / `minimumInteractiveComponentSize`.

## 3. Component inventory

| Component | Dimensions | Detail |
|---|---|---|
| Severity chip | height 32dp, radius 999, padding 8dp h | icon 16dp + 6dp gap + word in `meta` 14/400. Never colour alone. Does not wrap |
| Metric tile | height 96dp, radius 16, padding 16dp | surface fill, 1dp `line` border; caption `meta` 14 muted on top, value `numericLarge` 32/600 below. No sparkline, no trend arrow |
| Empty state | centred column, 72dp icon badge | 72dp water-12% circle with 32dp `waterInk` Solar icon, `title` 24/600 ink (max 2 lines), `body` 16 muted centred (max 4 lines), optional 56dp secondary action capped at 240dp wide |
| Coverage bar | height 8dp, radius 999, full width | track `line`, fill `ink`, gap 12dp to the mono percentage in `meta` 14 |
| Mode segmented control | height 44dp, radius 12, 2 segments | container 1dp `line` on `paper`; active segment fill `water-ink`, label `surface` 16/400; inactive label `ink`. Equal widths |
| Sync pill | height 28dp, radius 999, padding 10dp h | dot 6dp + 6dp gap + text `meta` 14. Offline dot `ink-muted`, synced dot `water`, failed dot `severe` |
| Primary button | height 56dp, full width, radius 12 | fill `ink`, label `surface` 20/600. Wrapped label grows to 64dp |
| Secondary button | height 56dp, 1dp `line`, radius 12 | label `ink` 16/400 |
| Text button (inline) | 48dp target, no border | label `water-ink` 16/400, underlined only for "Forgot password" |
| Shutter | 72dp circle, bottom centre | 4dp ring `ink`, inner disc `surface` 56dp. Inner 24dp from nav bar inset |
| Torch toggle | 48dp icon button, top-right | filled `ink` disc when on, outline when off; TalkBack "Torch on/off" |
| Note row (on Result) | height 56dp, 1dp `line`, radius 12 | label `meta` 14 muted, value `body` 16, chevron 16dp |
| Record row | height 88dp, radius 12, padding 12dp v | surface fill, 1dp `line` border; line 1: canal name `body` 16 + severity chip right-aligned; line 2: `meta` 14 muted timestamp + sync state |
| App bar | height 56dp, no elevation | title `title` 24/600, 1dp bottom `line`, trailing icon 48dp. Back navigation uses a 48dp Solar Icons Linear `AltArrowLeft` icon in a circular target, TalkBack "Back" (`nav_back`) |
| Bottom navigation | height 64dp + navigation bar inset, full width, no elevation | surface fill, 1dp top `line`, 5 equal tabs: Home, Assigned, Scan, Records, Settings. Each tab is centred with a 24dp Solar Icons Linear glyph (Home, ClipboardList, Scanner, DocumentText, Settings) inside a 56dp × 32dp pill indicator, a 4dp gap, then a `meta` label (`nav_home`, `nav_assigned`, `nav_scan`, `nav_records`, `nav_settings`) inside a ≥48dp target, `Role.Tab` selectable. Active tab: water-14% pill behind a `waterInk` icon with `waterInk` SemiBold label; inactive: transparent pill, `inkMuted` icon and Normal label |
| Filter chip (Records) | height 32dp, radius 999, 1dp `line` | selected: `ink` fill, `surface` label |

## 4. Screens

Global frame: app bar 56dp, content 16dp horizontal padding, sticky action area 16dp above
the gesture inset. One scroll container per screen; the sticky action never scrolls away.

### 4.1 Sign in

```
Full-screen paper Box, centered, scrollable
  [ CanalGuardLogo ]                     centered, 24dp below
  [ Sign-in card ]                       surface, 16dp radius, 1dp line, 16dp padding
    Sign in to continue                  title 24/600, ink
    Use the worker account provided…     meta, inkMuted
    (Firebase warning, when shown)       meta, severe
    Email                                56dp
    Password                             56dp   (48dp eye toggle inside)
    (error message, when present)        meta, severe
    [ Sign in ]                          56dp primary, 12dp radius
```

Centered content column capped at 420dp, 24dp padding, 24dp vertical spacing between the
logo and the card; card content is spaced 16dp. Fields use 12dp-radius outline style with
1dp `line`; error state outline `severe` plus a `meta` 14 message below the field.

### 4.2 Home — Worker dashboard

The Home tab is the signed-in worker's dashboard. It is a single scrollable body padded
16dp on `paper`, spaced 16dp, under a 56dp "Dashboard" app bar:

```
[ Profile hero card ]                     waterInk, radius 16, padding 20/24
  56dp surface avatar (initials / spinner / User icon)
  WORKER DASHBOARD                        meta SemiBold, +1sp tracking, surface 85%
  Worker name                             title 24/600, surface
  Worker email / workspace fallback       meta, surface 85%
Status row                                SpaceBetween, centred
  [ Offline · cached ]  sync pill        only when showing cached assignments
  Refresh                                 text button, right-aligned
  status message                          meta, inkMuted (when present)
[ Assigned work  N ] [ In progress  M ]   two 16dp-radius metric tiles, gap 12
Scan mode                                 section 20/600
  [ Damage | Waste ]                      CanalGuardModeSegmentedControl, 48dp target
[ Scan canal ]                            primary button, 56dp, 12dp radius, full width
Assigned work                    View all  section 20/600 + text button
  shared AssignmentCard × up to 2         16dp-radius surface card, onClick opens detail
    40dp water-12% ClipboardList tile     + location name (section) + priority pill
    siteType · human status               meta, inkMuted
    work summary                          body 16, ink, max 2 lines
    MapPoint · directions                 meta, inkMuted, max 2 lines
    AltArrowRight                         trailing 20dp, inkMuted
  or centered EmptyState                  "No assignments yet" + Refresh secondary action
```

The profile hero is non-interactive; profile management lives in Settings. The avatar shows
the worker's initials when the profile is loaded, a 24dp spinner while loading, and a Solar
Icons Linear `User` glyph otherwise. Name/email fall back to "Loading profile…" /
"Fetching your profile…" while loading, or "CanalGuard worker" / "Field inspection workspace"
without a profile. The metric tiles show the active assignment count and the count with
status `in_progress` (numeric-mono values). The "Scan mode" `CanalGuardModeSegmentedControl`
selects Damage or Waste (session-only, shared with the Scan tab and carried through
`WorkerScreen.Camera`/`Result`; `CameraScreen` shows the matching banner). "Scan canal" opens
the Scan tab; "View all" opens the Assigned tab and the empty-state Refresh action reloads
assignments in place. Tapping a preview card opens Assignment detail. When assignments come
from cache, the status row shows the `Offline · cached` pill; "Refresh" reloads assignments
without leaving the Home tab. A load or save message is shown in `inkMuted` under the row.
Saving an investigation returns to the dashboard with the success message.

### 4.2.1 Assigned work (Assigned tab)

Assigned work is its own bottom-navigation destination (the second tab, clipboard glyph,
label "Assigned", `nav_assigned`) and keeps the full list/detail flow under a 56dp "Assigned
work" app bar:

- Top row: "1 active assignment" / "N active assignments" meta on the left, with the
  `Offline · cached` sync pill below it when `showingCachedAssignments` is true; "Refresh"
  text button on the right.
- Message line: `inkMuted` when it starts with "Showing cached", otherwise `severe` when a
  message is present.
- Centered `CanalGuardEmptyState` (ClipboardList badge, "No assignments yet", Refresh
  action) when there are no assignments; otherwise a `LazyColumn` of shared `AssignmentCard`
  rows (gap 12dp, bottom padding 24dp).
- Assignment detail keeps the 56dp app bar with back button and a sticky "Start scan" primary
  action. Its scrollable body contains 16dp-radius cards: an Overview card (40dp `MapPoint`
  badge, site type, human status + priority, canal name, coordinates, and — when both
  coordinates are present — a full-width `CanalGuardSecondaryButton` "Open in maps" under
  the coordinates meta), a Directions card (32dp `Route` badge + section heading), and a
  Requested work card (32dp `ClipboardList` badge + section heading, work body, optional
  instructions meta). "Open in maps" opens a generic `geo:` intent chooser
  ("Open location in maps") for Google Maps or any installed maps app, with a web Google
  Maps fallback (`https://www.google.com/maps/search/?api=1&query=<lat>,<lng>`) when no maps
  app resolves; `AndroidManifest.xml` declares a `<queries>` entry for the `geo` scheme.
- The Scan tab's no-assignments panel action ("Go to assignments") and the dashboard's "View all" both open
  this tab. Assignment detail and Scan context hide the bottom navigation and use the
  48dp back icon button.

- `features/assignments/LocationMaps.kt` builds the map intents with pure JVM-testable
  `buildGeoMapUri` (`geo:<lat>,<lng>?q=<lat>,<lng>` plus an optional URL-encoded label in
  parentheses, e.g. `(Matina%20Aplaya)`) and `buildWebMapUri`. `openLocationInMaps` resolves
  the `geo:` intent (visible via the manifest `<queries>` block), starts a chooser so any
  installed maps app works, falls back to the web Google Maps URI on no resolution or
  launch failure, and adds `FLAG_ACTIVITY_NEW_TASK` for non-Activity contexts. Failures are
  swallowed with `runCatching` so the button never crashes the screen.

### 4.2.2 Scan entry (Scan tab)

`features/scan/ScanEntryScreen.kt` is camera-first: tapping the Scan tab opens the camera
in camera mode immediately, with the bottom navigation still visible below the camera
content. A compact `CanalGuardCard` selection panel is overlaid at the top center of the
camera preview (16dp side padding, offset below the cancel/torch row and mode banner) and
contains: a `CanalGuardMetaText` "Scan mode", the full-width
`CanalGuardModeSegmentedControl` (Damage/Waste), and a 56dp `CanalGuardNoteRow`
("Assigned task" / selected location name or "Select an assigned task") that opens a
"Choose assigned task" Material 3 `AlertDialog` (16dp sheet radius, surface container,
zero tonal elevation) listing a `CanalGuardNoteRow` per active assignment (location name
label, work value) with a "Cancel" `CanalGuardTextButton`; tapping a row selects the task
and closes the dialog. The selected mode is the same session-selected mode as Home
(`AppViewModel.selectedMode` / `setSelectedMode`), so choosing a mode on either page
updates the camera banner and the mode carried into `WorkerScreen.Result`.

The panel is open initially while no assigned task is selected; selecting a task (or
tapping the panel's "Done" `CanalGuardTextButton`) collapses it and shows the camera
unobstructed. Once a task is selected and the panel is closed, a 48dp circular paper-90%
scrim button at the top-right (Solar `Settings` icon, content description "Change scan
mode or assigned task") replaces the panel and reopens it when tapped. Switching the task
from the reopened panel closes it again. The camera preview is visible immediately, but
the shutter stays disabled and the capture action early-returns while the panel is open or
no task is selected: the framing hint reads "Select an assigned task to start scanning"
when no task is selected and "Confirm your selection to enable the camera" while a selected
panel is still open. When there are assignments but no selection the panel shows "Select an
assigned task to enable the camera."; when there are no assignments it shows "No assigned
tasks available. Go to Assigned work." with a "Go to assignments" text button. The
camera's cancel/back arrow returns to the Assigned work tab (`openAssignments`). After
selecting a task and closing the panel (optionally switching Damage or Waste) the shutter
captures a still, and `ScanEntryViewModel.onPhotoCaptured` routes to
`WorkerScreen.Result` through `AppViewModel.completeCapture(assignment, photoPath)` with
the session mode. Parameterless previews cover the empty panel, a selected task, and a
Waste-selected panel.

### 4.3 Camera

| Region | Content |
|---|---|
| Top banner 40dp | `DAMAGE` / `WASTE` — fill `ink`, text `surface` 14/600, tracking +1 |
| Preview | full-bleed, `PreviewView` `FILL_CENTER`, no crop of the framing hint |
| Framing hint | *"Fill the frame with the canal surface"* — `paper` 90% pill, `body` 16, 16dp above the shutter |
| Torch | 48dp, top-right, 16dp inset |
| Cancel | 48dp, top-left |
| Shutter | 72dp circle, bottom centre, 24dp above inset |

Inline hints (*"Too dark"*, *"Hold steady"*) replace the framing hint for 2 s. They are text,
not toast, and never overdrawn on the shutter.

Implementation note: `features/scan/CameraScreen.kt` composes CameraX 1.7 `PreviewView`
(`FILL_CENTER`) under the chrome. It reuses `CanalGuardCameraModeBanner`, a 48dp
`CanalGuardBackButton` labeled "Cancel" (top-left with a paper-90% circular scrim for
contrast over the preview), `CanalGuardTorchToggle` (shown only when the camera has a flash
unit), the paper-90% `CanalGuardFramingHint` pill, and the 72dp `CanalGuardShutter`. The first
Camera open requests CAMERA; denied access shows a full-screen explanation with the copy above
and "Open settings", rechecking on `ON_RESUME`. Binding failures show a full-screen
"Camera unavailable" fallback ("Could not start the camera. Try again." / "Try again"), and
captured JPEGs are written temporarily to `cacheDir` before the scan context screen opens.
`CameraScreen` also accepts optional `captureEnabled: Boolean = true`,
`captureDisabledHint: String? = null`, and a `selectionOverlay` `BoxScope` slot (defaults
preserve the Assignment Detail direct-camera route); the Scan tab uses them to overlay the
selection panel and gate the shutter/hint until a task is selected.

### 4.4 Result

`features/result/ResultScreen.kt` renders `WorkerScreen.Result` behind a "Result" top app bar whose
back arrow returns to the camera for a retake. The root `BoxWithConstraints` sizes the photo
area to 45% of the available viewport height: a full-width 16dp-radius (`CanalGuardRadii.sheet`)
`surface` box with a 1dp `line` border. It decodes `photoPath` (resolved through
`resolveLocalPhotoFile`, accepting both `file://` URIs stored in Room and raw paths) with a downsampled
`BitmapFactory` call and displays the image with `ContentScale.Crop` and content description
"Captured photo"; a missing path, missing file, or decode failure falls back to a neutral
placeholder ("No photo captured." / "Photo preview unavailable on this device.") with no crash.
When decoded boxes are present, the severity-coloured 2dp stroke / `surface` halo
overlays below are drawn over the displayed photo via the shared `DetectionBoxOverlay`.

The scrollable body (16dp padding, 16dp spacing between blocks) then shows, in order:

- **Assessment states** — while `isAssessing`, a card with a spinner and "Assessing…" replaces
  the verdict/metrics and Save is disabled. On `assessmentError`, the card shows the error
  copy in `severe` (default "Scan did not complete — retake"), a muted "This scan was not saved.
  Retake the photo to try again." line, and a "Retake photo" secondary action; Save is disabled
  so a half-record is never saved. When `assessment == null`, an honest neutral card reads
  "Assessment unavailable" / "No assessment result is available for this scan. You can still
  add a note and save this scan on this device." with no severity, recommendation, metrics, or
  category badges; Save remains allowed because the local capture can still be kept.
- **Verdict & severity** — verdict in `title` 24/600 sentence case (e.g. "Possible damage
  detected"). No-target statuses (`NO_TARGET_DEFECTS_DETECTED`, `NO_DAMAGE_DETECTED`,
  `NO_WASTE_DETECTED`) use the assessment's neutral sentence (falling back to "No target defect
  visible in this photo." / "No damage detected in this photo." / "No waste detected in this
  photo.") and hide the severity chip. Otherwise the `CanalGuardSeverityChip` (label
  `Severe` / `Moderate` / `Minor` / `Inconclusive`, icon + word + tone) appears when severity
  is recorded, beside an optional muted "Mode: Damage/Waste" meta line.
- **Visual encoding badges** (`features/result/DetectionVisualEncoding.kt`) — one
  `DetectionCategoryBadge` per present `DetectionCategory` in a horizontally scrollable row:
  a 32dp rounded-12dp tinted icon tile + 8dp gap + `meta` label, never colour alone — Damage
  (`DangerTriangle`, `severe` / `severeTint`), Waste (`TrashBinTrash`, `moderate` /
  `moderateTint`), Metal (`Wrench`, `minor` / `minorTint`), announced to TalkBack as
  "`<label>` category".
- **Metric tiles** — two `CanalGuardMetricTile`s in one row (8dp gap): Detections and Coverage.
  Coverage is formatted from the 0..1 ratio as `0%` at zero, `<0.1%` below 0.1%, one decimal
  below 10% (e.g. `0.2%`, `0.4%`), and a whole percent from 10% up (e.g. `12%`) so small
  nonzero coverage never rounds to `0%`; TalkBack announces the same precision ("Coverage,
  less than 0.1 percent", "Coverage, 0.2 percent", "Coverage, 12 percent"). Absent or
  invalid values show "—" with "not recorded" semantics; no fabricated counts or confidence
  numbers.
- **Recommendation** and **Action** sections — `section` headings with `body` 16 copy, falling
  back to muted "No recommendation recorded." / "No action recorded." when blank.
- **Note row** — 56dp `CanalGuardNoteRow` ("Note" / note text or "Add a note") opening a
  Material3 `AlertDialog` with a "Worker note" multiline `CanalGuardTextField` and Cancel /
  Done `CanalGuardTextButton`s; Done commits the draft through `onNoteChange`.
- **Feedback card** — optional NPS-style form: "Feedback", "How likely are you to recommend
  CanalGuard to another field worker?", "0 = Not likely · 10 = Very likely", 11
  `CanalGuardFilterChip` scores (0–10, 48dp minimum width, horizontally scrollable
  `selectableGroup`), and an optional multiline "Feedback comment (optional)" field. Feedback
  is optional and never blocks Save.

A sticky bottom Save area (16dp padding) holds the 56dp primary "Save" button, disabled while
saving, while assessing, or after an assessment error. Save first copies the captured JPEG from
`cacheDir` into app-private `filesDir/photos/<inspectionId>.jpg` via `LocalPhotoStore`
(setting `photoPath` to its `file://` URI; the photo stays local only and is never uploaded),
then upserts a `LocalScanRecordEntity` into the Room database `canalguard.db` (`scan_records`,
Room schema v3) with `syncState = "pending"` and normalized `detectionBoxes` encoded as compact
local-only text (`DetectionOverlayCodec`), then calls `AssignmentRepository.syncLocalRecord(finalRecord)`
best-effort so the direct Firestore write includes the full assessment/mode/coverage/feedback/
versions payload and the `has_photo` boolean for both Damage and Waste (never photo paths,
URIs, bytes, or raw detection boxes). If photo storage fails the worker stays on Result with a
"Not enough storage — free some space, then save." alert; if the local insert fails the worker
stays on Result with a "Could not save result" alert (and any newly copied photo is deleted);
if only the remote call fails the local record keeps its pending state and `lastError`, and the
app returns to Home with "Result saved on this device. Sync pending." Otherwise it returns to
Home with "Result saved.".

Detection-box overlays are drawn over the decoded Result photo via the shared
`features/result/DetectionBoxOverlay.kt` composable: normalized (0..1) source-photo boxes
from `DetectionOverlayMapper` (the same target-class allowlist as the assessment engine;
blocked face/animal/unknown classes never produce boxes; no labels or confidence values
carried) are mapped through the `ContentScale.Crop` scale/offset in a
`Canvas(Modifier.matchParentSize())` clipped to the photo's 16dp shape. Each box is a 2dp
stroke in the assessment severity colour (`severe` / `moderate` / `minor`, `inkMuted` for
inconclusive or absent severity) over a `surface` halo (a 4dp halo stroke drawn beneath) —
no labels on boxes, no confidence numbers. On Save, `ResultViewModel` passes
`ResultUiState.boxes` in `SaveResultRequest`; `RecordRepository.saveResult` encodes them with
`DetectionOverlayCodec.encodeDetectionOverlays` into `scan_records.detectionBoxes` (Room
schema v3, `MIGRATION_2_3` adds the TEXT column) so Record detail can redraw them after
Save/restart. Boxes are local-only and are never uploaded or synced to Firestore. Overlays
are cleared on error or blocked paths. Live captures with `assessment == null` show the honest "Assessment unavailable"
state, while parameterless previews cover populated (moderate severity, badges, metrics,
note, score 8 with comment), no-assessment, assessing, error, and no-target results. The
Result screen never uses green, never labels a no-detection result "safe" / "passed" / "OK",
and never fabricates detections, metrics, or recommendations.

### 4.5 Note sheet

Bottom sheet, radius 16dp top, 2dp top border. Title `section` 20/600, six preset chips
(wrapped, 32dp, 8dp gaps), free-text field 96dp, character counter `meta` 14 (limit 300),
"Done" 56dp. Height wraps content, max 70% of screen.

### 4.6 Records / Record detail

The Records tab has a "Records" top bar and a body padded 16dp horizontally / 12dp vertically
with 12dp spacing. The status row shows the visible record count (`meta`: "No records",
"1 record", "N records"), the sync pill ("Offline · N pending" when loaded from cache, or
"N pending" when any pending record exists), and a "Refresh" text action. Below it are a
"Canal ID or name" search field (`CanalGuardTextField`) and a row of `CanalGuardFilterChip`
controls: "From date" / "To date" open the native `DatePickerDialog` and show the selected
`yyyy-MM-dd` date when active, with a "Clear" text action when any filter is active. Filtering
matches case-insensitive substrings over canal ID, canal name, location ID, location name, and
record ID; the date range is inclusive on the record's captured date in the device time zone
(records without a timestamp fail active date filters).

Rows are newest first, grouped by day under a `meta` 14 SemiBold date header ("Dec 17, 2026",
"Unknown date"), and reuse `CanalGuardRecordRow` (canal display name fallback, time, severity
chip — missing severity renders neutral Inconclusive — and per-row sync state Pending / Synced /
Failed; failed rows stay visible). States are distinct: centered spinner + "Loading records…"
on initial load, centered error message + "Try again" when no records are cached, a small
"Refreshing records…" row above existing rows on refresh, centered `CanalGuardEmptyState`
(DocumentText badge, "No scans yet", "Your saved scans will appear here. Start with Scan canal.",
"Scan canal" action) when there are no records, and "No matching scans" / "Try changing the
canal search or date range." with "Clear filters" when filters exclude everything.

Detail has a "Record" top bar with the back icon; the sync pill (Pending / Synced / Failed) sits
in a compact row directly under the app bar because the 48dp trailing slot is too narrow for
text (and "Not yet on the server." accompanies Pending). The scrollable 16dp-padded body shows:

- **Local photo area** at 4:3 (16dp radius, `surface` fill, 1dp `line` border) — decoded from
  `photoPath` via `resolveLocalPhotoFile` (accepts the `file://` URI stored in Room and raw
  paths; `WorkerViewModel.openRecord` overlays the local Room `photoPath` and local
  `detectionBoxes` onto synced Firestore-only records so the private photo and its
  local-only boxes still display). When the bitmap decodes and `record.boxes` is non-empty,
  the shared `DetectionBoxOverlay` redraws the persisted boxes over the photo with the same
  severity-coloured styling as Result (4dp `surface` halo + 2dp severity stroke under
  `ContentScale.Crop`, no labels/confidence); deleted/missing photos show only their
  placeholder with no boxes. Neutral placeholder with the
  Camera glyph and copy, in priority order: `photoDeleted` or a present `photoPath` whose file
  is missing/undecodable → "Photo removed from this device." / "The scan record is still
  saved."; `hasPhoto` set without a local path → "Photo is not available on this device." /
  "Photos stay on this phone."; otherwise "No photo on this device." / "Photos stay on this
  phone."
- **Delete photo action** — when `!photoDeleted` and a local `photoPath` is present and the
  parent supplies `onDeletePhoto`, a severe `CanalGuardTextButton` "Delete photo from this
  device" sits 8dp below the photo area. Tapping opens a "Delete photo?" `AlertDialog` (16dp
  sheet radius, `surface` container): "The photo will be removed from this phone. The scan
  record stays saved." with severe "Delete photo" and "Cancel" text buttons. Confirming calls
  `WorkerViewModel.deleteRecordPhoto`, deletes only files inside app-private `filesDir/photos`,
  clears `scan_records.photoPath` via `LocalRecordStore.clearPhotoPath` while keeping the
  record row, sync state, feedback, assessment, note, and remote Firestore record, and shows
  the `photoDeleted` placeholder.
- **Verdict** (`title` 24/600): "No target defect visible in this photo." /
  "No damage detected in this photo." / "No waste detected in this photo." for `NO_*` statuses,
  "Visible condition recorded" when severity exists without a status, else "Assessment not
  recorded". Severity chip only when severity is present (Inconclusive is neutral); otherwise
  "No severity assessment recorded." in `meta`. When a scan mode was recorded, a muted
  `CanalGuardMetaText` "Scan mode: Damage" / "Scan mode: Waste" appears directly below the
  severity chip near the verdict.
- **Metric tiles** in one row (12dp gap): Detections and Coverage, using the shared
  `formatCoveragePercent` / `coverageContentDescription` formatting (`<0.1%` and one decimal
  below 10%, whole percent above, "—" when absent), with localized content descriptions
  ("Detections, 3", "Coverage, 12 percent", or "not recorded").
- **Recommendation** section (`body`, "No recommendation recorded." when absent).
- **Worker note** in a `surface` card ("No note was added." when blank) plus the immutable-record
  copy "Records cannot be edited. Scan again to add a correction."
- **Meta block** in `caption` 12: Timestamp, Canal ID, optional Schema version, Model version,
  App version, Record ID, and severe "Last error: …" when sync failed. (The scan mode is shown
  near the verdict, not repeated here.)

`features/records/RecordRepository.kt` reads Firestore `inspections` (nested `assessment` with
top-level fallbacks) into `ScanRecord`, reads Room `scan_records` best-effort, and merges the
two: remote-only rows are preserved, local rows overlay matching remote ids with the local
photo path/has-photo flag, local detection boxes (decoded from `scan_records.detectionBoxes`
when non-empty, falling back to remote boxes), assessment fields, sync state, and `lastError`
(remote non-blank fallbacks fill local gaps), and local-only pending/failed records are
appended newest-first with the shared id tie-break. Normalized boxes live only in Room
(`scan_records.detectionBoxes` compact text via `DetectionOverlayCodec`, schema v3 +
`MIGRATION_2_3`); Firestore payloads/rules are unchanged and never carry boxes. On a remote failure, non-empty local rows are returned as a
cache fallback (`fromCache = true`); otherwise the load error surfaces as before. Because
merged rows already carry the local `photoPath`, the Records list/detail can display local
photos directly (`openRecord` still overlays the local Room `photoPath` as a best-effort
fallback). Photos stay in app-private `filesDir/photos` and `RecordSyncWorker`/`syncLocalRecord`
only send the `has_photo` boolean, never the URI, path, or bytes.

### 4.7 Settings

Scrollable body padded 16dp on `paper`, with a full-width 16dp-radius `waterInk` profile
header card followed by grouped `surface` cards (16dp radius, 1dp `line` border, 16dp inner
padding, zero elevation). The profile header and menu rows are `Role.Button` with merged
TalkBack semantics:

- **Profile header** — `waterInk` card with a 56dp `surface` circular avatar showing uppercase
  1–2 character initials from the worker's name/email (or a small spinner while loading, or a
  user glyph when no profile is available), the profile name and email (or
  "Loading profile…" / "Worker account" placeholders), and a 20dp trailing chevron. Tapping
  opens the worker account details loaded from `users/{uid}`.
- **Menu card** — 56dp icon menu rows with a 32dp rounded-12dp `paper` icon container holding
  a 20dp `waterInk` Solar Icons glyph, ink label, muted supporting line, and 16dp trailing
  chevron, separated by 1dp `line` dividers:
  - **Profile** — supporting "Worker account"; opens worker account details loaded from
    `users/{uid}` (name, email, role, account active/disabled, worker ID) with loading,
    error + retry, and loaded states. The loaded Profile sub-screen shows a centered
    16dp-radius `waterInk` hero card (72dp `surface` avatar initials, name, email, and
    capitalized role + Active/Disabled status) above read-only Name, Email, Role, Account,
    and Worker ID rows.
  - **Change password** — supporting "Update password"; opens a three-field form (current,
    new, confirm); requires at least 12 characters and a different password; re-authenticates
    before updating.
  - **About the app** — supporting "Version `<version>`"; opens the logo, app description,
    safety note, and read-only info rows (56dp each): app version, model version, schema
    version, language, pending sync count. App metadata lives in About; Settings only shows
    the version as supporting text.
- **Theme card** — header row with a 32dp 12dp-radius `paper` icon tile (Solar Icons Palette glyph) and a
  "Theme" section title plus "Choose Light, System, or Dark." supporting line, followed by
  Light / System / Dark filter chips. Selection is persisted locally
  (`canalguard_preferences` / `theme_mode`) and applied immediately. System follows device
  appearance. Dark mode uses a dark `paper`/`surface`/`line`/`ink`/`inkMuted` palette with
  water and severity accents tuned for dark surfaces; no green.
- **Sign out** — modern menu row in its own `surface` card with a 32dp `severeTint` tile and
  `severe` Logout glyph, no trailing chevron, disabled with "Signing out…" while signing out.

Profile, Change password, and About are sub-screens: the bottom navigation is hidden and
the app bar carries a 48dp Solar Icons `AltArrowLeft` back icon button (TalkBack "Back").
No worker-facing accuracy numbers; model file names only.

## 5. States

| Screen | Loading | Empty | Offline | Error |
|---|---|---|---|---|
| Sign in | button shows spinner, label hidden, still 56dp | — | banner: "Connect once to sign in" | field-level message, plus "Check your connection" for network codes |
| Home | "Loading profile…" / "Fetching your profile…" hero placeholders, assignment metrics still shown | centered EmptyState "No assignments yet" / "Your supervisor will assign work. Refresh when connected." with Refresh under Assigned work | pill `Offline · cached` in status row; message "Showing cached assignments. Reconnect to refresh." | status message in `inkMuted`; e.g. "Could not load assignments. Try again." or "Signed in, but assignments could not load. Try Refresh." |
| Camera | shutter disabled, `line` ring | — | identical to online; no network banner in camera | permission denied: full-screen explanation + "Open settings" |
| Result | "Assessing…" card with spinner replaces verdict/metrics while `isAssessingResult`; Save disabled | no assessment yet → neutral "Assessment unavailable" card (Save still allowed); status `NO_*` → neutral sentence, chip hidden | save still allowed: local photo copied to private storage + Room record saved as `pending`, then best-effort Firestore save ("Result saved on this device. Sync pending." when remote fails) | "Scan did not complete — retake" in `severe` + "Retake photo" secondary action; Save disabled; photo storage failure shows a "Not enough storage — free some space, then save." alert and local save failure shows a "Could not save result" alert, both staying on Result |
| Records | centered spinner + "Loading records…" (small "Refreshing records…" row when rows already exist) | centered EmptyState "No scans yet" / "Your saved scans will appear here. Start with Scan canal." with "Scan canal" action; filtered-empty shows "No matching scans" + "Clear filters" | status pill "Offline · N pending" / "N pending"; every row shows its own sync state | centered "Could not load records. Try again." + "Try again" when empty; message above rows when cached; failed rows stay visible as `Failed` and detail shows `Last error` |
| Record detail | — (photo decode is synchronous; placeholder shows until a bitmap is available) | "No photo on this device." / "Photos stay on this phone."; unavailable copy when only `has_photo` is known | `Pending` pill + "Not yet on the server." | "Photo removed from this device." / "The scan record is still saved." when the JPEG is gone or deleted (`photoDeleted`); severe "Delete photo from this device" confirmation action when a local photo URI exists; severe `Last error` in `meta` when sync failed |

Empty and offline are different states; never render one as the other. No screen ever
shows "0 results" for an error.

## 6. Hard rules

1. Page padding 16dp, spacing from `{4, 8, 12, 16, 24, 32, 48}` only.
2. Radii 12 / 16 / 999 only (12 controls/buttons/fields/icon tiles, 16 cards/sheets/hero, 999 pills/chips).
3. Elevation 0. A 1dp `line` border replaces every shadow.
4. Touch targets ≥ 48dp; visual size may be smaller.
5. Severity = icon + word + colour, in that order, always all three.
6. No green. No "safe", "passed", "OK" styling for a no-detection result.
7. Body text ≥ 16sp; nothing in the scan path below 14sp.
8. Numbers in mono with `fontFeatureSettings = "tnum"`.
9. Colour comes from `Theme.kt`; no hex literal in a composable.
10. Every icon button has a TalkBack label from `strings.xml`.
11. Every state in §5 exists in code; a missing state is a bug, not a polish item.
12. One primary button per screen.

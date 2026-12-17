# CanalGuard Compose Components

Package: `com.wendev.canalguard.ui.components`
Path: `app/src/main/java/com/wendev/canalguard/ui/components/`

All components read colours from `MaterialTheme.canalGuardColors`, type through
the typography components in `Text.kt` (which enforce the `CanalGuardTextStyles`
scale and heading semantics), spacing from `CanalGuardSpacing`, and radii from
`CanalGuardRadii` (see `ui/theme/Tokens.kt`). They follow `docs/UI.MD`: 0 elevation,
1dp `line` borders, 12/16/999dp radii, 48dp minimum touch targets, and no hard-coded
hex colours.

## Catalog

| File | Composables / types | UI.MD mapping and notes |
|---|---|---|
| `Text.kt` | `CanalGuardDisplayText`, `CanalGuardTitleText`, `CanalGuardSectionText`, `CanalGuardBodyText`, `CanalGuardMetaText`, `CanalGuardCaptionText`, `CanalGuardNumericLargeText`, `CanalGuardNumericMetaText` | Role-specific wrappers over Material 3 `Text`: `display`/`title`/`section` default `ink` with heading semantics; `body` default `ink` with optional `textDecoration`; `meta` default `inkMuted` with optional `fontWeight`/`letterSpacing`; `caption` default `inkMuted`; numeric roles use mono `tnum` on `ink` and default to single-line, non-wrapping. UI code uses these instead of raw `Text`. |
| `Logo.kt` | `CanalGuardWordmark(modifier, color)`, `CanalGuardLogo(modifier, showMark)` | Sign-in wordmark in `display` 32/600 (heading semantics). Logo adds a decorative 32dp rounded WaterInk tile showing the `ic_launcher_foreground` resource artwork, 8dp gap. |
| `Buttons.kt` | `CanalGuardPrimaryButton(text, onClick, modifier, enabled, loading)`, `CanalGuardSecondaryButton(text, onClick, modifier, enabled)`, `CanalGuardTextButton(text, onClick, modifier, enabled, underlined, color)` | §3 primary/secondary/text buttons, 12dp control radius. Primary is ink fill, surface `section` label, `heightIn(min = 56dp)`, zero elevation; `loading` swaps the label for a 24dp surface spinner. Secondary is transparent with 1dp line border and ink `body` label. Text button is 48dp target, water-ink label, optional underline. |
| `TextFields.kt` | `CanalGuardTextField(...)`, `CanalGuardPasswordField(...)` | Outline text field: 12dp radius (`CanalGuardRadii.control`), surface fill, 1dp line border, water focus, severe error; `meta` label/error, `body` input. Password field adds a 48dp visibility toggle with a 24dp Solar Icons eye/eye-off icon and `password_show`/`password_hide` labels. |
| `SeverityChip.kt` | `enum SeverityLevel`, `CanalGuardSeverityChip(severity, label, modifier)` | §3 severity chip: 32dp tall, pill radius, 16dp Solar Icons severity icon (danger triangle, bold circle, linear circle, question circle) + 6dp gap + `meta` word, 12% tint fill with matching 1dp border/text; Inconclusive uses paper/line/ink-muted. Clears child semantics and announces "Severity, `<label>`". |
| `MetricTile.kt` | `CanalGuardMetricTile(caption, value, modifier, contentDescription)` | §3 metric tile: 96dp min height, 16dp radius (`CanalGuardRadii.sheet`), surface fill, 1dp line border, 16dp padding, `meta` caption and `numericLarge` value. Clears semantics to the supplied localized description. |
| `CoverageBar.kt` | `CanalGuardCoverageBar(progress, percentageText, modifier)` | §3 coverage bar: 8dp pill track in `line`, ink fill clamped 0..1, 12dp gap to a non-wrapping `numericMeta` percentage, with `progressBarRangeInfo`. |
| `ModeSegmentedControl.kt` | `enum DetectionMode`, `CanalGuardModeSegmentedControl(selected, onSelect, modifier, enabled)` | §3 mode segmented control: 44dp visual, 12dp control radius, 1dp line border on paper, equal segments, selected fill `waterInk` with surface label, inactive ink label. 48dp touch wrapper, `selectableGroup` + `Role.RadioButton`; disabled dims and blocks. |
| `SyncPill.kt` | `enum SyncPillState`, `CanalGuardSyncPill(state, text, modifier)` | §3 sync pill: 28dp tall, pill radius, 10dp horizontal padding, 6dp state dot (ink-muted/water/severe) + 6dp gap + `meta` text, surface fill, 1dp line border. Announces `text`. |
| `AppBar.kt` | `CanalGuardTopAppBar(title, modifier, onBack, navigationIcon, trailingIcon)`, `CanalGuardBackButton(onClick, modifier, contentDescription)` | §3 app bar: 56dp on paper, `title` 24/600 heading, optional 48dp start/end icon slots, 1dp bottom line, no elevation. Passing `onBack` renders `CanalGuardBackButton` in the 48dp start slot: a circular 48dp target with the 24dp Solar Icons Linear `AltArrowLeft` glyph in `ink` and TalkBack label `nav_back` ("Back"); a custom `navigationIcon` slot takes precedence. |
| `BottomNavigation.kt` | `enum CanalGuardBottomNavTab` (`Home`, `Assigned`, `Scan`, `Records`, `Settings`), `CanalGuardBottomNav(selected, onSelect, modifier)` | §3 bottom navigation: surface bar with no elevation and a 1dp top `line`, 64dp content height plus `navigationBarsPadding()`, five equal tabs (Home, Assigned, Scan, Records, Settings) in a `selectableGroup` with `Role.Tab`. Each tab centers a 56dp × 32dp pill indicator holding a 24dp Solar Icons Linear glyph (Home, ClipboardList, Scanner, DocumentText, Settings; null icon descriptions, label semantics carry the name), 4dp gap, then a `meta` label from `nav_home`/`nav_assigned`/`nav_scan`/`nav_records`/`nav_settings`. Active tab: water-14% pill, `waterInk` icon and SemiBold label; inactive: transparent pill, `inkMuted` icon and Normal label. |
| `FilterChip.kt` | `CanalGuardFilterChip(label, selected, onClick, modifier, enabled)` | §3 filter chip: 32dp visual pill inside 48dp target, 1dp line border, selected ink fill/surface label, unselected transparent/ink label, `meta` single-line label, `Role.Checkbox` selectable semantics. |
| `CameraControls.kt` | `CanalGuardShutter(onClick, modifier, enabled, contentDescription)`, `CanalGuardTorchToggle(torchOn, onToggle, modifier, contentDescription)`, `CanalGuardFramingHint(text, modifier)`, `CanalGuardCameraModeBanner(mode, modifier)` | §4.3 camera. Shutter: 72dp Canvas circle, 4dp ink ring (`line` when disabled), 56dp surface disc, default `shutter_description`. Torch: 48dp disc, filled ink when on, outline when off, 24dp Solar Icons flashlight/flashlight-on icon, default `torch_on`/`torch_off`. Framing hint: paper 90% pill, body 16, 16/8 padding. Mode banner: 40dp ink bar, uppercase surface `meta` 600 with 1sp tracking. |
| `Rows.kt` | `CanalGuardNoteRow(label, value, onClick, modifier)`, `CanalGuardRecordRow(canalName, timestamp, severity, severityLabel, onClick, modifier, syncText, syncState)` | §3 note row: 56dp, 12dp radius, surface + 1dp line, `meta` label, `body` value, 16dp Solar Icons chevron, merged semantics, button role. Record row: 88dp, 12dp radius, surface + 1dp line, 12dp vertical / 16dp horizontal padding; line 1 canal name + `CanalGuardSeverityChip`, line 2 timestamp + optional 6dp sync dot and sync text. |
| `Card.kt` | `CanalGuardCard(modifier, onClick, content)` | Surface card: 16dp radius (`CanalGuardRadii.sheet`), 1dp line border, 16dp inner padding, zero elevation; button role when `onClick` is non-null and content is `ColumnScope`. |
| `EmptyState.kt` | `CanalGuardEmptyState(icon, title, message, modifier, actionText, onAction)` | Centered empty-state block: 72dp water-12% circular badge with a decorative 32dp `waterInk` Solar icon, ink `title` (heading, centered, max 2 lines), `inkMuted` `body` message (centered, max 4 lines), and an optional 56dp secondary action capped at 240dp wide when both `actionText` and `onAction` are non-null. |
| `AlertDialog.kt` | `CanalGuardAlertDialog(title, message, onDismissRequest, modifier, confirmText)` | Modal alert for session and sync outcomes: Material 3 `AlertDialog` with 16dp sheet radius (`CanalGuardRadii.sheet`), surface container, ink `section` title and `body` text, zero tonal elevation, and an `OK` `CanalGuardTextButton` confirm action (label overridable via `confirmText`). |

## Feature components

Feature-level composables live in their feature packages and compose the shared primitives:

| File | Composables | Notes |
|---|---|---|
| `assignments/AssignmentCard.kt` | `AssignmentCard(assignment, onClick, modifier, actionLabel)` | Shared assignment card for the dashboard, Assigned work list, and Scan assignment picker. Uses `CanalGuardCard` (16dp radius) with a 40dp 12dp-radius water-12% `ClipboardList` badge, location name + private `PriorityTag` pill (urgent `severe`, high `moderate`, normal `waterInk`, low `minor`; 12% tint, 1dp 40%-alpha border), site type + humanized status meta, trailing decorative `AltArrowRight`, work summary (2 lines), `MapPoint` + directions (2 lines), and an optional inline `actionLabel` (SemiBold `waterInk`). Has a parameterless `Assignment card` preview. |
| `features/scan/CameraScreen.kt` | `CameraScreen(onCancel, onPhotoCaptured, modifier)`, internal `CameraPreviewContent` | §4.3 camera screen: CameraX 1.7 `PreviewView` preview + `ImageCapture` stills (CameraSelector back camera), CAMERA permission request on first open with full-screen denied explanation + "Open settings" and `ON_RESUME` recheck, camera loading and unavailable/retry states, torch toggle when flash is supported, Cancel via `CanalGuardBackButton` ("Cancel"), paper-90% scrims behind top controls, `CanalGuardCameraModeBanner`, `CanalGuardFramingHint`/inline hints, and `CanalGuardShutter`. Captures temporary JPEGs under `cacheDir` and reports success before continuing. Has parameterless `Camera` and `Camera – permission denied` previews. |
| `features/result/ResultScreen.kt` | `ResultScreen(assignment, photoPath, assessment, isAssessing, assessmentError, note, feedbackScore, feedbackComment, isSaving, onNoteChange, onFeedbackScoreChange, onFeedbackCommentChange, onSave, onRetake, modifier)` | §4.4 Result screen: 45% viewport photo area with downsampled `BitmapFactory` decode of `resolveLocalPhotoFile(photoPath)` (supports `file://` URIs from Room and raw paths) + `ContentScale.Crop` and neutral placeholders; loaded/no-assessment/assessing/error/no-target assessment states; verdict `title`, severity chip, category badges, Detections/Coverage metric tiles (8dp gap), Recommendation/Action, note row + "Worker note" dialog, optional 0–10 feedback card with comment, sticky Save (disabled while saving/assessing/errored). Parameterless previews cover populated, no-assessment, assessing, error, and no-target results. |
| `features/result/DetectionVisualEncoding.kt` | `DetectionCategoryBadge(category, modifier)` | §4.4 visual encoding for `DetectionCategory` (`Damage`, `Waste`, `Metal`): 32dp rounded-12dp tinted icon tile (Solar Icons Linear `DangerTriangle` severe / `TrashBinTrash` moderate / `Wrench` minor) + `meta` label; TalkBack `<label> category`; never colour alone. Parameterless badges preview shows all three. |
| `features/records/LocalScanRecord.kt` | `LocalScanRecordEntity`, `LocalScanRecordDao`, `CanalGuardDatabase`, `LocalRecordStore` | Room persistence (`canalguard.db` version 2, `scan_records` + `cached_assignments`): UUID primary key, assignment/location/canal snapshot, `photoPath` (local `file://` URI into app-private `filesDir/photos`), verdict/assessment fields, note, feedback score/comment, versions, timestamp, `syncState = "pending"`, `lastError`; DAO upsert/getAll/getById/updateSyncState/clearPhotoPath (`UPDATE scan_records SET photoPath = NULL WHERE id = :id`) plus pending queries; `LocalRecordStore` wrapper (`save`/`records`/`record`/`updateSyncState`/`clearPhotoPath`/pending/requestSync) used by `WorkerViewModel`. |
| `features/records/LocalPhotoStore.kt` | `LocalPhotoStorageException`, `LocalPhotoStore(context)` (`storeCapturedPhoto`, `deleteStoredPhoto`, `discardPendingCapture`), `resolveLocalPhotoFile(photoUriOrPath)` | Local-only photo storage: copies camera `cacheDir` JPEGs into app-private `filesDir/photos/<inspectionId>.jpg` using a temp file + atomic rename/replace and returns a `file://` URI; resolves both `file://` URIs and raw paths; deletes only files inside `filesDir/photos`; cleans only `cacheDir` pending captures; throws "Not enough storage — free some space, then save." on IO failure. Photos are never uploaded to Firestore (sync sends only `has_photo`). |
| `features/records/RecordDetailScreen.kt` | `RecordDetailScreen(record, onBack, modifier, onDeletePhoto, photoDeleted)` | §4.6 Record detail: local 4:3 photo area decoded via `resolveLocalPhotoFile`, placeholder priority `photoDeleted` / missing file → "Photo removed from this device." / "The scan record is still saved.", `hasPhoto` without path → "Photo is not available on this device." / "Photos stay on this phone.", else "No photo on this device." / "Photos stay on this phone."; severe "Delete photo from this device" action with a "Delete photo?" confirmation `AlertDialog` when a local photo URI exists and `!photoDeleted`; verdict, severity chip, metrics, recommendation, note card, sync pill, meta. Parameterless previews cover default, no-assessment, no-target, and local-photo-action states. |

## Default strings

Added to `app/src/main/res/values/strings.xml` (existing `app_name` kept):

| Key | Value |
|---|---|
| `mode_damage` | Damage |
| `mode_waste` | Waste |
| `password_show` | Show password |
| `password_hide` | Hide password |
| `shutter_description` | Take photo |
| `torch_on` | Torch on |
| `torch_off` | Torch off |
| `severity_semantics` | Severity, %1$s |
| `nav_home` | Home |
| `nav_assigned` | Assigned |
| `nav_scan` | Scan |
| `nav_records` | Records |
| `nav_settings` | Settings |
| `nav_back` | Back |
| `camera_cancel` | Cancel |
| `camera_framing_hint` | Fill the frame with the canal surface |
| `camera_capture_failed` | Capture failed — try again |
| `camera_photo_captured` | Photo captured |
| `camera_loading` | Starting camera… |
| `camera_unavailable_title` | Camera unavailable |
| `camera_unavailable_message` | Could not start the camera. Try again. |
| `camera_permission_title` | Camera access needed |
| `camera_permission_message` | CanalGuard needs the camera to scan. You can enable it in Settings. |
| `camera_open_settings` | Open settings |
| `camera_retry` | Try again |
| `camera_preview_description` | Camera preview |

## Previews

Preview support lives in `ui/previews/`:

- `PreviewSurface.kt` — `PreviewSurface(modifier, content)` wraps preview content in `CanalGuardTheme` on the `paper` surface.
- `PreviewFixtures.kt` — internal sample `Assignment`, `WorkerProfile`, and `ScanRecord` fixtures (`previewAssignment`, `previewAssignments`, `previewWorkerProfile`, `previewScanRecord`, `previewScanRecords`) for screen previews.
- `ComponentPreviews.kt` — parameterless `@Preview` wrappers covering every component in `ui/components/` and its meaningful variants (including `Empty state` for `CanalGuardEmptyState`, `Bottom navigation` with Home selected, and `Alert dialog` for `CanalGuardAlertDialog`), plus the `Typography` preview showing all eight text roles (`display`, `title`, `section`, `body`, `meta`, `caption`, `numericLarge`, `numericMeta`). Shared component previews belong here.

Screen previews are colocated with their screens (`SignInScreenPreview`, `WorkerDashboardScreenPreview`, `WorkerDashboardScreenOfflineEmptyPreview`, `AssignmentListScreenPreview`, `AssignmentDetailScreenPreview`, `ScanContextScreenPreview`, `ScanEntryScreenEmptyPreview`, `ScanEntryScreenPopulatedPreview`, `CameraScreenPreview`, `CameraPermissionPreview`, `RecordsScreenPreview`, `RecordsScreenPopulatedPreview`, `RecordsScreenLoadingPreview`, `RecordsScreenFilteredEmptyPreview`, `RecordsScreenErrorPreview`, `RecordDetailScreenPreview`, `RecordDetailScreenNoAssessmentPreview`, `RecordDetailScreenNoTargetPreview`, `RecordDetailScreenLocalPhotoActionPreview`, `SettingsScreenPreview`, `SettingsScreenLoadingPreview`, `SettingsScreenSigningOutPreview`, plus message/error variants); the feature component preview `AssignmentCardPreview` is colocated in `assignments/AssignmentCard.kt`. All `@Preview` wrappers must be parameterless and never annotate a screen composable that has required parameters directly; use `PreviewSurface`, `remember { mutableStateOf(...) }` for interactive controls, and realistic English fixture data.

## Iconography

UI icons come from Solar Icons via `solar-icons-compose` 2.0.0 (`solar-icons-linear`
and `solar-icons-bold` modules, version catalog alias `solarIcons`). The brand logo
mark in `Logo.kt` remains the resource-based launcher artwork. The shutter ring/disc
in `CameraControls.kt` is a custom control shape drawn with Canvas, not an icon.
Additional Solar Icons Linear glyphs used by modernized screens: `ClipboardList`,
`MapPoint`, `Route`, `Scanner`, `DocumentText`, `AltArrowRight`, plus `Camera` and
`InfoCircle` in `CameraScreen` permission/unavailable states.

Solar Icon Set by 480 Design, licensed under CC BY 4.0
(https://creativecommons.org/licenses/by/4.0/).

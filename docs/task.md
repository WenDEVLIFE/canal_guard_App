# CanalGuard App — Task Tracker

**Last Updated**: 2026-12-18  
**Status**: Implementation In Progress — theme (light/dark/system with persistence), component library, shared Firebase context, worker-only auth gate, ViewModel state management, worker dashboard Home tab, separate Assigned work tab, assignment list/detail/scan-context flows, the Home/Assigned/Scan/Records/Settings bottom navigation shell, modernized worker UI (12dp control / 16dp card-and-sheet radii, pill-indicator bottom navigation, shared `EmptyState`, shared `AssignmentCard`, polished sign-in card and empty states), the modern Settings menu (profile header card, icon menu rows for Profile, Change password, and About the app, Theme chips, severe Sign out row), the Camera preview & capture screen (CameraX 1.7 `CameraScreen` with CAMERA permission flow, torch toggle, framing overlay, and `ImageCapture` still capture wired to the Result screen), the Result & assessment display (`ResultScreen` verdict/severity/badges/metrics/recommendation/action, note dialog, NPS-style 0–10 feedback, sticky Save) with local Room persistence (`canalguard.db` / `scan_records`), the Records list/detail/filters with the offline pending indicator (Firestore-backed `RecordRepository`, day-grouped `RecordsScreen`, `RecordDetailScreen`), the Room active-assignment cache (`cached_assignments` keyed by worker UID), Firestore 403 token-refresh retry, and the WorkManager `RecordSyncWorker` batch queue with network-gated Firestore sync, local-only photo storage with a delete-photo-keep-record policy, and the AI model lifecycle state machine (`inference/ModelLifecycle.kt`), the real LiteRT loader/asset contract (`inference/ModelAssets.kt`, `inference/LiteRTModelLoader.kt` for the bundled damage/waste `.tflite` assets), the verified tensor contract, the image preprocessing/letterbox pipeline (`inference/ColorConverter.kt`, `inference/Letterbox.kt`, `inference/ImagePreprocessor.kt`, `inference/DetectorTensorContract.kt`), the detection inference layer (`inference/Detection.kt`, `inference/DetectionDecoder.kt`, `inference/Nms.kt`, `inference/DetectorInference.kt`, unit-tested), and the assessment rules port (`assessment/AssessmentModels.kt`, `assessment/ConditionAssessment.kt`, `assessment/SeverityClassifier.kt`, `assessment/CoverageCalculator.kt`, `assessment/DetectionAssessment.kt`, unit-tested) are implemented; wiring `DetectorInference` + `DetectionAssessment` into `ResultViewModel`/`ResultScreen` (live assessment + 2dp box overlays) and Room-to-Records merging remain.

## Overview

This task tracker organizes implementation work across three domains: **UI (Jetpack Compose)**, **Backend (Firebase/Room)**, and **AI Integration (TFLite inference)**. Each domain has independent progress tracking with shared dependencies.

**Current verification**: `.\gradlew.bat :app:assembleDebug --console=plain` passes with KSP 2.3.16 code generation for Room 2.8.5 (`LocalScanRecordDao_Impl` with `getPending`/`countPending` and `CachedAssignmentDao_Impl` for `canalguard.db` v2) and WorkManager 2.12.0 (`RecordSyncWorker`). On the emulator (Pixel Tablet, persisted offline worker session), `adb install -r` and a cold launch restored the cached worker profile on the Dashboard and triggered the restored-session sync enqueue: `RecordSyncWorker` ran under unique work `canalguard_record_sync` with the network constraint satisfied, found no pending rows, and finished `SUCCESS` with no `FATAL EXCEPTION` in logcat. The Dashboard also showed the offline cached-assignments message from the empty Room `cached_assignments` cache (existing emulator data had no `canalguard.db`, so the 1→2 migration path with pre-existing scan records was not exercised there; fresh DB opens at v2). The emulator currently has no cached assignments, so the Camera → Result → Save runtime path could not be reached without real credentials; `ResultScreen` states are covered by parameterless previews, and no raw `Text(` calls or hardcoded hex colours were added outside the shared wrappers/theme. Earlier session checks verified the modernized Home dashboard, Assigned work, Scan, Settings, Profile/Change password/About sub-screens, sign-in screen with cleared data, and Light/System/Dark persistence. Real worker sign-in/password change/sign-out and a populated assessment record still need verified credentials/data. See `docs/FIREBASE.md` for the shared Firebase contract. Latest model lifecycle/loader verification: `.\gradlew.bat :app:assembleDebug --console=plain` and `.\gradlew.bat :app:testDebugUnitTest --console=plain` both pass, with `ModelLifecycleTest` (9 tests) and `ModelAssetsTest` (5 tests) green. `ModelAssets` maps `InferenceModel.Damage`/`InferenceModel.Waste` at the default `ModelPrecision.DynamicInt8` to `app/src/main/assets/damage_dynamic_int8.tflite` / `waste_dynamic_int8.tflite` (float32 dev variants `damage_float32.tflite` / `waste_float32.tflite`); `LiteRTModelLoader` reads the asset on `Dispatchers.IO` into a direct native-order `ByteBuffer` and creates a single-threaded `org.tensorflow.lite.Interpreter` (`setNumThreads(1)`) wrapped in `LiteRTModelInterpreter`, with `ModelLifecycle` still owning the single-resident lifecycle. The four `.tflite` assets are packaged under `assets/` in `app/build/outputs/apk/debug/app-debug.apk`. Actual tensor shapes were verified from the four bundled assets: input `(1, 640, 640, 3)` float32 RGB normalized to `[0, 1]`; outputs `(1, 6, 8400)` float32 for Damage and `(1, 5, 8400)` float32 for Waste. Image preprocessing/letterbox is now implemented and unit-tested (`ColorConverterTest` 8, `DetectorTensorContractTest` 6, `LetterboxTest` 10, `ImagePreprocessorTest` 6 tests). Detection inference/NMS is now implemented and unit-tested (`DetectionDecoderTest` 8, `NmsTest` 9, `DetectorInferenceTest` 9 tests). The assessment rules port is now implemented and unit-tested (`ConditionAssessmentTest` 48, `SeverityClassifierTest` 16, `CoverageCalculatorTest` 15, `DetectionAssessmentTest` 10 tests; full `:app:testDebugUnitTest` suite 160 tests green and `:app:assembleDebug` passes); live Result wiring (`DetectorInference` + `DetectionAssessment` into `ResultViewModel`/`ResultScreen` with 2dp box overlays) remains pending. Latest testing verification (2026-12-18): `CameraPermissionState` extraction (`CameraPermissionStateTest` 9) and the pure-JVM capture→inference→assessment pipeline test (`CaptureToAssessmentIntegrationTest` 5) are green; `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain` passes with 174/174 JVM tests (0 failures/errors/skips). Remaining coverage: Room save/sync state, `RecordSyncWorker` batching, and `LocalPhotoStore` copy/resolve/delete safety. The `compileSdk 35` alignment remains blocked because current dependencies require `minCompileSdk` 36/37 (see Build Configuration & Testing).

**CameraScreen build verification**: `.\gradlew.bat :app:assembleDebug --console=plain` passes with CameraX 1.7.0 (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`). `CameraScreen` adds no raw `Text(` calls and no hardcoded hex colours; parameterless `Camera` and `Camera – permission denied` previews cover the camera chrome and permission-denied content. Real camera runtime verification (permission prompt, `PreviewView` preview, torch, still capture, and the unavailable fallback) is still pending because no emulator/device was attached and reaching the camera requires a signed-in worker session with a cached assignment.

**Local photo storage build verification**: `.\gradlew.bat :app:assembleDebug --console=plain` passes with `LocalPhotoStore` (`features/records/LocalPhotoStore.kt`), `LocalScanRecordDao.clearPhotoPath`, Room `canalguard.db` v2 unchanged (existing `photoPath` column stores a `file://` URI into app-private `filesDir/photos`), WorkerViewModel integration (`saveResult`, `retakeScan`, `openRecord`, `deleteRecordPhoto`), and the `RecordDetailScreen` delete-photo confirmation/preview; no raw `Text(` calls or hardcoded hex colours were added. Runtime verification of Camera → Result → Save and the Record detail delete action still needs a signed-in worker with a cached assignment and a populated local photo; the emulator has no cached assignments or captured records.

---

## 📱 UI — Jetpack Compose Implementation

### 1. Core Theme & Typography
- [x] Implement `Material3` theme tokens in `Theme.kt`
- [x] Define color scheme: danger (damage), warning (waste), neutral (metal/other)
- [x] Set typography scale with proper weight hierarchy
- [x] Add spacing, radius, and shape tokens in `ui/theme/Tokens.kt` and wire shapes into the theme
- [x] Document the type scale and Material 3 mapping in `docs/TYPOGRAHY.MD`
- [x] Add light/dark brand palettes and Material 3 schemes (`Color.kt`, `Theme.kt`), `CanalGuardThemeMode` (`Light`/`System`/`Dark`), and `ThemePreferences` persistence (`canalguard_preferences` / `theme_mode`) with `CanalGuardTheme(themeMode)` resolution

**Dependencies**: None  
**Blocked By**: None  

---

### 2. UI Component Library
- [x] Build reusable components in `ui/components/`: logo, text fields, buttons, top app bar, bottom navigation (`CanalGuardBottomNav` with five tabs: Home, Assigned, Scan, Records, Settings; labels `nav_home`/`nav_assigned`/`nav_scan`/`nav_records`/`nav_settings`; Solar Linear Home, ClipboardList, Scanner, DocumentText, Settings glyphs; centered 56dp × 32dp active pill indicator in water-14% behind 24dp icons with SemiBold waterInk labels), severity chip, metric tile, coverage bar, mode segmented control, sync pill, filter chip, camera controls, note/record rows, card, and `CanalGuardEmptyState` (72dp water-12% badge, 32dp Solar icon, centered title/message, optional 240dp-capped secondary action)
- [x] Modernize shape tokens — `CanalGuardRadii.control` 12dp (buttons, fields, segmented control, rows, icon tiles), `CanalGuardRadii.sheet` 16dp (cards, metric tiles, hero cards, dialogs/sheets), pill 999dp; `CanalGuardCard` and `CanalGuardMetricTile` use the 16dp sheet radius with 1dp line borders and zero elevation
- [x] Document the component catalog in `docs/COMPONENTS.md`
- [x] Add top-level placeholder tab screens and parameterless previews: `ScanEntryScreen` (empty and assignment-picker states), `RecordsScreen` (empty, populated, loading, filtered-empty, and error states), and `SettingsScreen` (modern profile header card + grouped icon menu rows for Profile, Change password, About the app + Theme chips + severe Sign out row; default, loading-profile, and signing-out states), alongside the component previews including bottom navigation selected on Home
- [x] Add Settings sub-screens with parameterless previews: `AboutScreen` (logo, description, safety note, version/sync info rows), `ProfileScreen` (hero card + details in loaded/loading/error states), and `ChangePasswordScreen` (default/loading/error), plus shared `SettingsValueRow`, icon-based `SettingsMenuRow`, `SettingsProfileHeader`, and `SettingsDivider` in `features/settings/SettingsComponents.kt`

**Dependencies**: Core Theme & Typography  
**Blocked By**: None  

---

### 3. Camera Preview & Capture Screen
- [x] Implement `CameraScreen` with ImageCapture stills
- [x] Permission dialog for CAMERA permission request
- [x] Framing overlay (optional, for worker guidance)
- [x] Photo capture button with success state feedback

*Note: `features/scan/CameraScreen.kt` implements CameraX 1.7 preview (`PreviewView` `FILL_CENTER` + `ImageCapture` with `CAPTURE_MODE_MINIMIZE_LATENCY`) and reuses the `CanalGuardCameraModeBanner`, `CanalGuardBackButton`, `CanalGuardTorchToggle`, `CanalGuardFramingHint`, and `CanalGuardShutter` components. `WorkerViewModel.startScan` opens `WorkerScreen.Camera`; capture saves a temporary JPEG under `cacheDir` and `completeCapture` stores `lastCapturedPhotoPath` and navigates to `WorkerScreen.Result(assignment, inspectionId, photoPath)` (`ResultScreen`), with non-error feedback handled there. On Save, `LocalPhotoStore` copies the temporary capture into app-private `filesDir/photos/<inspectionId>.jpg` and Room stores its `file://` URI; retake cleans the temporary cache capture. First camera entry requests CAMERA; denial shows a full-screen explanation with "Open settings" and an `ON_RESUME` recheck; binding failures show a "Camera unavailable" fallback with "Try again"; framing hints/inline hints replace the pill text for 2 s without toast. `WorkerScreen.Scan` (`ScanContextScreen`) and the `saveInvestigation` flow remain for compatibility. Real on-device camera verification depends on an assignment/session, and the model pipeline remains pending.*

**Dependencies**: docs/PROJECT.MD §8 Model lifecycle  
**Blocked By**: None  

---

### 4. Assignment & Records List Screens
- [x] Worker dashboard (`WorkerDashboardScreen`, `features/dashboard/DashboardScreen.kt`) — Home tab (`WorkerScreen.Dashboard`): waterInk profile hero (avatar initials/spinner/User glyph, name, email), offline cached pill + Refresh + status message, Assigned work / In progress metric tiles, "Scan canal" primary action, and Assigned work preview (up to two cards opening detail or empty card) with "View all" opening the Assigned tab; loaded and offline-empty previews
- [x] `AssignmentListScreen` — Assigned work tab (`WorkerScreen.Assignments`, second bottom-nav tab): top row with "N active assignments" meta + Offline · cached pill + Refresh text button, message line, centered `CanalGuardEmptyState` when empty, and a `LazyColumn` of shared `AssignmentCard` rows; Sign out lives in Settings
- [x] `AssignmentDetailScreen` — modernized scrollable body of 16dp-radius cards: Overview (40dp `MapPoint` badge, site type, human status/priority, canal name, coordinates), Directions (32dp `Route` badge + heading), Requested work (32dp `ClipboardList` badge + heading, work, instructions), plus sticky Start scan action
- [x] Shared `AssignmentCard` (`assignments/AssignmentCard.kt`) — 16dp `CanalGuardCard` with 40dp water-12% `ClipboardList` badge, location name + private `PriorityTag` pill (urgent severe / high moderate / normal waterInk / low minor), site type + humanized status meta, trailing `AltArrowRight`, work summary, `MapPoint` directions, optional inline action label ("Start scan" in Scan picker), and parameterless preview; reused by Dashboard, Assigned work, and Scan entry
- [x] Modernize Dashboard, Scan entry, Records, and Sign in — dashboard uses shared `AssignmentCard` and centered EmptyState with Refresh and tracked SemiBold hero label; Scan entry uses centered EmptyState ("No scan in progress" / "Go to assignments") and assignment picker cards with "Start scan"; Records accepts optional `onScan` (wired to `WorkerViewModel.openScanTab`) and shows centered EmptyState ("No scans yet" / "Scan canal"); Sign in uses a centered full-screen paper Box with 420dp-max scrollable column, logo, and 16dp-radius surface card (title, supervisor guidance, fields, error, primary button) with clean imports and preserved logic/previews
- [x] Bottom navigation shell — Home, Assigned, Scan, Records, Settings tabs wired through `WorkerViewModel`: `openHome()` opens Dashboard and loads the profile if needed, `openAssignments()` opens Assigned work, scan-tab "Go to assignments" opens Assigned work, restore/sign-in land on Dashboard and load cached profile/assignments, `refreshAssignments()` preserves the originating Dashboard/Assigned tab, and saving an investigation returns to Dashboard with its success message; Scan tab opens an assignment picker that reuses the existing scan-context flow, Records loads the worker's saved inspections with search/date filters, pending indicator, and detail view, and Settings owns a modern menu with a profile header card, icon menu rows for Profile, Change password, and About the app, Theme selection, and a severe Sign out row (sub-screens hide bottom navigation)
- [x] Settings menu selections — modern profile header card (avatar initials, name, email, loading/fallback states) and grouped icon menu rows (Profile, Change password, About the app); `WorkerViewModel.openSettings` loads the profile for the header, Profile loads the worker profile (`users/{uid}` with `Source.DEFAULT` then `Source.CACHE` fallback) and shows a hero card plus detail rows, Change password validates locally then re-authenticates and updates the password with mapped Firebase errors, About the app shows logo/description/safety note and app/model/schema/language/pending sync rows
- [x] Theme modes — Light/System/Dark chips in Settings update `WorkerUiState.themeMode`, persist via `ThemePreferences`, and are applied at the root `CanalGuardTheme`; previews stay deterministic light via `PreviewSurface`
- [x] Icon back navigation — `CanalGuardTopAppBar(onBack = ...)` renders `CanalGuardBackButton` (48dp circular target, 24dp Solar Icons Linear `AltArrowLeft` in `ink`, TalkBack `nav_back` "Back") on Assignment detail, Scan context, Profile, Change password, and About; text "Back" buttons removed
- [x] `RecordDetailScreen` — Photo + assessment view
- [x] Search/filter UI (canal ID, date range)
- [x] Offline indicator ("N pending records")

*Note: `features/records/RecordRepository.kt` loads the signed-in worker's own Firestore inspections (`worker_id == uid`) with `Source.DEFAULT` then `Source.CACHE` fallback, tolerantly maps optional nested/top-level assessment fields (severity, status, mode, detections/class_counts, coverage, recommendation, versions, last_error, sync_state), and sorts newest first. `RecordsScreen` groups rows by day, filters by case-insensitive canal ID/name/location/record ID search and inclusive native `DatePickerDialog` From/To date range, and renders distinct loading, empty, filtered-empty, cached/pending ("Offline · N pending" / "N pending"), and error states. `RecordDetailScreen` shows the 4:3 local photo area (decodes through `resolveLocalPhotoFile` from `photoPath`/`file://` URI; `WorkerViewModel.openRecord` overlays the local Room `photoPath` on synced Firestore-only records; placeholders for no photo / removed / unavailable-on-device, plus a severe "Delete photo from this device" confirmation action that removes only the private file and clears Room `photoPath` while keeping the record), verdict, severity chip, detections/coverage metric tiles, recommendation, note card with immutability copy, sync pill row, and caption meta block. `AssignmentRepository.saveInvestigation` now also writes optional `canal_id`, `canal_name`, and `location_name` on new inspections.*

**Dependencies**: docs/PROJECT.MD §6 Auth model  
**Blocked By**: None  

---

### 5. Result & Assessment Display
- [x] `ResultScreen` — Show severity, recommendation, action
- [x] Visual encoding (icons for damage/waste/metal)
- [x] NPS-style feedback collection form
- [x] Save to local Room database

*Note: `features/result/ResultScreen.kt` (with `ResultModels.kt` and `DetectionVisualEncoding.kt`) covers loaded, no-assessment ("Assessment unavailable"), `isAssessing` ("Assessing…" card), `assessmentError` ("Scan did not complete — retake" + "Retake photo", Save disabled), and `NO_*` no-target states. A "Result" top app bar returns to the camera for retake; the photo area is 45% of the available viewport height with a downsampled `BitmapFactory` decode of `resolveLocalPhotoFile(photoPath)` (supporting both `file://` URIs and raw paths), `ContentScale.Crop`, and neutral placeholders when no photo or decode fails. Loaded results show the verdict in `title`, the `CanalGuardSeverityChip` (hidden for `NO_*` statuses), `DetectionCategoryBadge` badges (Damage `DangerTriangle`, Waste `TrashBinTrash`, Metal `Wrench`; 32dp rounded-12dp tinted icon tile + label, never colour alone), Detections/Coverage `CanalGuardMetricTile`s, Recommendation and Action sections, a 56dp note row opening a "Worker note" `AlertDialog`, and an optional NPS-style feedback card (11 `CanalGuardFilterChip` scores 0–10 plus optional comment). The sticky 16dp-padded Save button is disabled while saving/assessing/errored. Camera capture (`WorkerViewModel.completeCapture`) now routes to `WorkerScreen.Result` (bottom nav hidden); `WorkerScreen.Scan`/`ScanContextScreen` remain for compatibility. Save first copies any captured JPEG from `cacheDir` into app-private `filesDir/photos` via `LocalPhotoStore.storeCapturedPhoto` (returning a `file://` URI stored in `photoPath`; storage failure shows "Not enough storage — free some space, then save." and stays on Result) and upserts a `LocalScanRecordEntity` (id = generated inspection UUID) into Room `canalguard.db` (`scan_records`, `syncState = "pending"`) via `LocalRecordStore`, then calls the existing `AssignmentRepository.saveInvestigation` best-effort (a Room insert failure also deletes the newly stored photo); a local insert failure stays on Result with a "Could not save result" alert, a remote failure records `lastError` on the pending local record and returns to Home with "Result saved on this device. Sync pending." (otherwise "Result saved."). Live `assessment` is null until `DetectorInference` + `DetectionAssessment` are wired into `ResultViewModel`/`ResultScreen` (the assessment engine port is done), so live captures show the honest "Assessment unavailable" card while previews cover populated/no-assessment/assessing/error/no-target results. On remote success the local Room row is marked `synced`; on remote failure it stays `pending` with `lastError` and `LocalRecordStore.requestSync()` enqueues `RecordSyncWorker` so WorkManager drains it when network is available; merging Room records into the Records read path remains pending.*

**Dependencies**: docs/PROJECT.MD §5 Data flow  
**Blocked By**: None  

---

## 🔧 Backend — Firebase + Room Implementation

### 0. Shared Firebase Context & State Management
- [x] Shared hosted test Firebase context documented (`canalguard-83330`, package `com.wendev.canalguard`) in `docs/FIREBASE.md` — same project as the web admin dashboard
- [x] Worker-only profile/claim/`enabled` gate aligned with the web admin provisioning contract (`AssignmentRepository.ensureWorkerAccess`; admins, missing profiles, and disabled workers rejected; sign-in signs out on failure)
- [x] `WorkerViewModel` StateFlow state management (`WorkerUiState`, `WorkerScreen`, `WorkerAlert`, `collectAsStateWithLifecycle`)
- [x] Sign-in loading state (`isSigningIn`) and disabled form/button handling
- [x] Sign-out loading state (`isSigningOut`) with disabled controls
- [x] Success/failure alerts after login and logout rendered through `CanalGuardAlertDialog`
- [x] Settings/theme state — `themeMode` persisted via `ThemePreferences`, `profile`/`isLoadingProfile`/`profileError` for Profile, `isChangingPassword`/`changePasswordError` for Change password, and `About`/`Profile`/`ChangePassword` screens; sign-out clears profile and errors but keeps the persisted theme

**Dependencies**: docs/PROJECT.MD §6 Auth model, docs/FIREBASE.md  
**Blocked By**: None

---

### 1. Auth & Role Gate
- [x] Firebase Auth integration (email/password) — `AssignmentRepository.signIn`, `FirebaseConfig`, and `SignInScreen`
- [x] Custom role claim validation on sign-in — force-refreshes `getIdToken(true)`, reads `users/{uid}` via `Source.DEFAULT`, and enforces the worker-only gate in `ensureWorkerAccess` (profile must exist, `enabled != false`, role `worker` via claim or profile; admin rejected) with `WrongRoleException` / `WorkerDisabledException`; any post-sign-in failure signs out
- [x] `RoleGate`/session restore gate intercepts all navigation before the app shell — `WorkerViewModel.restoreSession` + `AssignmentRepository.restoreSession` validate the persisted Firebase session with the same worker-only profile/claim/enabled gate before showing assignments; offline with no profile keeps the session only when the cached token role is absent or `worker`; failures sign out and return to Sign in
- [x] Sign-out in `AssignmentRepository.signOut`/`WorkerViewModel.signOut` — bounded network round-trip (5 s token refresh), then unconditional local `auth.signOut()` and best-effort Firestore `clearPersistence()`, with success/offline-revocation alerts reporting whether the server was reached (WorkManager retry remains an optional future extension)

**Dependencies**: docs/PROJECT.MD §6 Auth model  
**Blocked By**: None  

---

### 2. Assignment Repository (Firestore)
- [x] Query active investigations for the signed-in worker (`assignee_uid`, status `open` / `in_progress`)
- [x] Load assigned location snapshots with assignments
- [x] Cache assignments offline in Room — `cached_assignments` keyed by worker UID (`CachedAssignmentEntity`/`CachedAssignmentDao`/`AssignmentCacheStore`); migration 1→2 preserves `scan_records`. Remote load writes the cache best-effort; an offline/failed load maps and sorts the Room cache like the remote query (`fromCache = true`); legacy Firestore `Source.CACHE` fallback is kept only when no cache store is supplied
- [x] Handle expired tokens gracefully — `retryOnFirestorePermissionDenied` force-refreshes `getIdToken(true)` and retries once on `FirebaseFirestoreException.Code.PERMISSION_DENIED` for active assignments, `loadProfile`, `saveInvestigation`, and `RecordRepository.loadRecords`; an offline refresh failure rethrows so the Room assignment cache (reads) or local pending save path (writes) handles it

**Dependencies**: docs/PROJECT.MD §5 Data flow  
**Blocked By**: None  

---

### 3. Record Storage (Room + Firebase Sync)
- [x] `Records` DAO with UUID primary key — `LocalScanRecordDao` (`features/records/LocalScanRecord.kt`) over `scan_records` uses the generated inspection UUID as `@PrimaryKey` and provides upsert, newest-first list, by-id lookup, and sync-state update queries
- [x] Insert assessment into Room immediately (offline-first) — `WorkerViewModel.saveResult` upserts `LocalScanRecordEntity` (assessment fields when present, `syncState = "pending"`) before the best-effort Firestore `saveInvestigation`; remote failures are recorded in `lastError`
- [x] `SyncWorker` drains queue of up to 10 records per batch — `features/sync/RecordSyncWorker.kt` `CoroutineWorker` under unique work `canalguard_record_sync`, batches of 10 pending rows via `LocalScanRecordDao.getPending`; marks each success `synced`, marks permanent failures `failed` with `lastError` and continues the queue, and returns `Result.retry()` on transient failures
- [x] Firestore sync on network availability — WorkManager `NetworkType.CONNECTED` constraint with exponential backoff starting at 30 s, enqueued through `LocalRecordStore.requestSync()` after a failed direct save and on sign-in/session restore; `AssignmentRepository.syncLocalRecord` idempotently returns when the inspection already exists, transitions the task `open` → `in_progress` → `submitted` in a matching batch, writes assessment/feedback/meta fields, and never uploads photo bytes/paths; direct `saveInvestigation` remains the fast path and its success marks the Room row `synced`
- [x] Duplicate inspection ids do not overwrite the existing Firestore inspection (`saveInvestigation` checks existence by inspection id)
- [x] Worker profile read (`AssignmentRepository.loadProfile` → `WorkerProfile`) with `Source.DEFAULT` and `Source.CACHE` fallback for the Profile screen
- [x] Worker password change (`AssignmentRepository.changePassword`: `reauthenticate` with `EmailAuthProvider` then `updatePassword`; 12-character minimum enforced client-side and weak/incorrect-credential errors mapped in `WorkerViewModel`)

*Note: `LocalRecordStore` wraps `CanalGuardDatabase` (`canalguard.db`, version 2, Room 2.8.5 via KSP 2.3.16) with `save`/`records`/`record`/`updateSyncState`/`clearPhotoPath` (`LocalScanRecordDao.clearPhotoPath` sets only `photoPath = NULL`), plus `pendingRecords(limit)`/`pendingCount()` over `LocalScanRecordDao.getPending`/`countPending` and `requestSync()` which enqueues `RecordSyncWorker`. `LocalPhotoStore` copies captured JPEGs into app-private `filesDir/photos/<inspectionId>.jpg` (atomic temp-file replace, `file://` URI in `scan_records.photoPath`), resolves URIs/paths via `resolveLocalPhotoFile`, deletes only inside the private photo dir, and discards only cache-dir pending captures. `features/sync/RecordSyncWorker.kt` is a `CoroutineWorker` registered as unique work `canalguard_record_sync` (`ExistingWorkPolicy.APPEND_OR_REPLACE`) with a `NetworkType.CONNECTED` constraint and exponential backoff starting at 30 s; it drains `syncState = 'pending'` rows in batches of 10, marks each success `synced`, marks `RecordSyncPermanentException` rows `failed` with `lastError` while continuing the queue, and returns `Result.retry()` (keeping the row `pending` with `lastError`) for transient failures. `AssignmentRepository.syncLocalRecord` runs inside `retryOnFirestorePermissionDenied`, returns without overwriting when the inspection already exists (idempotent), rejects missing/reassigned/non-active/location-mismatched tasks as permanent, transitions `open` → `in_progress` when needed, and in one batch writes the inspection (`sync_state = "synced"`, assessment/feedback/meta fields, `has_photo`, never photo bytes/path) and moves the task to `submitted`. `WorkerViewModel.saveResult` first stores the captured photo in app-private `filesDir/photos` via `LocalPhotoStore` (setting `photoPath` to its `file://` URI; storage errors abort the save with "Not enough storage — free some space, then save."), inserts the local record, then calls `saveInvestigation` for the direct Firestore write and task-status update; on remote success the Room row becomes `synced` ("Result saved."), on failure it stays `pending` with `lastError`, `requestSync()` is called, and the Home message says "Result saved on this device. Sync pending." The same sync request is enqueued after session restore and successful sign-in. `RecordRepository`/`RecordsScreen` still read Firestore inspections only — merging `scan_records` into that read path remains pending.*

**Dependencies**: docs/PROJECT.MD §7 Offline behaviour  
**Blocked By**: None  

---

### 4. Local Photo Storage
- [x] Save captured JPEGs to app's private files dir — `features/records/LocalPhotoStore.kt` copies the camera `cacheDir` JPEG into app-private `filesDir/photos/<inspectionId>.jpg` (sanitized id, temp file + atomic rename/replace) before the Room insert in `WorkerViewModel.saveResult`; storage failures abort the save with "Not enough storage — free some space, then save." and stay on Result; `retakeScan` cleans the pending cache capture via `discardPendingCapture` after leaving Result
- [x] URI paths stored in Room records table — `LocalScanRecordEntity.photoPath` now stores the `file://` URI returned by `LocalPhotoStore.storeCapturedPhoto` (no schema bump; existing `scan_records.photoPath` column); `resolveLocalPhotoFile` accepts both `file://` URIs and raw paths, and `ResultScreen`, `RecordDetailScreen`, `LocalPhotoStore` decode/resolve through it; `WorkerViewModel.openRecord` looks up the local Room row so synced Firestore-only records display the private local photo
- [x] Photos never leave device (privacy policy) — `RecordSyncWorker`/`AssignmentRepository.syncLocalRecord` only uploads metadata/assessment/feedback and the `has_photo` boolean; the photo URI, path, and bytes are never sent to Firestore (direct `saveInvestigation` sends no photo fields either); files stay in app-private storage only
- [x] Delete photos locally but keep record intact — `RecordDetailScreen` shows a severe "Delete photo from this device" action with a "Delete photo?" confirmation when a local photo URI is present; `WorkerViewModel.deleteRecordPhoto` deletes only files resolving inside `filesDir/photos` and clears `scan_records.photoPath` via `LocalScanRecordDao.clearPhotoPath` (`UPDATE ... SET photoPath = NULL WHERE id = :id`) while keeping the Room row, sync state, feedback, assessment, note, and remote Firestore record untouched; the screen then shows "Photo removed from this device." / "The scan record is still saved." via `RecordDetail.photoDeleted`

**Dependencies**: docs/PROJECT.MD §6 Auth model  
**Blocked By**: None  

---

## 🤖 AI Integration — TFLite Inference Pipeline

### 1. Model Lifecycle State Machine
- [x] Define states: `idle → loading → ready → scanning → stopping` — `inference/ModelLifecycle.kt` defines `ModelLifecycleState { Idle, Loading, Ready, Scanning, Stopping, Error }`, `InferenceModel { Damage, Waste }`, and `ModelLifecycle` exposing `state`, `activeModel`, and `lastError` `StateFlow`s
- [x] Single interpreter resident at any time — a `Mutex` serializes transitions/scans/loads/releases; `load`/`close` run on `withContext(ioDispatcher)`; scans reuse the resident interpreter while `Ready`, and switching waits for an in-flight scan before close-before-load
- [x] Stop/reload cleanly before switching Damage↔Waste detector — `selectModel` reuses the same model while `Ready`, otherwise passes `Stopping` → close old interpreter (best-effort) → `Idle` → `Loading` → `Ready`; `stop()` releases the interpreter and returns to `Idle` (no-op when already `Idle`)
- [x] Error handling from `loading` and `scanning` — load failure clears the resident, sets `lastError` (fallback `"Model failed to load."`), enters `Error`, and returns `Result.failure(ModelLifecycleException)`; scan failure closes the interpreter, sets `lastError` (fallback `"Scan failed."`), enters `Error`, and rethrows; `selectModel` retries from `Error`, `scan` outside `Ready` throws, and cancellation keeps state sane. Unit tests in `app/src/test/java/com/wendev/canalguard/inference/ModelLifecycleTest.kt` cover transitions, single-resident switch order, in-flight scan wait, failures/retry, stop/no-op, interpreter reuse, and cancellation (9 tests passing)

**Dependencies**: docs/PROJECT.MD §8 Model lifecycle  
**Blocked By**: None

*Note: LiteRT 2.3.0 (`com.google.ai.edge.litert:litert`) is added to `gradle/libs.versions.toml` and `app/build.gradle.kts`. `ModelLifecycle` has no Android/`Context` dependencies and uses an abstract `ModelInterpreterLoader`/`ModelInterpreter`. The real LiteRT loader/asset contract now exists: `inference/ModelAssets.kt` maps `InferenceModel.Damage`/`InferenceModel.Waste` with default `ModelPrecision.DynamicInt8` to `app/src/main/assets/damage_dynamic_int8.tflite` / `waste_dynamic_int8.tflite` (Float32 dev variants `damage_float32.tflite` / `waste_float32.tflite`; never `full_integer_quant`), and `inference/LiteRTModelLoader.kt` reads the asset on `Dispatchers.IO` into a direct native-order `ByteBuffer`, creates `org.tensorflow.lite.Interpreter` with `Interpreter.Options().setNumThreads(1)` wrapped in `LiteRTModelInterpreter`, closes partially created interpreters on error, throws `ModelLifecycleException` with the model/asset context, and keeps no cache so `ModelLifecycle` still owns the single resident interpreter. `ModelAssetsTest` (5 tests) covers the filename mapping. The four `.tflite` files are currently present under `app/src/main/assets/`; their actual tensor shapes still need verification because the old shapes in `docs/MODEL.md` may not match.*  

---

### 2. Image Preprocessing & Letterbox
- [x] BGR → RGB conversion (`ColorConverter`) — `inference/ColorConverter.kt` swaps tightly packed RGB/BGR byte triples (`require(size % 3 == 0)`) and ARGB_8888 int red/blue channels preserving alpha; returns new arrays and leaves input untouched; covered by `ColorConverterTest` (8 tests)
- [x] Normalize /255 for float range [0, 1] — `inference/ImagePreprocessor.kt` emits row-major NHWC RGB floats (`RGB channel / 255f`) via `normalizeToRgbFloat` and `preprocess` (pure `ArgbImage` overload plus `Bitmap.getPixels` adapter with no bitmap scaling), carrying `scale`/`padX`/`padY`/source metadata on `PreprocessedImage`; covered by `ImagePreprocessorTest` (6 tests)
- [x] Letterbox to exactly 640×640 with grey padding (bg = 114) — `inference/Letterbox.kt` (`ArgbImage`, `LetterboxResult`, `Letterbox`) computes aspect-preserving `scale`, centers content with `padX`/`padY`, fills opaque grey `0xFF727272` (bg 114), and resizes with deterministic center-aligned bilinear interpolation; covered by `LetterboxTest` (10 tests) for landscape/portrait/square/non-multiple/odd-padding/custom-padding/invalid inputs
- [x] One model per detector contract — `inference/DetectorTensorContract.kt` declares input `(1, 640, 640, 3)` float32 (1,228,800 elements) for all models and output `(1, 6, 8400)` for `InferenceModel.Damage` / `(1, 5, 8400)` for `InferenceModel.Waste` (8,400 anchors), verified from the four bundled assets; covered by `DetectorTensorContractTest` (5 tests)

**Dependencies**: docs/MODEL.md §3 Input Normalization  
**Blocked By**: None

*Note: Core transforms are pure Kotlin for JVM testing; the only Android dependency is the `Bitmap` convenience adapter in `inference/ImagePreprocessor.kt`. Detection decoding, NMS (IoU 0.7), and single-run inference are implemented in section 3; assessment rules are implemented in section 4.*  

---

### 3. Detection Inference & NMS
- [x] Single-threaded LiteRT inference call per photo — `LiteRTModelLoader` creates `Interpreter.Options().setNumThreads(1)`; `DetectorInference.detect` runs exactly one `DetectorModelInterpreter.runInference` per photo inside `ModelLifecycle.scan`, reuses the resident interpreter, and switches Damage↔Waste close-before-load through the lifecycle; `LiteRTModelInterpreter` reuses direct native-order input/output buffers
- [x] Decode boxes (cx, cy, w, h) in photo space — `DetectionDecoder` reads channel-major `(cx, cy, w, h)` from the `(1, C, 8400)` output in letterboxed 640×640 pixel space, selects the highest class score, maps with `(coord - pad) / scale`, clamps edges to source photo bounds, and drops outside/collapsed/non-finite boxes as `Detection`
- [x] Apply NMS with IoU threshold = 0.7 — `Nms` performs greedy per-class suppression with `DEFAULT_IOU_THRESHOLD = 0.7f`, suppressing only when `iou > 0.7` (strict) and ordering by confidence descending with a deterministic class-ID tie-break
- [x] Return boxes only when confidence exceeds model threshold — strict `confidence > threshold` filter in `DetectionDecoder` with default `0.25f`, configurable through `DetectionDecoder.decode` and `DetectorInference`

*Note: `DetectionDecoderTest` (8), `NmsTest` (9), `DetectorInferenceTest` (9), and `DetectorTensorContractTest` (6) cover decoding, strict thresholds, clamping, per-class NMS, single-run inference, interpreter reuse/switching, and load failures. The pipeline is not yet wired into `ResultViewModel`/`ResultScreen` (box overlays are out of scope); the assessment rules port is implemented in section 4.*

**Dependencies**: docs/PROJECT.MD §5 Data flow  
**Blocked By**: None  

---

### 4. Assessment Rules (Kotlin Port)
- [x] Port Python `condition_assessment.py` to Kotlin — `assessment/ConditionAssessment.kt` ports label normalization/maps, inclusive `>= threshold` filtering (default `0.25`), confidence statistics, status/message/recommendation/action strings, `assessEmpty`/`assessVisibility`, and `combineAssessments` (unverified damage stays `DAMAGE_TYPE_UNVERIFIED` and counts as detected)
- [x] Match severity text verbatim with Python engine — `assessment/SeverityClassifier.kt` ports `severity.py` (`minor` < 0.15, `moderate` <= 0.40, `severe` above, 0.07 margin, `inconclusive` on boundary straddle, `null`/`no_coverage` on zero, 1.0+1e-9 tolerance, invalid ratios rejected); `assess` attaches severity only when `totalDetections > 0` and ignores malformed coverage
- [x] Generate recommendation based on detection count and type — exact Python wording for crack/spalling/unclassified damage, garbage/floating_debris/vegetation, unrecognized classes, insufficient visibility, and combined pending modes; `inspectionRecommended`/`cleaningAssessmentRecommended` flags match
- [x] Output: status, severity, action strings — `assessment/AssessmentModels.kt` defines `AssessmentStatus`, `MaintenanceAction`, `AssessmentMode`, `ConditionAssessmentResult`, `CombinedAssessmentResult`, `SeverityDetail`, confidence statistics, and coverage models; `assessment/CoverageCalculator.kt` ports `coverage.py` pixel-accurate rasterization (ascending class_id, higher ID wins) and `assessment/DetectionAssessment.kt` maps Damage classId 0/1 → `damage_0`/`damage_1` → crack/spalling and Waste classId 0 → `floater` → `floating_debris`

*Note: `ConditionAssessmentTest` (48), `SeverityClassifierTest` (16), `CoverageCalculatorTest` (15), and `DetectionAssessmentTest` (10) cover the Python `test_assessment_labels.py`/`test_severity.py`/`test_coverage.py` behaviors and `TestConditionAssessment` cases (89 new tests, 160/160 JVM tests passing). Live `ResultViewModel`/`ResultScreen` wiring of `DetectorInference` + `DetectionAssessment` (assessment display and 2dp box overlays) is still pending; no device test yet.*

**Dependencies**: docs/PROJECT.MD §4 Module map  
**Blocked By**: None  

---

## 🔗 Shared Cross-Module Tasks

### 1. Manifest & Permissions
- [x] Declare CAMERA permission in `AndroidManifest.xml` (CAMERA + INTERNET, with `android.hardware.camera.any` declared non-required)
- [x] Request permission on first camera access (no launch-time permission requests; asked when `CameraScreen` first opens)
- [x] Handle grant/deny states gracefully (full-screen "Camera access needed" explanation + "Open settings", with `ON_RESUME` permission recheck)
- [ ] Exclude TFLite files from Git (`.gitignore` currently has no TFLite/model asset rule; the four model files are currently present under `app/src/main/assets/`)

**Dependencies**: All UI and AI tasks  
**Blocked By**: None  

---

### 2. Error Recovery & Offline Handling
- [x] Catch Firebase auth exceptions at sign-in — `WorkerViewModel` handles `WorkerAccessException` (wrong role, missing profile, disabled worker) and generic sign-in failures with user-facing messages
- [x] Show "Connect once to sign in" on offline launch — `NetworkStatusRepository`/`AndroidNetworkStatusRepository` checks `ConnectivityManager` `NET_CAPABILITY_INTERNET` (with `ACCESS_NETWORK_STATE` in `AndroidManifest.xml`); `SignInViewModel.showOfflineBanner` is evaluated on init and re-checked on sign-in (offline blocks the Firebase attempt instead of showing generic failure copy), and `SignInScreen` renders the moderate-tint banner above the card with an offline preview
- [x] Handle token expiry gracefully (scans still save, sync defers) — offline session restore exists, Result saves locally to Room before a best-effort remote sync, Firestore 403 reads/writes force-refresh and retry once, and pending rows are drained by `RecordSyncWorker` with a network constraint and exponential backoff (30 s initial); offline/failed writes stay `pending` for retry
- [x] Surface direct investigation-save failures with a retry message and preserve the generated inspection ID (`WorkerViewModel.saveInvestigation`)
- [x] Report background sync failures without blocking app — WorkManager retries transient failures with exponential backoff from 30 s; permanent rejections are stored as `failed` with `lastError` on the Room row while the queue continues; sync runs in the background and never blocks the UI (surfacing Room sync state in Records waits on the Room merge)

**Dependencies**: Backend tasks  
**Blocked By**: None  

---

### 3. Build Configuration & Testing
- [x] Set `minSdk 26` in build.gradle.kts
- [ ] Set `compileSdk 35` (and `targetSdk`) in build.gradle.kts — project currently uses 37 while `docs/PROJECT.MD` specifies 35. **Blocker (2026-12-18)**: the current dependency set cannot compile against `compileSdk 35` — `androidx.core:core-ktx:1.19.1`, `androidx.lifecycle:lifecycle-runtime-compose:2.11.0`, `lifecycle-viewmodel-compose:2.11.0`, and `solar-icons-*:2.0.0` declare `minCompileSdk=37` in their AAR metadata (the Solar icons artifacts also require `minAndroidGradlePluginVersion=1.0.0`), while `androidx.activity:activity:1.13.0` and `androidx.camera:camera-core:1.7.0` require `minCompileSdk=36`; compiling with 35 fails AAR metadata checks. Needs either spec alignment to 37 or a dependency/icon-library rollback decision; `compileSdk`/`targetSdk` remain 37 for now.
- [x] Disable release optimization for debugging (`release { optimization { enable = false } }`)
- [x] Unit tests: permission flow, letterbox conversion, NMS logic — preprocessing/letterbox/contract unit tests added (`ColorConverterTest` 8, `DetectorTensorContractTest` 6, `LetterboxTest` 10, `ImagePreprocessorTest` 6), detection decoding/NMS/inference tests added (`DetectionDecoderTest` 8, `NmsTest` 9, `DetectorInferenceTest` 9), assessment/severity/coverage tests added (`ConditionAssessmentTest` 48, `SeverityClassifierTest` 16, `CoverageCalculatorTest` 15, `DetectionAssessmentTest` 10), and permission-flow state tests added (`CameraPermissionStateTest` 9: fresh/initial-granted states, single request gating, grant/deny results, launch failure, `ON_RESUME` rechecks before/after request, stage precedence); 174 total JVM tests passing (`:app:testDebugUnitTest`)
- [x] Integration test: camera capture → inference → assessment — pure-JVM pipeline test added (`CaptureToAssessmentIntegrationTest` 5 tests) exercising synthetic captured pixels (BGR) → `ImagePreprocessor`/letterbox → fake single-threaded LiteRT `DetectorModelInterpreter` via `ModelLifecycle`/`DetectorInference` → `DetectionAssessment` for Damage (crack + spalling/NMS), Waste (floating debris), and no-detection (`NO_DAMAGE_DETECTED`); actual on-device camera/model runtime remains pending

**Dependencies**: UI and AI tasks  
**Blocked By**: None  

---

## Next Steps (Priority Order)

1. **Port assessment rules** — done: model assets are present in `app/src/main/assets/` (`damage_dynamic_int8.tflite`, `waste_dynamic_int8.tflite`, plus `damage_float32.tflite` / `waste_float32.tflite` dev variants), wired through `ModelAssets`/`LiteRTModelLoader`, with tensor shapes verified and encoded in `inference/DetectorTensorContract.kt` (input `(1, 640, 640, 3)`; output `(1, 6, 8400)` Damage / `(1, 5, 8400)` Waste); the Python assessment rules are ported verbatim to `assessment/` (`ConditionAssessment.kt`, `SeverityClassifier.kt`, `CoverageCalculator.kt`, `DetectionAssessment.kt`, `AssessmentModels.kt`) with 89 JVM tests. Remaining: wire the engine into live Result UI and exclude the model binaries from Git if still desired.
2. **Implement inference pipeline** — model lifecycle, real LiteRT loader/asset contract, verified tensor contract, image preprocessing/letterbox, detection inference + NMS, and the assessment rules port are done (`inference/ModelLifecycle.kt`, `ModelAssets.kt`, `LiteRTModelLoader.kt`, `DetectorTensorContract.kt`, `ColorConverter.kt`, `Letterbox.kt`, `ImagePreprocessor.kt`, `Detection.kt`, `DetectionDecoder.kt`, `Nms.kt`, `DetectorInference.kt`, `assessment/ConditionAssessment.kt`, `SeverityClassifier.kt`, `CoverageCalculator.kt`, `DetectionAssessment.kt`, `AssessmentModels.kt`, unit-tested); remaining AI integration is wiring `DetectorInference` + `DetectionAssessment` into `ResultViewModel`/`ResultScreen` and feeding `AssessmentResult` (and 2dp severity box overlays) into `completeCapture` so live Results leave the honest "Assessment unavailable" state
3. **Merge Room records into Records** — teach `RecordRepository`/`RecordsScreen` to read/merge `scan_records` with Firestore inspections (including pending/failed sync state, `lastError`, and local photo paths); `RecordSyncWorker` already drains the queue and syncs on network availability, and `openRecord` already overlays the local Room `photoPath` on synced rows
4. **Verify camera → Result → Save on device** — with a signed-in worker and cached assignment, exercise permission/capture, populated and no-assessment Result states, note dialog, feedback, Save local photo copy + Room insert + Firestore sync / WorkManager retry, Records visibility, and Record detail local photo display/delete
5. **Finish auth polish** — optional WorkManager retry for offline sign-out reporting
6. **Align SDK configuration and add tests** — reconcile `compileSdk`/`targetSdk` with the spec (blocked: current `core-ktx` 1.19.1 / `lifecycle-*` 2.11.0 / `solar-icons-*` 2.0.0 require `minCompileSdk=37` and `activity` 1.13.0 / `camera-*` 1.7.0 require 36, so `compileSdk 35` fails AAR metadata checks; needs spec alignment to 37 or a dependency/icon rollback decision); permission-flow state tests (`CameraPermissionStateTest` 9) and the pure-JVM camera→inference→assessment pipeline test (`CaptureToAssessmentIntegrationTest` 5) are done (174 JVM tests total), so add remaining coverage for Room save/sync state, `RecordSyncWorker` batching, and `LocalPhotoStore` copy/resolve/delete safety

## Dependencies Between Domains

```mermaid
graph TD
    UI[UI Tasks] --> |Shared| PERM[Permissions/Manifest]
    BACKEND[Backend Tasks] --> |Auth| UI
    AI[Ai Integration] --> |Assessment Rules| UI
    BACKEND --> |Record Schema| AI
    PERM --> |Camera| UI
```

## Review Gate Strategy

- **UI changes**: `review-readability` — clear naming, maintainability
- **AI/Backend changes**: `review-reliability` — determinism, state consistency
- **All 4R lenses**: `review-risk` — data exposure, permission handling
- **Full review (all lenses)**: >400 changed lines or security modifications

---

*Updated on 2026-12-18 to reflect the AI model lifecycle state machine and real LiteRT loader/asset contract (`inference/ModelLifecycle.kt`, `inference/ModelAssets.kt`, `inference/LiteRTModelLoader.kt`, LiteRT 2.3.0 dependency, `ModelLifecycleTest` 9/9 + `ModelAssetsTest` 5/5 passing with `:app:testDebugUnitTest` and `:app:assembleDebug`, four bundled `.tflite` assets packaged in the debug APK), the worker dashboard Home tab, separate Assigned work tab, modernized worker UI (shape tokens, bottom-nav pill indicator, EmptyState, shared AssignmentCard, Dashboard/Assigned/Detail/Scan/Records/Sign-in polish), shared Firebase context, worker-only auth/session gate, ViewModel state management, the CameraX 1.7 Camera preview & capture screen now routing to the Result screen, the Result & assessment display (`ResultScreen` populated/no-assessment/assessing/error/no-target states, Damage/Waste/Metal category badges, note dialog, 0–10 feedback, sticky Save), offline-first Room persistence (`CanalGuardDatabase` `canalguard.db` schema v2 / `scan_records` + `cached_assignments` via KSP 2.3.16 + Room 2.8.5) with a best-effort Firestore save, the WorkManager 2.12.0 `RecordSyncWorker` queue (unique work, batches of 10, `NetworkType.CONNECTED`, exponential backoff, idempotent `syncLocalRecord`), the Room active-assignment cache and Firestore 403 token refresh-and-retry, the Records list/detail with canal search, From/To date filters, day grouping, and offline pending sync indicator, local-only photo storage (`LocalPhotoStore` copy into app-private `filesDir/photos` with `file://` URI in Room `photoPath`, never uploaded; Record detail local photo display via Room lookup with "Delete photo from this device" confirmation that clears `photoPath` while keeping the record), the verified tensor contract and image preprocessing/letterbox (`inference/ColorConverter.kt`, `Letterbox.kt`, `ImagePreprocessor.kt`, `DetectorTensorContract.kt`; `ColorConverterTest` 8, `DetectorTensorContractTest` 6, `LetterboxTest` 10, `ImagePreprocessorTest` 6 green), the detection inference/NMS layer (`inference/Detection.kt`, `DetectionDecoder.kt`, `Nms.kt`, `DetectorInference.kt`; `DetectionDecoderTest` 8, `NmsTest` 9, `DetectorInferenceTest` 9 green), the assessment rules port (`assessment/AssessmentModels.kt`, `ConditionAssessment.kt`, `SeverityClassifier.kt`, `CoverageCalculator.kt`, `DetectionAssessment.kt`; `ConditionAssessmentTest` 48, `SeverityClassifierTest` 16, `CoverageCalculatorTest` 15, `DetectionAssessmentTest` 10 green, 160 total JVM tests), and the remaining AI integration work: wiring `DetectorInference` + `DetectionAssessment` into `ResultViewModel`/`ResultScreen` (live assessment + 2dp box overlays), and Room-record merging.*

---

*Refactor note (2026-12-18): `WorkerViewModel` was split into one ViewModel per screen (`SignInViewModel`, `DashboardViewModel`, `AssignmentsViewModel`, `AssignmentDetailViewModel`, `ScanEntryViewModel`, `CameraViewModel`, `ScanContextViewModel`, `ResultViewModel`, `RecordsViewModel`, `RecordDetailViewModel`, `SettingsViewModel`, `ProfileViewModel`, `ChangePasswordViewModel`, `AboutViewModel`) plus the Activity-scoped `AppViewModel` shell (`worker/AppViewModel.kt`, `AppNavigator`, `AppUiMessenger`, `WorkerScreen`, route-scoped `ViewModelStoreOwner` in `MainActivity`). `di/AppContainer` builds the dependency graph; all Room/photo/SharedPreferences/Firestore access now goes through `AssignmentRepository`, `RecordRepository`, and `SettingsRepository`. `:app:assembleDebug` and `:app:testDebugUnitTest` (44/44) pass.*

---

*Detection note (2026-12-18): detection inference + NMS implemented (`Detection.kt`, `DetectionDecoder.kt`, `Nms.kt`, `DetectorInference.kt`, `DetectorTensorContract.outputElementCount`, `LiteRTModelInterpreter.runInference` with reusable direct buffers). Channel-major `(1, C, 8400)` decode maps letterboxed pixels to clamped source-photo boxes with strict `confidence > threshold` (default `0.25f`); greedy per-class NMS suppresses when `iou > 0.7`; `DetectorInference.detect` runs one `runInference` per photo inside `ModelLifecycle.scan`. `:app:testDebugUnitTest` (71/71) and `:app:assembleDebug` pass. Assessment rules and Result wiring remain pending; no on-device model performance verification yet.*

---

*Assessment port note (2026-12-18): assessment rules ported verbatim to `assessment/` (`AssessmentModels.kt`, `ConditionAssessment.kt`, `SeverityClassifier.kt`, `CoverageCalculator.kt`, `DetectionAssessment.kt`). `ConditionAssessment` mirrors `condition_assessment.py` (label normalization/maps, inclusive `>= threshold` filtering vs decoder strict `>`, confidence stats, exact status/action/message/recommendation/disclaimer strings, `assess`, `combineAssessments`); `SeverityClassifier` mirrors `severity.py` (0.15/0.40 bands, 0.07 margin, `inconclusive`, zero → `null`/`no_coverage`, invalid ratios rejected); `CoverageCalculator` mirrors `coverage.py` (pixel rasterization, ascending class_id, higher ID wins); `DetectionAssessment` maps Damage classId 0/1 → `damage_0`/`damage_1` → crack/spalling and Waste classId 0 → `floater` → `floating_debris`. `ConditionAssessmentTest` (48), `SeverityClassifierTest` (16), `CoverageCalculatorTest` (15), `DetectionAssessmentTest` (10) add 89 JVM tests: `:app:testDebugUnitTest` 160/160 green and `:app:assembleDebug` passes. Live Result wiring (`DetectorInference` + `DetectionAssessment` into `ResultViewModel`/`ResultScreen`, 2dp box overlays) and on-device verification remain pending.*

---

*Offline sign-in note (2026-12-18): added `repository/NetworkStatusRepository.kt` (`NetworkStatusRepository`/`AndroidNetworkStatusRepository` via `ConnectivityManager` `NET_CAPABILITY_INTERNET`), wired `AppContainer.networkStatusRepository`, `ACCESS_NETWORK_STATE` in `AndroidManifest.xml`, `SignInViewModel.showOfflineBanner` (checked on init, re-checked before sign-in; offline blocks the Firebase call and clears the message), and the `SignInScreen` "Connect once to sign in" banner plus `Sign in — offline` preview. `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain` passes (160/160 JVM tests). Live offline-launch verification on the emulator was not performed to avoid clearing the persisted worker session.*

---

*Testing note (2026-12-18): extracted the camera permission flow into pure-Kotlin `features/scan/CameraPermissionState.kt` (`CameraPermissionStage` Capture/PermissionDenied/Loading + `CameraPermissionState` transitions) and wired `CameraScreen` to it through a saveable three-boolean `listSaver`, preserving the original first-entry request, grant/deny, launch-failure, and `ON_RESUME` recheck behavior; `CameraPermissionStateTest` adds 9 JVM tests. Added pure-JVM `integration/CaptureToAssessmentIntegrationTest` (5 tests) covering synthetic BGR captured pixels → `ImagePreprocessor` → fake `DetectorModelInterpreter` via `ModelLifecycle`/`DetectorInference` → `DetectionAssessment` for Damage crack/spalling/NMS, Waste floating debris, and no-detection. `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain` passes with 174/174 JVM tests (0 failures/errors/skips) and debug APK assembly; no raw `Text(` or `Color(0x...)` additions outside shared wrappers/theme. Remaining coverage: Room save/sync state, `RecordSyncWorker` batching, and `LocalPhotoStore` copy/resolve/delete safety; real device camera/model runtime verification remains pending. `compileSdk 35` alignment stays unchecked/blocked: `core-ktx` 1.19.1, `lifecycle-runtime-compose`/`lifecycle-viewmodel-compose` 2.11.0, and `solar-icons-*` 2.0.0 require `minCompileSdk=37`, while `activity` 1.13.0 and `camera-*` 1.7.0 require 36.*

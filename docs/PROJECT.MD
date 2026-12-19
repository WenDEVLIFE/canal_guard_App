# Mobile App — Project

The worker client. One Android app, two detectors, one selected at a time.
Shared design decisions live in `docs/DESIGN.md`; this file records how the app is built.

## 1. Purpose

A field instrument for a barangay worker inspecting open concrete roadside canals.
The worker selects a mode, photographs the canal surface, gets a preliminary
assessment, and saves a record. Records sync when a network appears; photographs never
leave the device.

## 2. Scope

| In scope | Out of scope |
|---|---|
| Android only, Jetpack Compose, one activity | iOS, tablets, foldable-specific layouts |
| Damage **or** waste inference, selected per scan | Both models in one frame |
| Still-photo scan, ≤ 2 s per scan on target device | Video stream, 30 FPS, frame-by-frame AR |
| Local record store, offline by default | Cloud inference, server-side scoring |
| Sync of record metadata only | Photo upload, storage buckets |
| English + Tagalog UI | Self-registration, password reset by the app |
| Assigned investigation list (downloaded) | Location or assignment creation/editing on the phone |

Non-goals that are also safety rules: the app does not certify structural safety, does
not estimate hydraulic capacity, and does not issue repair specifications.

## 3. Stack

| Layer | Choice |
|---|---|
| Language / UI | Kotlin, Jetpack Compose, Material 3 as a base only (tokens from `Theme.kt`) |
| Min SDK / target | 26 / 35 (single `minSdk` for the whole app); `compileSdk 35` |

> **SDK/test note (2026-12-18)**: `compileSdk 35` / `targetSdk 35` remain the spec values above, but the current dependency set cannot compile against 35 — `core-ktx` 1.19.1, `lifecycle-runtime-compose`/`lifecycle-viewmodel-compose` 2.11.0, and `solar-icons-*` 2.0.0 require `minCompileSdk=37`, while `activity` 1.13.0 and `camera-*` 1.7.0 require 36 — so the build currently uses 37 pending a spec-alignment or dependency/icon rollback decision. JVM unit tests now total 237, including permission-state tests (`CameraPermissionStateTest` 9), a pure-JVM capture→inference→assessment pipeline test (`CaptureToAssessmentIntegrationTest` 5), AI subject guard tests (`AiSubjectPolicyTest` 6, `DetectionAssessmentGuardTest` 6), live Result UI mapper tests (`AssessmentResultMapperTest` 9), repository tests (`InspectionPayloadTest` 5, `RecordMergeTest` 10, `AssignmentSyncPolicyTest` 6), and assignment map-URI tests (`LocationMapsTest` 7); real device camera/model runtime verification remains pending.
| Inference | LiteRT, `com.google.ai.edge.litert:litert:2.3.0` |
| AI subject guard | Bundled on-device ML Kit `com.google.mlkit:face-detection:16.1.7` + `com.google.mlkit:image-labeling:17.0.9` (offline, no face recognition/identity, no upload) |
| Models | TFLite from `WenDEVLIFE/canalguard-ai`, `*_dynamic_int8.tflite` preferred |
| Camera | CameraX (`ImageCapture` stills, `Preview` for framing) |
| Auth | Firebase Auth, email + password — shared project `canalguard-83330`; worker-only mobile gate over `users/{uid}` profile + custom claim, admins rejected |
| State | Per-screen ViewModels with `StateFlow` state (one class per screen), coordinated by an Activity-scoped `AppViewModel` shell; collected with `collectAsStateWithLifecycle` |
| Remote data | Cloud Firestore, offline persistence enabled |
| Local records | Room, plus the app's private files dir for JPEGs |
| i18n | `res/values/strings.xml`, `res/values-fil/strings.xml`, `res/xml/locale_config.xml` |

Never ship `*_full_integer_quant.tflite` — see `docs/MODELS.md` §2.

## 4. Module map

```
app/src/main/java/com/wendev/canalguard/
  MainActivity.kt      splash → AppContainer → AppViewModel → WorkerApp (route-scoped screen ViewModels)
  di/                  AppContainer.kt — builds repositories, stores, theme prefs, alert messenger, AI subject guard, and the single-resident model lifecycle + detector inference once
  security/            AiSubjectPolicy.kt (blocked subject tokens + detection-class allowlist), ScanSubjectGuard.kt (guard interface/result), MlKitScanSubjectGuard.kt (bundled offline ML Kit face detection + image labeling guard)
  firebase/            FirebaseConfig.kt — google-services auto-init + BuildConfig fallback
  repository/          AssignmentRepository.kt, RecordRepository.kt, SettingsRepository.kt, NetworkStatusRepository.kt — sole data/storage/auth/connectivity access
  worker/              AppViewModel.kt, AppNavigator.kt, AppUiMessenger.kt, WorkerScreen.kt, ViewModelFactory.kt — shell route state, navigation, alerts
  features/*/          screen composables + one ViewModel per screen under auth, dashboard, assignments, scan, result (including `AssessmentResultMapper`), records, settings
  ui/theme/            Theme, Color, Type, Tokens — the only colour source
  ui/components/       Logo, Text, TextFields, Buttons, AppBar, AlertDialog, Card, Rows, etc.
  ui/previews/         PreviewFixtures, ComponentPreviews, PreviewSurface
```

**Repository/DI refactor (2026-12-18)**: `di/AppContainer` is the composition root: it initializes Firebase, builds `ThemePreferences`, `AssignmentCacheStore`, `LocalRecordStore`, `LocalPhotoStore`, and constructs the repositories once. `AssignmentRepository` owns assignments, profile, auth/session, password change, and inspection writes; `RecordRepository` owns all local scan-record and photo access (`loadRecords`, `overlayLocalPhoto`, `deleteLocalPhoto`, `discardPendingCapture`, `pendingRecords`, `updateSyncState`, `requeueFailed`, `requestSync`, local-first `saveResult`); `SettingsRepository` wraps `ThemePreferences`; `NetworkStatusRepository` (`AndroidNetworkStatusRepository`) wraps `ConnectivityManager` internet-capability checks for the sign-in offline banner. ViewModels, composables, `MainActivity`, and `RecordSyncWorker` never call Room DAOs/stores, `ThemePreferences`, or Firestore directly (only `RecordSyncWorker` keeps the `FirebaseAuth.currentUser` check). Each screen route (other than the inline `Loading` spinner) has its own ViewModel class created in a route-scoped `ViewModelStoreOwner` in `MainActivity` and receives an `AppNavigator` implemented by `AppViewModel`. Route scoping clears screen state on navigation/re-entry (e.g. Records reloads and resets its filter). Behavior adjustments: generic session-restore failures now land on `SignIn("Could not restore your session. Sign in again.")` after the repository signs out instead of falling back to Dashboard; sign-in assignment-load failures use Dashboard's own "Could not load assignments. Try again." message; the "Photo deleted from this device…" message is no longer emitted because `RecordDetailScreen` never displayed it.

Planned modules (not yet implemented): `capture/` (CameraX), `result/` (result screen, note sheet), `records/` (Room records), `sync/` (WorkManager queue). The `inference/` package implements the model lifecycle state machine, LiteRT loader/asset contract, verified tensor shapes (`DetectorTensorContract.kt`), pure-Kotlin preprocessing/letterbox (`ColorConverter.kt`, `Letterbox.kt`, `ImagePreprocessor.kt`), and detection decoding/NMS/inference (`Detection.kt`, `DetectionDecoder.kt`, `Nms.kt`, `DetectorInference.kt`). The `assessment/` package now implements the Kotlin port of the Python engine: `AssessmentModels.kt` (status/action/mode/result/severity/coverage models), `ConditionAssessment.kt` (verbatim port of `condition_assessment.py`), `SeverityClassifier.kt` (verbatim port of `severity.py`), `CoverageCalculator.kt` (verbatim port of `coverage.py`), and `DetectionAssessment.kt` (maps inference `Detection` output to coverage + assessment and enforces the subject output-class allowlist). The `security/` package holds the AI subject safety guard: `AiSubjectPolicy` (pure-Kotlin face/person + animal label tokens and target-only detection-class allowlist), `ScanSubjectGuard` (guard interface/result), and `MlKitScanSubjectGuard` (bundled on-device ML Kit face detection + image labeling, fail-closed, no recognition/identity/storage/upload). **Live assessment wiring (2026-12-18)**: `AppContainer` owns the single-resident `ModelLifecycle(LiteRTModelLoader(appContext))` and `DetectorInference(modelLifecycle)`; `ResultViewModel` runs subject guard → sampled JPEG decode (max side ~1024 px, IO) → `ImagePreprocessor` (RGB, Default) → `DetectorInference.detect(InferenceModel)` → `DetectionAssessment.assess` → `AssessmentResultMapper` → `ResultScreen`. Home's and the Scan tab's `CanalGuardModeSegmentedControl` select Damage/Waste (session-only, shared via `AppViewModel.selectedMode`) and carry it through the camera/`Result` flow; the Scan tab opens the camera immediately with an overlaid mode/task selection panel that auto-closes once an assigned task is selected (a settings icon reopens it; "Done" closes it) and the shutter gated until a task is selected and the panel is closed, `CameraScreen` shows the matching banner, and `ResultViewModel` selects the matching `InferenceModel`. Guard-blocked/unverifiable photos keep their refusal copy; `ModelLifecycleException` shows "Scanner unavailable — contact your supervisor." and other failures (missing/unreadable photo, inference/assessment) show "Scan did not complete — retake", with Save disabled and no fabricated assessment. 2dp severity box overlays are drawn over the Result photo and Record detail from normalized `DetectionOverlay`s via the shared `DetectionBoxOverlay` (`DetectionOverlayMapper`); boxes are persisted locally in Room `scan_records.detectionBoxes` (DB v3, `MIGRATION_2_3`) and never synced to Firestore.

`assessment/` is a port, not a rewrite of the rules. Status, severity, action and
recommendation text must match the Python engine verbatim, because the contract in
`docs/INSPECTION_RECORD.md` §3–§5 is defined by that engine. The implemented port lives
in `app/src/main/java/com/wendev/canalguard/assessment/` (`ConditionAssessment.kt`,
`SeverityClassifier.kt`, `CoverageCalculator.kt`, `DetectionAssessment.kt`,
`AssessmentModels.kt`) and is covered by JVM unit tests in
`app/src/test/java/com/wendev/canalguard/assessment/`.

## 5. Data flow

```
CameraX still ──> subject guard (on-device ML Kit: faces/people/animals blocked)
                       │ allowed
                       ▼
                Bitmap ──> letterbox 640×640 (grey 114, BGR→RGB, /255)
                                  │
                                  ▼
                       LiteRT interpreter (one model)
                                  │  (1,6,8400) damage | (1,5,8400) waste
                                  ▼
                     decode cx,cy,w,h in px ──> NMS IoU 0.7 ──> boxes in photo space
                     (DetectionDecoder)          (Nms)
                                  │
                                  ▼
                  output-class allowlist ──> assessment rules ──> Record (UUID v4 at capture)
                                  │
                    ┌─────────────┴──────────────┐
                    ▼                            ▼
             Room row + JPEG path          sync_state = pending
                    │                            │
                    └────────► SyncWorker ──► Firestore `inspections/{id}`
```

Before any assessment runs, `ResultViewModel` sends the captured photo through
`ScanSubjectGuard` (`MlKitScanSubjectGuard`). Photos with faces/people or animal content
are refused with a severe `assessmentError` and Save stays disabled; unreadable photos or
verification errors fail closed the same way. Allowed photos are decoded at a sampled
size (max side ~1024 px), preprocessed to the RGB 640×640 letterbox input, run through
`DetectorInference` (the single resident interpreter selected by the Home mode), passed
through `DetectionAssessment` and mapped by `AssessmentResultMapper` into the populated
`AssessmentResult` shown by `ResultScreen`. On the output side,
`DetectionAssessment` filters raw detections through `AiSubjectPolicy.isAllowedDetectionClass`
and throws `NonTargetSubjectException` when every raw detection is non-target, so blocked
classes never reach coverage, counts, or the rule engine.

What syncs: the fields in `docs/INSPECTION_RECORD.md` §2, minus local-only fields
(§7). What never syncs: the JPEG, the local URI, raw boxes, normalized `detectionBoxes`
(local-only in Room `scan_records`), and GPS unless the worker granted location for that scan.

Detection decoding and NMS are implemented in `inference/DetectorInference.kt`
(`detect`), `inference/DetectionDecoder.kt`, and `inference/Nms.kt`: one
`runInference` per photo, channel-major `(cx, cy, w, h)` + class scores decoded from
letterboxed space to clamped source-photo pixels with strict `confidence > threshold`
(default `0.25f`), then greedy per-class NMS at IoU `0.7` (`iou > 0.7` suppressed).
The assessment rules are implemented in `assessment/` (`ConditionAssessment`,
`SeverityClassifier`, `CoverageCalculator`, `DetectionAssessment`), matching the
Python engine verbatim; `DetectionAssessment.assess` bridges inference boxes to
coverage + assessment. Live wiring is implemented: `AppContainer` owns
`ModelLifecycle(LiteRTModelLoader)` + `DetectorInference`; `ResultViewModel` runs
subject guard → sampled JPEG decode → `ImagePreprocessor` (RGB) → `DetectorInference.detect`
→ `DetectionOverlayMapper` (normalized boxes, persisted locally in Room) → `DetectionAssessment.assess` →
`AssessmentResultMapper` → `ResultScreen`; Home's and the Scan tab's
overlaid `CanalGuardModeSegmentedControl` select Damage/Waste (session-only, shared via
`AppViewModel.selectedMode`) and carry it through the camera/`Result` flow (the Scan tab
opens the camera immediately with mode + assigned-task selectors overlaid, shutter gated
until an assigned task is selected).
`ResultScreen` and Record detail draw target-allowed boxes over the photo through the shared
`DetectionBoxOverlay` as 2dp severity-colour strokes with a 4dp `surface` halo (no
labels/confidence numbers), mapped through `ContentScale.Crop`. Boxes are persisted locally
in Room `scan_records.detectionBoxes` (compact `DetectionOverlayCodec` text; DB v3 with
`MIGRATION_2_3`) so Record detail redraws them after Save/restart, and are never
uploaded/synced to Firestore. Record detail also shows "Scan mode: Damage/Waste" near the
verdict. Model
lifecycle failures show "Scanner unavailable — contact your supervisor." and other
failures show "Scan did not complete — retake", disabling Save and clearing boxes;
coverage formatting via `CoverageFormat` shows small nonzero values as `<0.1%` or one
decimal below 10% instead of rounding to `0%`.

## 6. Auth model

- Email + password only. The web admin provisions accounts through the shared
  Firebase project `canalguard-83330`; there is no sign-up or password reset on the phone.
- `worker_id` is the Firebase UID, taken from `FirebaseAuth.currentUser.uid`.
- Worker-only gate (`AssignmentRepository.ensureWorkerAccess`, enforced in `signIn` and
  `restoreSession`): `users/{uid}` must exist, `enabled` must not be `false`, and the role
  must be `worker` from the custom claim or the profile. An `admin` claim or profile is
  rejected; a non-worker/missing role in both is rejected too. Disabled accounts get
  "This worker account is disabled. Contact your supervisor."; others get
  "This account is not a worker account." Any failed check after Auth sign-in calls
  `auth.signOut()`, so no half-session remains.
- On sign-in the token is force-refreshed with `getIdToken(true)` and the profile is read
  from Firestore. Worker Firestore reads/writes use `retryOnFirestorePermissionDenied`:
  a `PERMISSION_DENIED` triggers one forced token refresh (`getIdToken(true)`) and one
  retry; if refresh fails offline the original error propagates so Room cache / local
  pending-save paths take over.
- Session persists in Firebase Auth so an offline device keeps working.
  `restoreSession` is offline-tolerant: when `users/{uid}` is unavailable it allows the
  stored session only if the cached token role is absent or `worker`; otherwise it signs
  out. Sign-out does a bounded network round-trip, then always clears local Auth and
  clears Firestore persistence; the UI reports whether the server was reached.
- UI state and loading flags live in one ViewModel per screen on a `StateFlow`,
  collected with `collectAsStateWithLifecycle`. The Activity-scoped `AppViewModel`
  owns the current `WorkerScreen` route, theme mode, session restore, and alerts
  (`AppUiMessenger` → `CanalGuardAlertDialog`); each screen ViewModel calls an
  `AppNavigator` (implemented by `AppViewModel`) so navigation stays with its actions.
- Firestore rules (owned by the web repo `firestore.rules`) are the enforcement point:
  workers read only their own `investigations` and `inspections`, cannot read
  `locations`/`canals`/`alerts`/`admin_audit`, and may transition tasks
  `open` → `in_progress` → `submitted` only when tied to a matching inspection.
- See `docs/FIREBASE.md` for the shared context, account contract, and state table.
- **Assignment detail "Open in maps" (2026-12-18)**: `features/assignments/LocationMaps.kt` adds pure `buildGeoMapUri(latitude, longitude, label)` / `buildWebMapUri(latitude, longitude)` builders and `openLocationInMaps(context, latitude, longitude, label)`. When both coordinates are present, `AssignmentDetailScreen` shows a full-width `CanalGuardSecondaryButton("Open in maps")` under the coordinates meta in the Overview card. Tapping it launches a generic `geo:` chooser (`Open location in maps`) so Google Maps or any installed maps app can handle it, falling back to `https://www.google.com/maps/search/?api=1&query=<lat>,<lng>` when no maps app resolves or the chooser fails; non-Activity contexts add `FLAG_ACTIVITY_NEW_TASK`, and all launches are wrapped so they never crash. `AndroidManifest.xml` declares a `<queries>` intent for the `geo` scheme so `resolveActivity` sees map apps on Android 11+.

## 7. Offline behaviour

Offline is the normal state, not an error state.

| Situation | Behaviour |
|---|---|
| No network, signed in | Assignments load from the Room `cached_assignments` cache (`Offline · cached`); full scan → assess → save to Room `scan_records` as `pending` first, with a best-effort direct Firestore write. `RecordSyncWorker` is enqueued with a `NetworkType.CONNECTED` constraint so it waits for connectivity. Records (`RecordRepository.loadRecords`) merges local Room rows with Firestore and falls back to local rows (`fromCache = true`) when the remote read fails. Sync pill shows `Offline · N pending` |
| First launch without network | Blocked at sign-in with "Connect once to sign in" |
| Token expired while offline | Scans still save locally as `pending`; sync defers until network/token refresh succeeds. `retryOnFirestorePermissionDenied` force-refreshes the ID token and retries once; if still denied, `RecordSyncWorker` marks that row `failed` with `last_error` |
| Quiet network | `RecordSyncWorker` (unique work `canalguard_record_sync`, batches of 10 pending Room rows) drains the queue when connected and retries transient failures with exponential backoff starting at 30 s (WorkManager default cap). At the start of each worker run it calls `RecordRepository.requeueFailed()` (`LocalScanRecordDao.requeueFailed`) once to move existing `failed` rows back to `pending` with `lastError = NULL` so they are retried when sync runs again |
| One record rejected (reassigned/cancelled/moved assignment, or permission denied) | Marked `failed` with `last_error` in Room, the queue continues, and the record stays in Room; it is requeued on the next worker run |
| Duplicate upload | `syncLocalRecord` checks the inspection id first; an existing Firestore inspection is treated as success without overwriting it (inspections are immutable). A `PERMISSION_DENIED` reading a not-yet-existing inspection is treated as absent so the first upload is not marked `failed` |
| Successful sync | Creates `inspections/{id}` in Firestore with `sync_state = "synced"` (the document only exists once uploaded) and moves the task `open` → `in_progress` → `submitted` with the matching inspection in one batch; task status `submitted` is accepted for additional scans, updating `last_inspection_id`/`worker_submitted_at` while staying `submitted`; the local Room row becomes `synced`. Direct Result saves use the same full `syncLocalRecord` payload (`buildInspectionFields`) for Damage and Waste: assessment, mode, coverage, feedback, versions, and `has_photo` — never photo bytes, photo paths/URIs, or raw detection boxes. `RecordRepository.loadRecords` merges Room `scan_records` + Firestore inspections so pending/failed/offline local rows and photo paths appear alongside remote records |

Photo deletion is a local policy and never deletes the record (`docs/INSPECTION_RECORD.md` §7).

## 8. Model lifecycle

`idle → loading → ready → scanning → stopping → idle`, with an `error` state reachable
from `loading` and `scanning`. Only one interpreter is resident. Switching mode stops
accepting input, waits for the in-flight scan, releases the interpreter, then loads the
other model. Reuse the interpreter across scans in a session; never reload per photo.

Implemented in `inference/ModelLifecycle.kt`: `ModelLifecycle` exposes `state`, `activeModel`,
and `lastError` `StateFlow`s and serializes `selectModel`, `scan`, and `stop` with a `Mutex`
(`load`/`close` run on an injectable `ioDispatcher`, default `Dispatchers.IO`). Switching
closes the resident interpreter before loading the other model, an in-flight `scan` holds
the lock so switching waits for it to finish, and load/scan failures release the handle
and enter `Error`; `selectModel` retries from `Error` and `stop()` resets to `Idle`.
Loading is abstracted behind `ModelInterpreterLoader`/`ModelInterpreter`, so the state
machine is unit-tested without assets in
`app/src/test/java/com/wendev/canalguard/inference/ModelLifecycleTest.kt` (9 tests). LiteRT
2.3.0 (`com.google.ai.edge.litert:litert`) is added to the version catalogue and app
dependencies. The real LiteRT binding and asset contract are now implemented:
`inference/ModelAssets.kt` defines `InferenceModel { Damage, Waste }`,
`ModelPrecision { DynamicInt8, Float32 }`, and the asset filename mapping (default
`DynamicInt8` → `app/src/main/assets/damage_dynamic_int8.tflite` /
`waste_dynamic_int8.tflite`; float32 dev variants optional). `inference/LiteRTModelLoader.kt`
reads the asset bytes on `Dispatchers.IO` into a direct native-order `ByteBuffer` and
creates a single-threaded `org.tensorflow.lite.Interpreter` (`setNumThreads(1)`) wrapped
in `LiteRTModelInterpreter`, keeping no cache so `ModelLifecycle` still owns the single
resident interpreter. Tensor shapes are verified in `inference/DetectorTensorContract.kt`
(input `(1, 640, 640, 3)`; outputs `(1, 6, 8400)` Damage / `(1, 5, 8400)` Waste), and
preprocessing/letterbox is implemented in `inference/ColorConverter.kt`,
`inference/Letterbox.kt`, and `inference/ImagePreprocessor.kt` (pure-Kotlin transforms
plus a `Bitmap.getPixels` adapter). Detection inference is implemented too:
`DetectorInference` selects or reuses the resident model through `ModelLifecycle` and
runs one `DetectorModelInterpreter.runInference` per photo (`LiteRTModelInterpreter`
uses reusable direct native-order buffers with `setNumThreads(1)`); `DetectionDecoder`
decodes channel-major `(cx, cy, w, h)` and per-class scores into clamped source-photo
`Detection`s with strict `confidence > threshold` filtering (default `0.25f`); `Nms`
applies greedy per-class suppression at IoU `0.7` (`iou > 0.7`). The assessment rules
are implemented in `assessment/` (`ConditionAssessment.kt` port of
`condition_assessment.py`, `SeverityClassifier.kt` port of `severity.py`,
`CoverageCalculator.kt` port of `coverage.py`, `DetectionAssessment.kt` bridge, and
`AssessmentModels.kt`), covered by 89 JVM tests. Live wiring is implemented:
`AppContainer` owns `ModelLifecycle(LiteRTModelLoader)` + `DetectorInference`;
`ResultViewModel` runs subject guard → sampled JPEG decode → `ImagePreprocessor` (RGB)
→ `DetectorInference.detect(InferenceModel)` → `DetectionOverlayMapper` →
`DetectionAssessment.assess` → `AssessmentResultMapper` → `ResultScreen`; Home's and
the Scan tab's overlaid `CanalGuardModeSegmentedControl` select Damage/Waste (session-only,
shared through `AppViewModel.selectedMode`) through the camera/`Result` flow (the Scan tab
opens the camera immediately with mode + assigned-task selectors overlaid; the panel
auto-closes after task selection, a settings icon reopens it, and the shutter is gated
until a task is selected with the panel closed). Model lifecycle failure shows "Scanner unavailable —
contact your supervisor." and generic failures show "Scan did not complete — retake",
both disabling Save. Allowed detections also produce normalized `DetectionOverlay`s
(blocked classes excluded, no labels/confidence values) saved locally in Room
`scan_records.detectionBoxes` (DB v3, `MIGRATION_2_3`) and never synced, drawn by the shared
`DetectionBoxOverlay` on Result and Record detail as 2dp severity-colour strokes with a 4dp
`surface` halo mapped through `ContentScale.Crop`; error paths clear boxes and assessment. Shared `CoverageFormat`
renders small nonzero coverage as `<0.1%` or one decimal below 10% (whole percent above)
in Result and Record detail.

**AI subject safety guard (2026-12-18)**: the AI only assesses canal structures, waste,
and canal surfaces — never faces, people, or animals. `security/AiSubjectPolicy` holds
whole-word face/person + animal label tokens and the target-only detection-class
allowlist (`ConditionAssessment.DAMAGE_LABELS` / `WASTE_LABELS` keys).
`security/MlKitScanSubjectGuard` runs bundled offline ML Kit face detection (fast mode,
no landmarks/contours/classification) and image labeling (confidence `0.6f`) entirely
on-device, with no network, no face recognition/identity, no templates/biometric storage,
and no upload; failures fail closed as `Unavailable`. `AppContainer` exposes the guard
and `ResultViewModel` runs it on init (showing "Assessing…" and disabling Save while
checking), setting the refusal or verification error and keeping Save disabled for
blocked/unavailable photos. `DetectionAssessment.assess` also applies the output-class
allowlist, reports `blockedDetections`/`blockedClasses`, throws
`NonTargetSubjectException` when all raw detections are blocked, and excludes blocked
boxes from coverage/counts. Covered by `AiSubjectPolicyTest` (6) and
`DetectionAssessmentGuardTest` (6). Runtime ML Kit behavior on a device remains pending;
the live inference pipeline is wired as described above, including local-only normalized
2dp severity box overlays (`DetectionOverlayMapper`/`DetectionBoxOverlay`, persisted in
Room `scan_records.detectionBoxes`, never synced; DB v3 + `MIGRATION_2_3`) and precise
coverage formatting (`CoverageFormat`); `AssessmentResultMapperTest` (9), `CoverageFormatTest` (5),
and `DetectionOverlayMapperTest` (9) cover the pure mappers/formatters (209 JVM tests total).

## 9. External dependencies

Firebase Auth, Cloud Firestore, CameraX, Room, WorkManager, LiteRT 2.3.0, the two TFLite
artifacts, bundled ML Kit face-detection 16.1.7 + image-labeling 17.0.9 (on-device
subject guard, no Play Services model download), Inter and IBM Plex Mono (bundled font
resources, not downloadable fonts — the field device may never see the network).

Model files are not in Git (`docs/MODELS.md` §5). The build downloads them and verifies
`checksums.txt`.

## 10. Failure modes

| Failure | Detection | User-visible result |
|---|---|---|
| Model file missing or hash mismatch | Load-time check | "Scanner unavailable — contact your supervisor." Mode selector disabled |
| Interpreter OOM | `OutOfMemoryError` on allocate | Release, retry once, then same message as above |
| Camera permission denied | Permission result | Explanation + "Open settings" |
| Location denied | Permission result | Save proceeds without coordinates; no nag |
| Blur or too dark | Capture-time heuristic / low mean confidence | "Blurry — retake" / "Too dark — retake" |
| Face, person, or animal in photo | On-device `ScanSubjectGuard` (ML Kit face detection / image labeling) | Refusal copy in severe error card ("This photo is not a canal structure or waste subject. Faces, people, and animals are not scanned. Retake the photo."), Save disabled |
| Subject verification failed / unreadable photo | Guard returns `Unavailable` (fail closed) | "Could not verify this photo. Retake the photo and try again." Save disabled |
| No detections | Empty NMS output | "No target defect visible in this photo." (neutral, not green) |
| Sync rejected as unknown canal | Firestore error | `failed`, `last_error` set, note on the record row |
| Storage full | `IOException` on photo write | "Not enough storage — free some space, then save" |

## 11. Build and run

```bash
# from the repo root (Android Gradle project)
./gradlew.bat :app:assembleDebug --console=plain

# install on the connected device/emulator
./gradlew.bat :app:installDebug

# unit tests only; no instrumentation in v1
./gradlew.bat :app:testDebugUnitTest

# release bundle
./gradlew.bat :app:bundleRelease
```

`app/google-services.json` points at hosted test project `canalguard-83330` for package `com.wendev.canalguard`; it must never be committed. The file is currently tracked in this checkout — remove it from the Git index with `git rm --cached app/google-services.json` before release (and fix the `.gitignore` pattern from `.app/google-services.json` to `app/google-services.json`). Without it, `FirebaseConfig.initialize` falls back to `BuildConfig.FIREBASE_*` values from `local.properties` or environment properties (`FIREBASE_API_KEY`, `FIREBASE_PROJECT_ID`, `FIREBASE_APP_ID`, optional storage/sender). Model assets are handled by `app/download_models.ps1` and verified with `Get-FileHash -Algorithm SHA256` before Gradle packages them. See `docs/FIREBASE.md` for the shared Firebase context and contract.

# Firebase integration

This document is the Android worker client's reference for the Firebase context shared with the web admin dashboard (`E:\web_projects\canalguard_website`).

## Shared Firebase context

| Item | Value |
|---|---|
| Hosted test project | `canalguard-83330`, database `(default)` |
| Android package | `com.wendev.canalguard` |
| Android config | `app/google-services.json` (local config; do not commit; currently tracked in this checkout — remove with `git rm --cached app/google-services.json` before release) |
| Web admin project | Same hosted test project `canalguard-83330` |
| Web local emulator | `demo-canalguard` (Auth `127.0.0.1:9099`, Firestore `8080`, UI `4000`; `.env.example` only, no `.env.local` checked in) |

Android currently ships the hosted-test config from `app/google-services.json` and has no emulator switch. To test locally end to end, point both clients at the same Firebase project or emulator configuration. Never commit `google-services.json`, service-account JSON, or API keys. See the web docs `docs/firebase-environments.md` for provisioning and environment details.

## Account and role contract

- The web admin provisions accounts through `POST/PATCH /api/admin/users`: it creates the Firebase Auth email/password account, sets the custom claim `role` (`worker`, or `admin` only when `FIREBASE_ALLOW_ADMIN_GRANT=true`), and writes `users/{uid}` with `{ uid, email, name, role, enabled, created_at }`.
- Disabling an account sets Firebase Auth `disabled` and the profile's `enabled: false`.
- The web dashboard accepts admins only. The Android app accepts workers only.
- Worker gate (`AssignmentRepository.ensureWorkerAccess`): `users/{uid}` must exist, `enabled` must not be `false`, and the role must resolve to `worker` from the custom claim or the profile. An `admin` claim or `admin` profile is rejected even if the other source says `worker`; a non-worker/missing role in both is rejected.
- Failures:
  - Missing profile or non-worker/admin: `WrongRoleException` — "This account is not a worker account."
  - Profile disabled: `WorkerDisabledException` — "This worker account is disabled. Contact your supervisor."
  - Both extend `WorkerAccessException`, which `WorkerViewModel` catches to display `error.message`.
- Sign-in (`AssignmentRepository.signIn`): email/password sign-in, force token refresh `getIdToken(true)`, read `users/{uid}` with `Source.DEFAULT`, run the gate. Any failure after Auth sign-in signs out (`auth.signOut()`) and rethrows so no half-session remains.
- There is no sign-up, forgot-password reset, or provisioning surface in the app. Signed-in workers can change their password from Settings → Change password: `AssignmentRepository.changePassword` re-authenticates with `EmailAuthProvider.getCredential(email, currentPassword)` and then calls `user.updatePassword(newPassword)`.
- Profile (`AssignmentRepository.loadProfile`): reads `users/{uid}` with `Source.DEFAULT` (wrapped in Firestore 403 refresh-and-retry) and falls back to `Source.CACHE` on exception. Maps `name` (or `displayName`, else `"Worker"`), `email` (or the Auth email, else `""`), `role` (or `"worker"`), `enabled` (default `true`), and the Auth `uid` into `WorkerProfile`.

## Session behaviour

- Firebase Auth persistence keeps the signed-in session across restarts.
- `restoreSession`: reads the cached token role with `getIdToken(false)` (failure tolerated as `null`) and reads `users/{uid}` with `Source.DEFAULT`. If the profile snapshot is available, the worker gate runs and any failure signs out and rethrows. If the profile is unavailable (offline/no cache), the persisted session is allowed only when the cached token role is `null` or `"worker"`; a non-null non-worker role signs out and throws `WrongRoleException`.
- `signOut`: bounded network round-trip (`withTimeoutOrNull(5_000)` refresh token) is attempted, then local `auth.signOut()` and best-effort Firestore `clearPersistence()` always run. The return value reports whether the remote round-trip was reached; `WorkerViewModel.signOut` shows a different alert when the server could not be reached.
- Failure reporting is via `WorkerUiState.message` and `WorkerUiState.alert`; no WorkManager retry is used for sign-out reporting (WorkManager is used for record sync below).

## Firestore contract

- Active assignment query: `investigations` where `assignee_uid == currentUser.uid` and `status in ["open", "in_progress"]`, read with `Source.DEFAULT` (wrapped in Firestore 403 refresh-and-retry). On success the mapped assignments are written best-effort to Room `cached_assignments` keyed by worker UID. On failure (offline, unrecoverable 403), they are loaded from that Room cache, sorted by the same priority/dueDate/id comparator, with `fromCache = true`; legacy Firestore `Source.CACHE` fallback applies only when no Room cache store is injected.
- Firestore token retry (`firebase/FirebaseRetry.kt` `retryOnFirestorePermissionDenied`): catches `FirebaseFirestoreException.Code.PERMISSION_DENIED`, force-refreshes `getIdToken(true)`, retries the block exactly once, and rethrows the original error if the refresh fails (offline) or for any other error code. Used by active assignments, `loadProfile`, `saveInvestigation`, `syncLocalRecord`, and `RecordRepository.loadRecords`.
- Room schema: `CanalGuardDatabase` version 2 (`canalguard.db`) adds `cached_assignments` beside `scan_records`; migration 1→2 creates the new table without touching scan records.
- Documents map to `Assignment` using `location_snapshot` (`name`, `site_type`, `directions`, optional `canal_id`, `canal_name`, `latitude`, `longitude`), plus `location_id`, `work`, `instructions`, `priority`, `due_date` (or `dueDate`), and `status`.
- Worker task transitions: `open` → `in_progress` on save (`worker_started_at`); `in_progress` → `submitted` in the same batch as the inspection (`last_inspection_id`, `worker_submitted_at`), tied to the matching inspection (`getAfter` in rules). `syncLocalRecord` performs the same transition, updating `open` → `in_progress` first when needed and then submitting in one batch with the inspection.
- Inspection payload written by `AssignmentRepository.saveInvestigation` to `inspections/{inspectionId}`: `worker_id`, `investigation_id`, `location_id`, `captured_at`, `worker_note` (nullable), `sync_state: "synced"`. Existing inspection documents are not overwritten. The whole save runs inside the Firestore 403 refresh-and-retry helper; an offline refresh failure leaves the Room pending record intact.
- Inspection payload written by `AssignmentRepository.syncLocalRecord` for queued Room rows: the same base fields plus optional `canal_id`, `canal_name`, `location_name`, `mode` (lowercase), `schema_version`, `model_version`, `app_version`, `feedback_score`, `feedback_comment`, `has_photo` (boolean only; the local `file://` photo URI in `record.photoPath`, raw paths, and image bytes are never uploaded — photos remain on the device), and an optional `assessment` map with `severity` (lowercase), `status`, `recommendation`, `detections`, and `coverage_ratio`. `captured_at` uses the local record's `createdAtMillis`. The inspection is only created in Firestore on sync and carries `sync_state: "synced"`; after the token-refresh retry, a remaining `PERMISSION_DENIED` is converted to `RecordSyncPermanentException` ("This assignment is no longer available."). A missing, reassigned, non-`open`/`in_progress`, or location-mismatched task is also permanent; if the inspection document already exists the record is treated as synced idempotently without overwriting it.

## Record sync queue (WorkManager)

- `features/sync/RecordSyncWorker.kt` is a `CoroutineWorker` enqueued as unique work `canalguard_record_sync` (`ExistingWorkPolicy.APPEND_OR_REPLACE`) with a `NetworkType.CONNECTED` constraint and exponential backoff starting at 30 s. WorkManager initializes through its default AndroidX Startup provider.
- `LocalRecordStore.requestSync()` enqueues the worker after a failed direct save in `WorkerViewModel.saveResult`, after session restore, and after successful sign-in. Pending rows drain least-recently-created first in batches of 10 via `LocalScanRecordDao.getPending`.
- Each record uploads through `AssignmentRepository.syncLocalRecord`; success marks the Room row `synced`, `RecordSyncPermanentException` marks it `failed` with `lastError` and the queue continues, and transient failures update `lastError` (keeping `pending`) and return `Result.retry()` so WorkManager retries with backoff. When the queue is empty the worker returns `Result.success()`; without a signed-in user or Firebase config it stops without looping.
- Room `scan_records.syncState` is the local queue state; Firestore `inspections.sync_state` is `"synced"` because the document only exists once it reaches Firestore. `RecordRepository` still reads Firestore only; Room merge is pending.
- Rules and indexes are owned by the web repo: `firestore.rules` and `firestore.indexes.json` (deployed to `canalguard-83330` via `firebase.local.json`).

## Initialization flow

`MainActivity.onCreate` → `installSplashScreen()` → `FirebaseConfig.initialize(this)` (auto-init from `google-services.json`, otherwise `BuildConfig.FIREBASE_*` fallback from `local.properties`/environment; returns `configured = false` if nothing is available) + `ThemePreferences(applicationContext)` + `LocalRecordStore(applicationContext)` (Room `canalguard.db` / `scan_records`) + `AssignmentCacheStore(applicationContext)` (Room `cached_assignments`) + `LocalPhotoStore(applicationContext)` (app-private `filesDir/photos`) → `WorkerViewModel.factory(configured, themePreferences, localRecordStore, assignmentCacheStore, localPhotoStore)` (constructs `AssignmentRepository(assignmentCache = assignmentCacheStore)`) → `WorkerApp` collecting `uiState` with `collectAsStateWithLifecycle()` and applying `CanalGuardTheme(themeMode = state.themeMode)` around the Scaffold and alert dialog. WorkManager initializes through its default AndroidX Startup provider; a restored session enqueues `RecordSyncWorker` via `LocalRecordStore.requestSync()`.

## Result local save + assessment display

Camera capture (`CameraScreen` → `WorkerViewModel.completeCapture`) now creates a `WorkerScreen.Result(assignment, inspectionId = UUID, photoPath)` (bottom navigation hidden) rendering `features/result/ResultScreen`. `WorkerUiState` holds `assessment`, `isAssessingResult`, `assessmentError`, `resultNote`, `feedbackScore`, `feedbackComment`, `isSavingResult`, and `resultSaveError`; `WorkerViewModel` actions are `updateResultNote`, `updateFeedbackScore`, `updateFeedbackComment`, `retakeScan`, and `saveResult`. Live `assessment` is `null` until the TFLite/assessment pipeline is wired, so live captures show the honest "Assessment unavailable" card while previews supply populated results.

`saveResult` builds a `LocalScanRecordEntity` (inspection UUID as id, assignment/location/canal snapshot, `photoPath` = temporary camera `cacheDir` path, verdict fallback "Scan captured", optional severity/status/mode/detections/coverage/recommendation/action/versions, trimmed note, feedback score/comment, `createdAtMillis`, `syncState = "pending"`). Inside the save coroutine it first calls `LocalPhotoStore.storeCapturedPhoto(record.photoPath, record.id)`, which copies the JPEG to app-private `filesDir/photos/<inspectionId>.jpg` and returns a `file://` URI stored in Room `scan_records.photoPath`; a storage failure aborts before the Room insert and shows "Not enough storage — free some space, then save." on Result. It then upserts the record into Room via `LocalRecordStore` before calling `AssignmentRepository.saveInvestigation` best-effort. A Room failure deletes any newly stored private photo, shows a "Could not save result" alert, and stays on Result. A remote failure updates the local record's `lastError` (keeping `syncState = "pending"`), calls `LocalRecordStore.requestSync()` to enqueue `RecordSyncWorker`, and returns to Home with "Result saved on this device. Sync pending."; full success marks the Room row `synced` and returns to Home with "Result saved.".

Photos stay on the device by privacy policy: `scan_records.photoPath` holds only a local `file://` URI, `RecordSyncWorker`/`AssignmentRepository.syncLocalRecord` upload metadata/assessment/feedback plus the `has_photo` boolean and never the URI, path, or bytes, and direct `saveInvestigation` sends no photo fields. `retakeScan` discards the pending cache-dir capture via `LocalPhotoStore.discardPendingCapture` without touching stored private photos. `openRecord` opens `WorkerScreen.RecordDetail(record)` and overlays the local Room `photoPath` when present so synced Firestore-only records (whose payload has no path) still display their private photo. `deleteRecordPhoto(recordId)` resolves the local Room row, deletes only files inside `filesDir/photos` via `LocalPhotoStore.deleteStoredPhoto`, and calls `LocalRecordStore.clearPhotoPath` (`UPDATE scan_records SET photoPath = NULL WHERE id = :id`) keeping the row, sync state, feedback, assessment, note, and Firestore inspection intact; the Record detail screen receives `photoDeleted = true` to show "Photo removed from this device." / "The scan record is still saved." and the message "Photo deleted from this device. The scan record is still saved.". `RecordRepository`/Records still read Firestore only until Room read merging is implemented. No user-facing "synced" state is claimed by Result.

## State management

`WorkerViewModel` exposes a single `WorkerUiState` via `StateFlow`:

| Field | Purpose |
|---|---|
| `configured` | Firebase initialization succeeded |
| `screen` | `WorkerScreen`: `Loading`, `SignIn`, `Dashboard`, `Assignments`, `Detail(assignment)`, `Camera(assignment)`, `Result(assignment, inspectionId, photoPath)`, `Scan(assignment)` (compatibility), `ScanEntry`, `Records`, `RecordDetail(record, photoDeleted)`, `Settings`, `About`, `Profile`, `ChangePassword` |
| `assignments` | Active assignments for the signed-in worker |
| `message` | Inline status/error copy for the current screen |
| `showingCachedAssignments` | Assignments came from the Room cache (or legacy Firestore cache) after a failed remote load |
| `isSigningIn` / `isSigningOut` | Loading flags for sign-in and sign-out controls |
| `alert` | `WorkerAlert(title, message)` shown in `CanalGuardAlertDialog` |
| `themeMode` | `CanalGuardThemeMode` (`Light` / `System` / `Dark`), initialized from `ThemePreferences` and applied by `CanalGuardTheme` |
| `profile` | `WorkerProfile?` from `loadProfile` for the Profile screen |
| `isLoadingProfile` / `profileError` | Loading flag and retryable error copy for profile loading |
| `isChangingPassword` / `changePasswordError` | Loading flag and validation/Firebase error copy for the Change password screen |
| `assessment` / `isAssessingResult` / `assessmentError` | Result screen assessment state (`AssessmentResult?`, loading flag, error copy) |
| `resultNote` / `feedbackScore` / `feedbackComment` | Result note dialog and optional 0–10 feedback form state |
| `isSavingResult` / `resultSaveError` | Result Save loading flag and local-save error copy (also surfaced in a `CanalGuardAlertDialog`) |

Actions: `signIn`, `signOut`, `dismissAlert`, `refreshAssignments`, `openAssignment`, `backToAssignments`, `openHome`, `openScanTab`, `openRecords`, `openSettings`, `setThemeMode`, `openAbout`, `openProfile`, `retryProfile`, `openChangePassword`, `backToSettings`, `changePassword`, `startScan`, `completeCapture`, `backToDetail`, `updateResultNote`, `updateFeedbackScore`, `updateFeedbackComment`, `retakeScan`, `saveResult`, `openRecord`, `deleteRecordPhoto`, `saveInvestigation` (legacy `ScanContextScreen` flow); `restoreSession` runs internally when a stored session exists. Sign-in, sign-out, and password change set alerts on completion (including the offline sign-out warning), and `CanalGuardAlertDialog` is rendered from `state.alert`.

- `saveResult` copies the captured JPEG into app-private `filesDir/photos` via `LocalPhotoStore` and stores its `file://` URI in Room `photoPath`; a photo storage failure sets `resultSaveError` and shows a "Could not save result" alert ("Not enough storage — free some space, then save.") staying on Result. A Room insert failure removes any newly copied photo and shows "Could not save result. Try again.".
- `retakeScan` discards the pending cache-dir capture with `LocalPhotoStore.discardPendingCapture` before navigating back to Camera, leaving already stored private photos untouched.
- `openRecord(record)` shows `RecordDetail(record, photoDeleted = false)` immediately, then reads the local Room row by id and, when it has a `photoPath`, updates the record detail with that local URI and `hasPhoto = true`.
- `deleteRecordPhoto(recordId)` deletes the private photo file (only inside `filesDir/photos`), clears Room `photoPath` via `LocalRecordStore.clearPhotoPath`, marks `RecordDetail.photoDeleted = true` with `photoPath = null`, and sets the message "Photo deleted from this device. The scan record is still saved."; the Room row and Firestore record remain intact.

- `setThemeMode` persists the selection through `ThemePreferences` and updates `themeMode`; sign-out leaves the persisted theme untouched.
- `openSettings` triggers `loadProfile` for the Settings profile header when `profile` is null and `isLoadingProfile` is false. `openProfile` / `retryProfile` call `AssignmentRepository.loadProfile`; failures set `profileError` to "Could not load your profile. Try again." and keep the Profile screen with a Try again action.
- `changePassword` validates locally first (current password present, new password at least 12 characters, confirmation matches, new differs from current), then calls `AssignmentRepository.changePassword`. `FirebaseAuthInvalidCredentialsException` maps to "Current password is incorrect." and `FirebaseAuthWeakPasswordException` to "Use a stronger password (at least 12 characters)."; success returns to Settings with a "Password updated" alert.
- Settings sub-screens (`About`, `Profile`, `ChangePassword`) hide the bottom navigation and return via `backToSettings`.

## Related references

- Web repo: `docs/firebase-environments.md`, `docs/field-app-assignments.md` (§10 worker client session/state), `firestore.rules`, `firestore.indexes.json`.
- Android: `docs/PROJECT.MD` §6/§11, `docs/task.md`.

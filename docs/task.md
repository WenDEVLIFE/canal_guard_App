# CanalGuard App — Task Tracker

**Last Updated**: 2026-12-17  
**Status**: Implementation In Progress — theme (light/dark/system with persistence), component library, shared Firebase context, worker-only auth gate, ViewModel state management, worker dashboard Home tab, separate Assigned work tab, assignment list/detail/scan-context flows, the Home/Assigned/Scan/Records/Settings bottom navigation shell, modernized worker UI (12dp control / 16dp card-and-sheet radii, pill-indicator bottom navigation, shared `EmptyState`, shared `AssignmentCard`, polished sign-in card and empty states), the modern Settings menu (profile header card, icon menu rows for Profile, Change password, and About the app, Theme chips, severe Sign out row), the Camera preview & capture screen (CameraX 1.7 `CameraScreen` with CAMERA permission flow, torch toggle, framing overlay, and `ImageCapture` still capture wired between Start scan and `ScanContextScreen`), and the Records list/detail/filters with the offline pending indicator (Firestore-backed `RecordRepository`, day-grouped `RecordsScreen`, `RecordDetailScreen`) are implemented; Room persistence, local photo storage, sync worker, and AI inference remain.

## Overview

This task tracker organizes implementation work across three domains: **UI (Jetpack Compose)**, **Backend (Firebase/Room)**, and **AI Integration (TFLite inference)**. Each domain has independent progress tracking with shared dependencies.

**Current verification**: `.\gradlew.bat :app:assembleDebug --console=plain` passes. On the emulator (Pixel Tablet, persisted offline worker session with cached inspection `loc4-inspection-1` for `loc4-l1`), a fresh install and cold launch restored the cached worker profile and assignments onto the Home dashboard; tapping Records rendered "1 record" + "1 pending" pill + Refresh + "Canal ID or name" search field + From date/To date chips, grouped the pending `loc4-l1` row under "Dec 14, 2026" with the neutral Inconclusive chip and Pending sync label; typing a non-matching query showed "No matching scans" + "Clear filters", Clear restored the row, opening From date launched the native date picker, selecting 2026-12-17 filtered the older record out, and tapping the row opened Record detail (sync pill + "Not yet on the server.", 4:3 "No photo on this device." placeholder, "Assessment not recorded", "No severity assessment recorded.", Detections/Coverage "—" tiles, "No recommendation recorded.", Worker note card with the immutability copy, and caption meta block with timestamp, canal ID, versions, and record ID) with the bottom nav hidden; Back returned to Records and no FATAL exceptions appeared in logcat. Earlier session checks verified the modernized Home dashboard, Assigned work, Scan, Settings, Profile/Change password/About sub-screens, sign-in screen with cleared data, and Light/System/Dark persistence. Real worker sign-in/password change/sign-out and a populated assessment record still need verified credentials/data. See `docs/FIREBASE.md` for the shared Firebase contract.

**CameraScreen build verification**: `.\gradlew.bat :app:assembleDebug --console=plain` passes with CameraX 1.7.0 (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`). `CameraScreen` adds no raw `Text(` calls and no hardcoded hex colours; parameterless `Camera` and `Camera – permission denied` previews cover the camera chrome and permission-denied content. Real camera runtime verification (permission prompt, `PreviewView` preview, torch, still capture, and the unavailable fallback) is still pending because no emulator/device was attached and reaching the camera requires a signed-in worker session with a cached assignment.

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

*Note: `features/scan/CameraScreen.kt` implements CameraX 1.7 preview (`PreviewView` `FILL_CENTER` + `ImageCapture` with `CAPTURE_MODE_MINIMIZE_LATENCY`) and reuses the `CanalGuardCameraModeBanner`, `CanalGuardBackButton`, `CanalGuardTorchToggle`, `CanalGuardFramingHint`, and `CanalGuardShutter` components. `WorkerViewModel.startScan` now opens `WorkerScreen.Camera`; capture saves a temporary JPEG under `cacheDir` and `completeCapture` stores `lastCapturedPhotoPath` and navigates to `WorkerScreen.Scan` (`ScanContextScreen`) with non-error feedback. First camera entry requests CAMERA; denial shows a full-screen explanation with "Open settings" and an `ON_RESUME` recheck; binding failures show a "Camera unavailable" fallback with "Try again"; framing hints/inline hints replace the pill text for 2 s without toast. Real on-device camera verification depends on an assignment/session, and the model pipeline remains pending.*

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

*Note: `features/records/RecordRepository.kt` loads the signed-in worker's own Firestore inspections (`worker_id == uid`) with `Source.DEFAULT` then `Source.CACHE` fallback, tolerantly maps optional nested/top-level assessment fields (severity, status, mode, detections/class_counts, coverage, recommendation, versions, last_error, sync_state), and sorts newest first. `RecordsScreen` groups rows by day, filters by case-insensitive canal ID/name/location/record ID search and inclusive native `DatePickerDialog` From/To date range, and renders distinct loading, empty, filtered-empty, cached/pending ("Offline · N pending" / "N pending"), and error states. `RecordDetailScreen` shows the 4:3 local photo area (placeholder/missing-photo states; `photoPath` stays null until Local Photo Storage populates it), verdict, severity chip, detections/coverage metric tiles, recommendation, note card with immutability copy, sync pill row, and caption meta block. `AssignmentRepository.saveInvestigation` now also writes optional `canal_id`, `canal_name`, and `location_name` on new inspections.*

**Dependencies**: docs/PROJECT.MD §6 Auth model  
**Blocked By**: None  

---

### 5. Result & Assessment Display
- [ ] `ResultScreen` — Show severity, recommendation, action
- [ ] Visual encoding (icons for damage/waste/metal)
- [ ] NPS-style feedback collection form
- [ ] Save to local Room database

*Note: `CanalGuardSeverityChip`, `CanalGuardMetricTile`, and `CanalGuardCoverageBar` are available for the Result screen.*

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
- [ ] Cache assignments offline in Room — current implementation uses Firestore `Source.CACHE` fallback, not Room
- [ ] Handle expired tokens gracefully — `restoreSession` tolerates cached/offline token retrieval, but Firestore 403 refresh-and-retry is not implemented

**Dependencies**: docs/PROJECT.MD §5 Data flow  
**Blocked By**: None  

---

### 3. Record Storage (Room + Firebase Sync)
- [ ] `Records` DAO with UUID primary key
- [ ] Insert assessment into Room immediately (offline-first)
- [ ] `SyncWorker` drains queue of up to 10 records per batch
- [ ] Firestore sync on network availability
- [x] Duplicate inspection ids do not overwrite the existing Firestore inspection (`saveInvestigation` checks existence by inspection id)
- [x] Worker profile read (`AssignmentRepository.loadProfile` → `WorkerProfile`) with `Source.DEFAULT` and `Source.CACHE` fallback for the Profile screen
- [x] Worker password change (`AssignmentRepository.changePassword`: `reauthenticate` with `EmailAuthProvider` then `updatePassword`; 12-character minimum enforced client-side and weak/incorrect-credential errors mapped in `WorkerViewModel`)

*Note: `saveInvestigation` currently writes the inspection directly to Firestore and updates the parent investigation status; the Room store and WorkManager sync queue are still pending.*

**Dependencies**: docs/PROJECT.MD §7 Offline behaviour  
**Blocked By**: None  

---

### 4. Local Photo Storage
- [ ] Save captured JPEGs to app's private files dir
- [ ] URI paths stored in Room records table
- [ ] Photos never leave device (privacy policy)
- [ ] Delete photos locally but keep record intact

**Dependencies**: docs/PROJECT.MD §6 Auth model  
**Blocked By**: None  

---

## 🤖 AI Integration — TFLite Inference Pipeline

### 1. Model Lifecycle State Machine
- [ ] Define states: `idle → loading → ready → scanning → stopping`
- [ ] Single interpreter resident at any time
- [ ] Stop/reload cleanly before switching Damage↔Metal detector
- [ ] Error handling from `loading` and `scanning`

**Dependencies**: docs/PROJECT.MD §8 Model lifecycle  
**Blocked By**: None  

---

### 2. Image Preprocessing & Letterbox
- [ ] BGR → RGB conversion (ColorConverter)
- [ ] Normalize /255 for float range [0, 1]
- [ ] Letterbox to exactly 640×640 with grey padding (bg = 114)
- [ ] One model per detector input: (1, 6, 8400) or (1, 5, 8400)

**Dependencies**: docs/MODEL.md §3 Input Normalization  
**Blocked By**: None  

---

### 3. Detection Inference & NMS
- [ ] Single-threaded LiteRT inference call per photo
- [ ] Decode boxes (cx, cy, w, h) in photo space
- [ ] Apply NMS with IoU threshold = 0.7
- [ ] Return boxes only when confidence exceeds model threshold

**Dependencies**: docs/PROJECT.MD §5 Data flow  
**Blocked By**: None  

---

### 4. Assessment Rules (Kotlin Port)
- [ ] Port Python `condition_assessment.py` to Kotlin
- [ ] Match severity text verbatim with Python engine
- [ ] Generate recommendation based on detection count and type
- [ ] Output: status, severity, action strings

**Dependencies**: docs/PROJECT.MD §4 Module map  
**Blocked By**: None  

---

## 🔗 Shared Cross-Module Tasks

### 1. Manifest & Permissions
- [x] Declare CAMERA permission in `AndroidManifest.xml` (CAMERA + INTERNET, with `android.hardware.camera.any` declared non-required)
- [x] Request permission on first camera access (no launch-time permission requests; asked when `CameraScreen` first opens)
- [x] Handle grant/deny states gracefully (full-screen "Camera access needed" explanation + "Open settings", with `ON_RESUME` permission recheck)
- [ ] Exclude TFLite files from Git (`.gitignore` currently has no TFLite/model asset rule)

**Dependencies**: All UI and AI tasks  
**Blocked By**: None  

---

### 2. Error Recovery & Offline Handling
- [x] Catch Firebase auth exceptions at sign-in — `WorkerViewModel` handles `WorkerAccessException` (wrong role, missing profile, disabled worker) and generic sign-in failures with user-facing messages
- [ ] Show "Connect once to sign in" on offline launch — generic sign-in error copy is used; no offline-specific banner
- [ ] Handle token expiry gracefully (scans still save, sync defers) — offline session restore exists, but scan/sync deferral awaits Room + SyncWorker
- [x] Surface direct investigation-save failures with a retry message and preserve the generated inspection ID (`WorkerViewModel.saveInvestigation`)
- [ ] Report background sync failures without blocking app — requires the SyncWorker queue (not yet implemented)

**Dependencies**: Backend tasks  
**Blocked By**: None  

---

### 3. Build Configuration & Testing
- [x] Set `minSdk 26` in build.gradle.kts
- [ ] Set `compileSdk 35` (and `targetSdk`) in build.gradle.kts — project currently uses 37 while `docs/PROJECT.MD` specifies 35
- [x] Disable release optimization for debugging (`release { optimization { enable = false } }`)
- [ ] Unit tests: permission flow, letterbox conversion, NMS logic (only the template test exists)
- [ ] Integration test: camera capture → inference → assessment

**Dependencies**: UI and AI tasks  
**Blocked By**: None  

---

## Next Steps (Priority Order)

1. **Verify camera runtime on device** — exercise the permission prompt/denial, preview, torch, still capture, and unavailable fallback on a signed-in session with a cached assignment
2. **Export TFLite int8** — run the `Skill-TFLite-Export` skill first; bundle model assets and exclude them from Git
3. **Port assessment rules** — Kotlin must match the Python engine verbatim
4. **Implement inference pipeline** — lifecycle → letterbox → detection → NMS
5. **Build Result screen** — wire severity/metric/coverage components and the note sheet (Records list/detail already read Firestore inspections; local photo paths await Room)
6. **Build Room database and SyncWorker** — offline-first record storage, sync queue, local photo storage (populate `ScanRecord.photoPath`), and deletion policy
7. **Finish auth polish** — offline "Connect once to sign in" copy, token-expiry/403 refresh-and-retry handling for Firestore reads, and optional WorkManager retry for offline sign-out reporting
8. **Align SDK configuration and add tests** — reconcile `compileSdk`/`targetSdk` with the spec, and add unit/integration coverage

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

*Updated on 2026-12-17 to reflect the worker dashboard Home tab, separate Assigned work tab, modernized worker UI (shape tokens, bottom-nav pill indicator, EmptyState, shared AssignmentCard, Dashboard/Assigned/Detail/Scan/Records/Sign-in polish), shared Firebase context, worker-only auth/session gate, ViewModel state management, the CameraX 1.7 Camera preview & capture screen wired between Start scan and Scan context (build/preview verified; on-device runtime verification pending), the Records list/detail with canal search, From/To date filters, day grouping, and offline pending sync indicator (build/emulator verified against a cached pending inspection), and remaining Room/local photo storage/sync/inference work.*

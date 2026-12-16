# CanalGuard App — Task Tracker

**Last Updated**: 2026-12-16  
**Status**: Implementation In Progress — theme, component library, shared Firebase context, worker-only auth gate, ViewModel state management, and assignment list/detail/scan-context flows are implemented; camera, records, Room sync, and AI inference remain.

## Overview

This task tracker organizes implementation work across three domains: **UI (Jetpack Compose)**, **Backend (Firebase/Room)**, and **AI Integration (TFLite inference)**. Each domain has independent progress tracking with shared dependencies.

**Current verification**: `.\gradlew.bat :app:assembleDebug --console=plain` passes. On the emulator, a cold start with cleared app data shows the Sign in screen (no Firebase configuration warning) and a cold start with a persisted session restores the cached assignments offline; real worker sign-in/sign-out still needs a worker account. See `docs/FIREBASE.md` for the shared Firebase contract.

---

## 📱 UI — Jetpack Compose Implementation

### 1. Core Theme & Typography
- [x] Implement `Material3` theme tokens in `Theme.kt`
- [x] Define color scheme: danger (damage), warning (waste), neutral (metal/other)
- [x] Set typography scale with proper weight hierarchy
- [x] Add spacing, radius, and shape tokens in `ui/theme/Tokens.kt` and wire shapes into the theme
- [x] Document the type scale and Material 3 mapping in `docs/TYPOGRAHY.MD`

**Dependencies**: None  
**Blocked By**: None  

---

### 2. UI Component Library
- [x] Build reusable components in `ui/components/`: logo, text fields, buttons, top app bar, severity chip, metric tile, coverage bar, mode segmented control, sync pill, filter chip, camera controls, note/record rows, and card
- [x] Document the component catalog in `docs/COMPONENTS.md`

**Dependencies**: Core Theme & Typography  
**Blocked By**: None  

---

### 3. Camera Preview & Capture Screen
- [ ] Implement `CameraScreen` with ImageCapture stills
- [ ] Permission dialog for CAMERA permission request
- [ ] Framing overlay (optional, for worker guidance)
- [ ] Photo capture button with success state feedback

*Note: camera control primitives (`CanalGuardShutter`, `CanalGuardTorchToggle`, `CanalGuardFramingHint`, `CanalGuardCameraModeBanner`) exist in the component library, but the screen and CameraX integration are not implemented yet.*

**Dependencies**: docs/PROJECT.MD §8 Model lifecycle  
**Blocked By**: None  

---

### 4. Assignment & Records List Screens
- [x] `AssignmentListScreen` — LazyColumn of investigation cards
- [x] `AssignmentDetailScreen` — assignment and location snapshot details with Start scan action
- [ ] `RecordDetailScreen` — Photo + assessment view
- [ ] Search/filter UI (canal ID, date range)
- [ ] Offline indicator ("N pending records")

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
- [x] Shared hosted test Firebase context documented (`canalguard-83330`, package `com.wendev.canalguard`, `app/google-services.json` gitignored) in `docs/FIREBASE.md` — same project as the web admin dashboard
- [x] Worker-only profile/claim/`enabled` gate aligned with the web admin provisioning contract (`AssignmentRepository.ensureWorkerAccess`; admins, missing profiles, and disabled workers rejected; sign-in signs out on failure)
- [x] `WorkerViewModel` StateFlow state management (`WorkerUiState`, `WorkerScreen`, `WorkerAlert`, `collectAsStateWithLifecycle`)
- [x] Sign-in loading state (`isSigningIn`) and disabled form/button handling
- [x] Sign-out loading state (`isSigningOut`) with disabled controls
- [x] Success/failure alerts after login and logout rendered through `CanalGuardAlertDialog`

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
- [ ] Handle expired tokens gracefully

**Dependencies**: docs/PROJECT.MD §5 Data flow  
**Blocked By**: None  

---

### 3. Record Storage (Room + Firebase Sync)
- [ ] `Records` DAO with UUID primary key
- [ ] Insert assessment into Room immediately (offline-first)
- [ ] `SyncWorker` drains queue of up to 10 records per batch
- [ ] Firestore sync on network availability
- [x] Duplicate inspection ids do not overwrite the existing Firestore inspection (`saveInvestigation` checks existence by inspection id)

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
- [ ] Declare CAMERA permission in `AndroidManifest.xml` (currently only INTERNET is declared)
- [ ] Request permission on first camera access
- [ ] Handle grant/deny states gracefully
- [ ] Exclude TFLite files from Git (`.gitignore` currently has no TFLite/model asset rule)

**Dependencies**: All UI and AI tasks  
**Blocked By**: None  

---

### 2. Error Recovery & Offline Handling
- [x] Catch Firebase auth exceptions at sign-in — `WorkerViewModel` handles `WorkerAccessException` (wrong role, missing profile, disabled worker) and generic sign-in failures with user-facing messages
- [ ] Show "Connect once to sign in" on offline launch — generic sign-in error copy is used; no offline-specific banner
- [ ] Handle token expiry gracefully (scans still save, sync defers)
- [ ] Report sync failure without blocking app — current investigation-save catch shows a retry message, but no sync queue exists yet

**Dependencies**: Backend tasks  
**Blocked By**: None  

---

### 3. Build Configuration & Testing
- [ ] Set `compileSdk 35`, `minSdk 26` in build.gradle.kts — `minSdk 26` is set, but the project currently uses `compileSdk`/`targetSdk` 37 while `docs/PROJECT.MD` specifies 35
- [x] Disable release optimization for debugging (`release { optimization { enable = false } }`)
- [ ] Unit tests: permission flow, letterbox conversion, NMS logic (only the template test exists)
- [ ] Integration test: camera capture → inference → assessment

**Dependencies**: UI and AI tasks  
**Blocked By**: None  

---

## Next Steps (Priority Order)

1. **Implement CameraScreen** — CameraX preview + still capture using the existing camera component primitives
2. **Export TFLite int8** — run the `Skill-TFLite-Export` skill first; bundle model assets and exclude them from Git
3. **Port assessment rules** — Kotlin must match the Python engine verbatim
4. **Implement inference pipeline** — lifecycle → letterbox → detection → NMS
5. **Build Result and Records screens** — wire severity/metric/coverage components, notes, and local record detail
6. **Build Room database and SyncWorker** — offline-first record storage, sync queue, photo storage, and deletion policy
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

*Updated on 2026-12-16 to reflect the shared Firebase context, worker-only auth/session gate, ViewModel state management, and remaining camera/records/Room/inference work.*

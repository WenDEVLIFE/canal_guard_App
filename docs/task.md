# CanalGuard App — Task Tracker

**Last Updated**: 2026-12-15  
**Status**: Planning Phase → UI Implementation Required

## Overview

This task tracker organizes implementation work across three domains: **UI (Jetpack Compose)**, **Backend (Firebase/Room)**, and **AI Integration (TFLite inference)**. Each domain has independent progress tracking with shared dependencies.

---

## 📱 UI — Jetpack Compose Implementation

### 1. Core Theme & Typography
- [ ] Implement `Material3` theme tokens in `Theme.kt`
- [ ] Define color scheme: danger (damage), warning (waste), neutral (metal/other)
- [ ] Set typography scale with proper weight hierarchy

**Dependencies**: None  
**Blocked By**: None  

---

### 2. Camera Preview & Capture Screen
- [ ] Implement `CameraScreen` with ImageCapture stills
- [ ] Permission dialog for CAMERA permission request
- [ ] Framing overlay (optional, for worker guidance)
- [ ] Photo capture button with success state feedback

**Dependencies**: Docs/PROJECT.MD §8 Model lifecycle  
**Blocked By**: None  

---

### 3. Assignment & Records List Screens
- [ ] `AssignmentsScreen` — LazyColumn of investigation cards
- [ ] `RecordDetailScreen` — Photo + assessment view
- [ ] Search/filter UI (canal ID, date range)
- [ ] Offline indicator ("N pending records")

**Dependencies**: docs/PROJECT.MD §6 Auth model  
**Blocked By**: None  

---

### 4. Result & Assessment Display
- [ ] `ResultScreen` — Show severity, recommendation, action
- [ ] Visual encoding (icons for damage/waste/metal)
- [ ] NPS-style feedback collection form
- [ ] Save to local Room database

**Dependencies**: docs/PROJECT.MD §5 Data flow  
**Blocked By**: None  

---

## 🔧 Backend — Firebase + Room Implementation

### 1. Auth & Role Gate
- [ ] Firebase Auth integration (email/password)
- [ ] Custom role claim validation on sign-in
- [ ] `RoleGate` intercepts all navigation before app renders
- [ ] Sign-out via WorkManager with network retry

**Dependencies**: docs/PROJECT.MD §6 Auth model  
**Blocked By**: None  

---

### 2. Assignment Repository (Firestore)
- [ ] Query active investigations by worker_id
- [ ] Load assigned locations per scan session
- [ ] Cache assignments offline in Room
- [ ] Handle expired tokens gracefully

**Dependencies**: docs/PROJECT.MD §5 Data flow  
**Blocked By**: None  

---

### 3. Record Storage (Room + Firebase Sync)
- [ ] `Records` DAO with UUID primary key
- [ ] Insert assessment into Room immediately (offline-first)
- [ ] `SyncWorker` drains queue of up to 10 records per batch
- [ ] Firestore sync on network availability
- [ ] Handle duplicates (idempotent writes)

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
- [ ] Declare CAMERA permission in `AndroidManifest.xml`
- [ ] Request permission on first camera access
- [ ] Handle grant/deny states gracefully
- [ ] Exclude TFLite files from Git (`.gitignore`)

**Dependencies**: All UI and AI tasks  
**Blocked By**: None  

---

### 2. Error Recovery & Offline Handling
- [ ] Catch Firebase auth exceptions at sign-in
- [ ] Show "Connect once to sign in" on offline launch
- [ ] Handle token expiry gracefully (scans still save, sync defers)
- [ ] Report sync failure without blocking app

**Dependencies**: Backend tasks  
**Blocked By**: None  

---

### 3. Build Configuration & Testing
- [ ] Set `compileSdk 35`, `minSdk 26` in build.gradle.kts
- [ ] Disable release optimization for debugging
- [ ] Unit tests: permission flow, letterbox conversion, NMS logic
- [ ] Integration test: camera capture → inference → assessment

**Dependencies**: UI and AI tasks  
**Blocked By**: None  

---

## Next Steps (Priority Order)

1. **Start with UI theme** — establish color/typography foundation
2. **Implement CameraScreen** — get preview + capture working
3. **Set up Firebase Auth** — worker can sign in before model runs
4. **Port assessment rules** — Kotlin must match Python engine verbatim
5. **Export TFLite int8** — run `Skill-TFLite-Export` skill first
6. **Implement inference pipeline** — integrate letterbox → detection → NMS
7. **Build Room database** — persist records offline-first
8. **Wire Firebase sync** — batch queue drain on network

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

*Generated by CanalGuard AI Orchestrator on 2026-12-15*  
*Next sync: Review gate completion → Skill resolution check*

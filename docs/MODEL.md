# ML Models — CanalGuard AI

**Created**: 2026-12-15  
**Purpose**: Model export specifications, quantization rules, input shapes

## Overview

Two independent detectors, two separate weight sets, one model per detector session. The app uses **one model at a time**.

| Detector | Input Shape (all models) | Verified Output Shape | Bundled Assets |
|----------|--------------------------|-----------------------|----------------|
| Damage | `(1, 640, 640, 3)` float32 | `(1, 6, 8400)` float32 | `damage_dynamic_int8.tflite` (default), `damage_float32.tflite` |
| Waste | `(1, 640, 640, 3)` float32 | `(1, 5, 8400)` float32 | `waste_dynamic_int8.tflite` (default), `waste_float32.tflite` |

> **Implementation note:** Shapes above were verified from the four bundled assets under
> `app/src/main/assets/`. Every model takes NHWC float32 RGB input normalized to
> `[0, 1]` with no quantization (`quantization=(0.0, 0)`). `damage_*` emits 6 output
> channels per anchor and `waste_*` emits 5, across 8,400 anchors. The earlier combined
> Damage/Waste + Metal/Other table was legacy export context and no longer describes the
> shipped models. The contract is encoded in `inference/DetectorTensorContract.kt`.

## Model Export Rules

### Quantization Policy

**NEVER** ship `*_full_integer_quant.tflite`  
**ALWAYS** prefer `_dynamic_int8.tflite`

| File Pattern | Status | Reason |
|--------------|--------|--------|
| `*_full_integer_quant.tflite` | ❌ Forbidden | Too large, rigid at runtime |
| `*_dynamic_int8.tflite` | ✅ Preferred | Default bundled precision (`ModelPrecision.DynamicInt8`) |
| `*_float32.tflite` | ⚠️ Dev/fallback only | Explicit dev variant (`ModelPrecision.Float32`), not the default |

### Input Normalization

1. BGR → RGB conversion via `ColorConverter`
   (`bgrToRgb` swaps tightly packed byte triples or ARGB_8888 int red/blue channels
   while preserving alpha)
2. Letterbox to exactly 640×640 with grey padding (bg = 114, opaque `0xFF727272`)
   via `Letterbox` — aspect-preserving centered bilinear resize; transform metadata
   (`scale`, `padX`, `padY`, resized and source dimensions) is preserved for mapping
   detector boxes back to photo space
3. Normalize /255 to `[0, 1]` via `ImagePreprocessor.normalizeToRgbFloat` — emits
   row-major NHWC RGB floats for the `(1, 640, 640, 3)` input tensor. `preprocess`
   composes all three steps for `ArgbImage` (pure Kotlin) or an Android `Bitmap`
   (thin `getPixels` adapter; no scaling in the bitmap path)

```kotlin
// app/src/main/java/com/wendev/canalguard/inference/ImagePreprocessor.kt
val preprocessed = ImagePreprocessor.preprocess(
    bitmap = capturedBitmap,
    channelOrder = PixelChannelOrder.Bgr, // BGR→RGB applied before normalization
)
// preprocessed.input: NHWC RGB floats in [0, 1], 1,228,800 elements
// preprocessed.scale / padX / padY / sourceWidth / sourceHeight map boxes back
```

### Output Format

- Model input (all models): `(1, 640, 640, 3)` float32, NHWC RGB in `[0, 1]`
  (`1,228,800` elements; `DetectorTensorContract.inputShape` / `INPUT_ELEMENT_COUNT`)
- Model output: `(1, C, 8400)` float32 where `C = 6` for `damage_*` and `C = 5` for
  `waste_*` (`DetectorTensorContract.outputChannels` / `outputShape` /
  `outputElementCount`); 8,400 anchors in channel-major layout
  (`flat index = channel * 8400 + anchor`)
- Verified output channel layout:
  - channels `0..3` = box `(cx, cy, w, h)` in letterboxed 640×640 pixel space
  - channels `4..C-1` = per-class confidence scores already in `[0, 1]` (post-sigmoid;
    Damage has 2 class scores, Waste has 1); decoding uses the highest-scoring class per
    anchor
- Detection decoding (`inference/DetectionDecoder.kt`): keep anchors only when confidence
  is strictly greater than the threshold (`confidence > threshold`, default `0.25f`,
  configurable) and the box values are finite with positive width/height; map to source
  photo space with `(cx - padX) / scale`, `(cy - padY) / scale`, `w / scale`, `h / scale`
  and clamp edges to `[0, sourceWidth] × [0, sourceHeight]` (boxes fully outside or
  collapsed are dropped)
- NMS (`inference/Nms.kt`): greedy per-class NMS with IoU threshold `0.7` (suppress when
  a kept same-class box has `iou > 0.7`, strict); ordered by confidence descending with
  a deterministic class-ID tie-break
- Inference (`inference/DetectorInference.kt`): one single-threaded `runInference` call
  per photo inside a single `ModelLifecycle.scan`, reusing the resident interpreter
- Assessment pipeline (`assessment/`, Kotlin port of the Python engine; live Result wiring via `ResultViewModel`/`AssessmentResultMapper` done, including 2dp severity box overlays via `DetectionOverlayMapper`/`ResultScreen`):
  - `ConditionAssessment` (`assessment/ConditionAssessment.kt`) ports `condition_assessment.py` verbatim: label normalization (`trim` → lowercase → `-`/space to `_`), `DAMAGE_LABELS`/`WASTE_LABELS` mappings, inclusive engine confidence filtering `confidence >= threshold` (default `0.25`, unlike the decoder's strict `>`), confidence statistics, exact status/message/recommendation/action/disclaimer strings, and `combineAssessments` (unverified damage still counts as detected, pending-mode recommendations, routine-monitoring de-duplication)
  - `SeverityClassifier` (`assessment/SeverityClassifier.kt`) ports `severity.py`: provisional bands `minor` `< 0.15`, `moderate` `<= 0.40`, `severe` above, with a `0.07` uncertainty margin (`lower = max(0, ratio - 0.07)`, `upper = ratio + 0.07`, upper unclamped); both bounds in the same band return it, otherwise `"inconclusive"`; zero coverage returns `severity = null` with reason `"no_coverage"`; invalid ratios (non-finite, negative, `> 1.0 + 1e-9`) are rejected; `assess` attaches no severity when `totalDetections == 0` or coverage is malformed
  - `CoverageCalculator` (`assessment/CoverageCalculator.kt`) ports `coverage.py`: clip/round boxes to the frame, rasterize into one label buffer stamped in ascending `classId` order so the higher class ID owns shared pixels, per-class pixel/ratio/percentage/confidence stats ordered by ascending `classId`
  - `DetectionAssessment` (`assessment/DetectionAssessment.kt`) bridges inference `Detection`s: Damage classId `0`/`1` → `damage_0`/`damage_1` → `crack`/`spalling`; Waste classId `0` → `floater` → `floating_debris`; unknown IDs (`damage_X`/`waste_X`) are not on the subject allowlist and are blocked before coverage/assessment (all-blocked raw detections throw `NonTargetSubjectException`)

## AI subject safety guard

CanalGuard AI only assesses canal structures, waste, and canal surfaces. Faces, people,
and animals are never assessed or saved.

- **Allowed targets**: canal structures (crack, spalling, unclassified damage),
  waste/vegetation/floating debris, and canal surfaces. The detection-class allowlist is
  `AiSubjectPolicy.isAllowedDetectionClass(model, label)`: labels are normalized
  (`trim` → lowercase → `-`/space to `_`) and must be keys of
  `ConditionAssessment.DAMAGE_LABELS` (Damage) or `ConditionAssessment.WASTE_LABELS`
  (Waste). The bundled models emit only allowed class IDs today; the allowlist is
  defense-in-depth for future or unknown classes.
- **Blocked subjects**: faces/people (`face_or_person` tokens such as `face`, `person`,
  `people`, `human`, `child`, `man`, `woman`, `selfie`, …) and animals (`animal` tokens
  such as `animal`, `dog`, `cat`, `bird`, `wildlife`, `mammal`, `pet`, `fish`, `insect`,
  …), matched on whole-word tokens so neutral labels like `Management`, `Canal wall`,
  or `Floating debris` are not blocked. `Body of water` is treated as a neutral scene
  label.
- **Image-level guard**: `security/MlKitScanSubjectGuard` (interface `ScanSubjectGuard`,
  result `ScanSubjectResult`) runs entirely on-device with bundled offline ML Kit
  models — `com.google.mlkit:face-detection:16.1.7` (fast performance mode, no
  landmarks/contours/classification) rejects any photo with a detected face as
  `face_or_person`, and `com.google.mlkit:image-labeling:17.0.9` (confidence threshold
  `0.6f`) maps label text through `AiSubjectPolicy.blockedLabelReasons`. The guard only
  decides allow/block: no face recognition, identity matching, face templates, biometric
  storage, or upload; no network is used; the guard stores no photos. Missing or
  unreadable photos return `Unavailable("missing_photo")` / `Unavailable("unreadable_photo")`,
  and other verification failures return `Unavailable("verification_failed")` (fail
  closed).
- **Result flow**: `ResultViewModel` runs the guard on init when a captured photo path is
  present. While checking, `ResultScreen` shows the "Assessing…" card and disables Save.
  Blocked photos set `assessmentError` to the refusal copy ("This photo is not a canal
  structure or waste subject. Faces, people, and animals are not scanned. Retake the
  photo."); unavailable checks set "Could not verify this photo. Retake the photo and try
  again." Both render the severe error card with "Retake photo" and keep Save disabled,
  so blocked or unverified photos cannot be saved.
- **Live assessment pipeline (2026-12-18)**: `AppContainer` owns one
  `ModelLifecycle(LiteRTModelLoader(appContext))` and `DetectorInference(modelLifecycle)`.
  After the guard allows a photo, `ResultViewModel` decodes a sampled JPEG (max side
  ~1024 px on IO), runs `ImagePreprocessor.preprocess(bitmap, PixelChannelOrder.Rgb)` on
  Default, calls `DetectorInference.detect(InferenceModel, preprocessed)` for the selected
  mode's model (`DetectionMode.Damage` → `InferenceModel.Damage`, `Waste` → `Waste`),
  runs `DetectionAssessment.assess` on Default, and maps the result through
  `AssessmentResultMapper.toUiResult` into the populated `AssessmentResult` (status,
  severity level, verdict, detections, coverage ratio, verbatim recommendation/actions,
  categories, mode, and schema/model/app versions) shown by `ResultScreen`. On the same
  Default pass, `DetectionOverlayMapper.toOverlays` applies the same target-class allowlist
  and converts source-photo pixel boxes to clamped 0..1 `DetectionOverlay`s held in
  `ResultUiState.boxes`; the shared `DetectionBoxOverlay` draws them over the photo in a
  clipped `Canvas(Modifier.matchParentSize())` as 2dp severity-colour strokes with a 4dp
  `surface` halo, mapped through `ContentScale.Crop` (no labels, no confidence numbers).
  On Save the boxes are encoded by `DetectionOverlayCodec` into Room
  `scan_records.detectionBoxes` (schema v3, `MIGRATION_2_3`) and redrawn on Record detail
  after Save/restart; they remain local-only and are never uploaded or synced to Firestore. Home's and
  the Scan entry page's `CanalGuardModeSegmentedControl` select Damage/Waste (session-only,
  shared through `AppViewModel.selectedMode` and carried through `WorkerScreen.Camera`/
  `Result`; `CameraScreen` shows the matching banner). A
  `NonTargetSubjectException` maps to the refusal error; `ModelLifecycleException` maps
  to "Scanner unavailable — contact your supervisor."; missing/unreadable photos and
  other failures map to "Scan did not complete — retake". Every failure clears
  `isAssessing`, clears `assessment` and `boxes`, sets `assessmentError`, and keeps Save
  disabled. Coverage display uses `CoverageFormat` so small nonzero coverage renders
  `<0.1%` or one decimal below 10% instead of rounding to `0%`. Saving a Result upserts
  the Room `scan_records` row and then calls `AssignmentRepository.syncLocalRecord(finalRecord)`
  best-effort, so the direct Firestore `inspections/{id}` write carries the full assessment
  map (`severity` lowercase, `status`, `recommendation`, `detections`, `coverage_ratio`),
  `mode` (lowercase), feedback, schema/model/app versions, and `has_photo` for both Damage
  and Waste; normalized detection boxes are persisted only in local Room
  (`scan_records.detectionBoxes`) and neither boxes (raw or normalized), photo paths/URIs,
  nor photo bytes are ever persisted to Firestore. `RecordRepository.loadRecords()` merges Room `scan_records` with Firestore
  `inspections`, so saved/pending/failed/offline local records (including local photo paths)
  appear alongside remote records.
- **Output-class allowlist**: `DetectionAssessment.assess` maps every raw detection via
  `modelClassName`, keeps only classes allowed by `AiSubjectPolicy.isAllowedDetectionClass`,
  and reports `blockedDetections` / `blockedClasses` on `DetectionAssessmentResult`. If
  raw detections are non-empty and all are blocked, it throws
  `NonTargetSubjectException(blockedClasses)` and never runs the engine. Mixed results
  assess allowed detections only; blocked boxes never enter coverage, counts,
  recommendations, or boxes. Empty raw detections still yield the normal
  `NO_DAMAGE_DETECTED` / `NO_WASTE_DETECTED` status.

## File Locations

| Location | Purpose |
|----------|---------|
| `models/damage_detector.torchscript.pt` | Training checkpoint (PyTorch) |
| `app/src/main/assets/damage_dynamic_int8.tflite` | Bundled Damage model, preferred default (dynamic int8) |
| `app/src/main/assets/damage_float32.tflite` | Bundled Damage float32 dev/fallback variant |
| `app/src/main/assets/waste_dynamic_int8.tflite` | Bundled Waste model, preferred default (dynamic int8) |
| `app/src/main/assets/waste_float32.tflite` | Bundled Waste float32 dev/fallback variant |
| `src/models/damage_detector.py` | Python detector class for training |
| `app/src/main/java/com/wendev/canalguard/inference/ModelAssets.kt` | Asset filename contract (`ModelPrecision.DynamicInt8` default, `Float32` dev) |
| `app/src/main/java/com/wendev/canalguard/inference/LiteRTModelLoader.kt` | LiteRT loader (`org.tensorflow.lite.Interpreter`, direct `ByteBuffer`, `setNumThreads(1)`); `LiteRTModelInterpreter` implements `DetectorModelInterpreter.runInference` with reusable direct native-order input/output buffers |
| `app/src/main/java/com/wendev/canalguard/inference/ModelLifecycle.kt` | Single-resident model lifecycle state machine |
| `app/src/main/java/com/wendev/canalguard/inference/ColorConverter.kt` | BGR↔RGB byte-triple and ARGB int channel swap |
| `app/src/main/java/com/wendev/canalguard/inference/Letterbox.kt` | Pure-Kotlin letterbox (`ArgbImage`, `LetterboxResult`, `Letterbox`) |
| `app/src/main/java/com/wendev/canalguard/inference/ImagePreprocessor.kt` | `/255` NHWC RGB normalization, `Bitmap` adapter, transform metadata |
| `app/src/main/java/com/wendev/canalguard/inference/DetectorTensorContract.kt` | Verified input/output tensor shapes and element counts for Damage/Waste |
| `app/src/main/java/com/wendev/canalguard/inference/Detection.kt` | Decoded box in source-photo pixel coordinates `(cx, cy, width, height, confidence, classId)` |
| `app/src/main/java/com/wendev/canalguard/inference/DetectionDecoder.kt` | Channel-major output decoding, strict confidence threshold, letterbox undo and source clamping |
| `app/src/main/java/com/wendev/canalguard/inference/Nms.kt` | Greedy per-class NMS (IoU `0.7`, strict) and edge-based IoU |
| `app/src/main/java/com/wendev/canalguard/inference/DetectorInference.kt` | `DetectorModelInterpreter` runtime interface and single-run detect orchestrator through `ModelLifecycle` |
| `app/src/main/java/com/wendev/canalguard/assessment/AssessmentModels.kt` | Assessment, combined, severity and coverage result models (`AssessmentStatus`, `MaintenanceAction`, `AssessmentMode`, `ConditionAssessmentResult`, `CombinedAssessmentResult`, `SeverityDetail`, `CoverageResult`) |
| `app/src/main/java/com/wendev/canalguard/assessment/ConditionAssessment.kt` | Verbatim Kotlin port of `condition_assessment.py` |
| `app/src/main/java/com/wendev/canalguard/assessment/SeverityClassifier.kt` | Verbatim Kotlin port of `severity.py` |
| `app/src/main/java/com/wendev/canalguard/assessment/CoverageCalculator.kt` | Verbatim Kotlin port of `coverage.py` |
| `app/src/main/java/com/wendev/canalguard/assessment/DetectionAssessment.kt` | Inference `Detection` → coverage + assessment bridge with subject allowlist |
| `app/src/main/java/com/wendev/canalguard/security/AiSubjectPolicy.kt` | Pure-Kotlin blocked subject label policy and detection-class allowlist |
| `app/src/main/java/com/wendev/canalguard/security/ScanSubjectGuard.kt` | On-device photo subject guard interface and result model |
| `app/src/main/java/com/wendev/canalguard/security/MlKitScanSubjectGuard.kt` | Bundled ML Kit face detection + image labeling subject guard |
| `app/src/main/java/com/wendev/canalguard/di/AppContainer.kt` | Composition root; owns the single `ModelLifecycle` + `DetectorInference` and subject guard |
| `app/src/main/java/com/wendev/canalguard/features/result/AssessmentResultMapper.kt` | Pure mapper from `DetectionAssessmentResult` to UI `AssessmentResult` |
| `app/src/main/java/com/wendev/canalguard/features/result/DetectionOverlayMapper.kt` | Pure mapper from allowed inference `Detection`s to normalized `DetectionOverlay`s |
| `app/src/main/java/com/wendev/canalguard/features/result/DetectionOverlayCodec.kt` | Local-only compact text encode/decode for normalized boxes persisted in Room `scan_records.detectionBoxes` |
| `app/src/main/java/com/wendev/canalguard/features/result/DetectionBoxOverlay.kt` | Shared Canvas overlay drawing normalized boxes with severity stroke + surface halo for Result and Record detail |
| `app/src/main/java/com/wendev/canalguard/features/result/CoverageFormat.kt` | Shared coverage percentage display and TalkBack formatting (`<0.1%`, one decimal under 10%, whole percent above) |
| `app/src/main/java/com/wendev/canalguard/features/result/ResultViewModel.kt` | Runs guard → sampled decode → preprocess → detect → map UI result + overlays → assess for live Results; passes boxes to SaveResultRequest |

> **Implementation note (2026-12-18):** live Result wiring is complete:
> `AppContainer` owns `ModelLifecycle(LiteRTModelLoader)` + `DetectorInference`;
> `ResultViewModel` runs subject guard → sampled JPEG decode → `ImagePreprocessor` (RGB)
> → `DetectorInference.detect(InferenceModel)` → `DetectionOverlayMapper` →
> `DetectionAssessment.assess` → `AssessmentResultMapper` → `ResultScreen`. Home's
> `CanalGuardModeSegmentedControl` selects Damage/Waste (session-only) and carries it
> through `WorkerScreen.Camera`/`Result`. Model lifecycle failures show "Scanner unavailable
> — contact your supervisor." and generic failures show "Scan did not complete — retake",
> both disabling Save. Detection boxes are drawn over the Result and Record detail photos
> by the shared `DetectionBoxOverlay` as 2dp severity-colour strokes with a 4dp `surface`
> halo from normalized `DetectionOverlay`s (no labels/confidence numbers). Boxes are
> persisted locally in Room `scan_records.detectionBoxes` (DB v3, `MIGRATION_2_3`) via
> `DetectionOverlayCodec` and never uploaded/synced to Firestore. Small nonzero coverage is
> formatted precisely via `CoverageFormat`. `AssessmentResultMapperTest`
> (9), `CoverageFormatTest` (5), and `DetectionOverlayMapperTest` (9) cover the pure
> mappers/formatters (209 JVM tests total).

## Testing Verification

```bash
# Verify determinism across runs
python src/evaluation/test_export.py --model damage_detector.pt --check-sha
# Expected: sha256 matches first and last export (seed, no parallel ops)

# Test TFLite input shape
python src/evaluation/test_tflite_input.py --tflite output/damage_int8.tflite --shape "1 6 8400"
```

## Safety Notes

- No cloud inference — all processing on-device
- Model assets currently live under `app/src/main/assets/`; they are not yet excluded by `.gitignore`
- Export scripts: `export_model_tflite.py` in `src/evaluation/`

<!-- /gentle-ai:MODEL.md -->

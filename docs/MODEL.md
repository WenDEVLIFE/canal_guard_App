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
- Assessment pipeline (`assessment/`, Kotlin port of the Python engine; live Result wiring and 2dp box overlays still pending):
  - `ConditionAssessment` (`assessment/ConditionAssessment.kt`) ports `condition_assessment.py` verbatim: label normalization (`trim` → lowercase → `-`/space to `_`), `DAMAGE_LABELS`/`WASTE_LABELS` mappings, inclusive engine confidence filtering `confidence >= threshold` (default `0.25`, unlike the decoder's strict `>`), confidence statistics, exact status/message/recommendation/action/disclaimer strings, and `combineAssessments` (unverified damage still counts as detected, pending-mode recommendations, routine-monitoring de-duplication)
  - `SeverityClassifier` (`assessment/SeverityClassifier.kt`) ports `severity.py`: provisional bands `minor` `< 0.15`, `moderate` `<= 0.40`, `severe` above, with a `0.07` uncertainty margin (`lower = max(0, ratio - 0.07)`, `upper = ratio + 0.07`, upper unclamped); both bounds in the same band return it, otherwise `"inconclusive"`; zero coverage returns `severity = null` with reason `"no_coverage"`; invalid ratios (non-finite, negative, `> 1.0 + 1e-9`) are rejected; `assess` attaches no severity when `totalDetections == 0` or coverage is malformed
  - `CoverageCalculator` (`assessment/CoverageCalculator.kt`) ports `coverage.py`: clip/round boxes to the frame, rasterize into one label buffer stamped in ascending `classId` order so the higher class ID owns shared pixels, per-class pixel/ratio/percentage/confidence stats ordered by ascending `classId`
  - `DetectionAssessment` (`assessment/DetectionAssessment.kt`) bridges inference `Detection`s: Damage classId `0`/`1` → `damage_0`/`damage_1` → `crack`/`spalling`; Waste classId `0` → `floater` → `floating_debris`; unknown IDs fall through as `damage_X`/`waste_X` → `UNRECOGNIZED_DETECTIONS`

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
| `app/src/main/java/com/wendev/canalguard/assessment/DetectionAssessment.kt` | Inference `Detection` → coverage + assessment bridge |

> **Pending:** `DetectorInference` + `DetectionAssessment` are not yet wired into
> `ResultViewModel`/`ResultScreen`; live assessment display and 2dp box overlays remain
> pending.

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

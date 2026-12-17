# ML Models — CanalGuard AI

**Created**: 2026-12-15  
**Purpose**: Model export specifications, quantization rules, input shapes

## Overview

Two independent detectors, two separate weight sets, one model per detector session. The app uses **one model at a time**.

| Detector | Input Shape | Training Classes | Output Format |
|----------|-------------|------------------|---------------|
| Damage / Waste | `(1, 6, 8400)` | 2 classes (damaged/undamaged) | TFLite int8 |
| Metal / Other | `(1, 5, 8400)` | 5 classes (can_metal, paper_bag, tetra_pak, aquatic_veg, other_trash) | TFLite int8 |

> **Implementation note:** The table above is legacy export context for the old combined
> Damage/Waste + Metal/Other detectors. The current app ships two selectable models,
> `InferenceModel.Damage` and `InferenceModel.Waste`, backed by the user-provided
> `damage_*` and `waste_*` assets under `app/src/main/assets/`. Their actual tensor
> shapes must be verified from those files before preprocessing, decoding, or NMS work;
> the shapes above may not match.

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

1. BGR → RGB conversion
2. Scale /255 (uint8 normalization)
3. Letterbox to exactly 640×640 with grey padding (bg = 114)

```python
# src/inference/Letterbox.kt reference
int[] bgr = camera.getBGR()
rgb = ColorConverter.toRgb(bgr) / 255f   # Normalize [0, 255] → [0, 1]
resize(rgb, Width(640), Height(640))    # Grey fill for extra padding
```

### Output Format

- Model input: `Tensor{shape: (1, 6, 8400)}` (Damage/Waste) or `(1, 5, 8400)` (Metal/Other)
- Model output: `Tensor{shape: (B, 8400, C, 8400)}` with NMS IoU threshold 0.7
- Detection coordinates: `(cx, cy, w, h)` in photo space
- Assessment pipeline: boxes → severity → recommendation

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
| `app/src/main/java/com/wendev/canalguard/inference/LiteRTModelLoader.kt` | LiteRT loader (`org.tensorflow.lite.Interpreter`, direct `ByteBuffer`, `setNumThreads(1)`) |
| `app/src/main/java/com/wendev/canalguard/inference/ModelLifecycle.kt` | Single-resident model lifecycle state machine |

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

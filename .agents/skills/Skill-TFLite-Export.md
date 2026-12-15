# TFLite & LiteRT Export for Mobile

**Trigger**: Deploying ML to mobile / exporting models  
**Type**: Mobile Machine Learning

## Objective

Export trained YOLOv8/Tracr models (Damage/Waste, Metal/Other) as optimized TFLite int8 models and generate Flutter DNN bindings.

## Knowledge Requirements

- Input shape: `(1, 6, 8400)` — letterboxed 640x640 BGR→RGB /255
- Two separate model classes per detector (damage/waste OR metal/other)
- Models must be `_dynamic_int8.tflite` — NEVER ship `*_full_integer_quant.tflite`
- LiteRT 2.3.0 with com.google.ai.edge.litert:litert:2.3.0

## File Scope

```
E:/AndroidProjects/canal_guard_app/app/src/main/
  java/ph/canalguard/inference/Letterbox.kt     # Resize to 640x640
  inference/Detector.kt                          # One model, single-threaded
  inference/ModelRegistry.kt                     # Idle→Loading→Ready state machine
E:/AndroidProjects/canal_guard_app/app/.tflite/  # Export outputs
E:/AndroidProjects/canal_detection_v1/src/models/*.py
```

## Non-negotiables

1. **Deterministic export** — torch.onnx.export must be byte-reproducible (fix seed, no parallel ops)
2. **Single model per detector session** — stop/reload cleanly before switching Damage↔Metal
3. **No cloud inference** — all processing on-device
4. **Never modify label sets or data** — class IDs from ROBOFLOW are immutable

## Workflow

1. Read the latest model weights from `models/` directory
2. Verify input shape matches (1, 6, 8400)
3. Export as TFLite int8 (dynamic shapes preferred for runtime)
4. Copy `.tflite` to `app/.tflite/`
5. Run Flutter bindings if needed (separate skill scope)

## Testing

```bash
python src/evaluation/test_export.py --model damage_detector.torchscript.pt
# Check: sha256 stable across runs, int8 not full_quant
```

## Review Gate

- **Before export**: run `review/start` with `review-resilience` (partial failures, recovery)
- **After export**: verify TFLite file size < 30MB, test in CameraScreen without errors

## Anti-patterns

❌ Fabricating accuracy/class counts  
❌ Shipping full-int models when int8 available  
❌ Modifying ROBOFLOW class labels  
❌ Parallel export operations (non-deterministic)

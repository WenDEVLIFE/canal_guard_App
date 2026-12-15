# Jetpack Compose + CameraX for Canal Detection

**Trigger**: Camera UI / ML inference  
**Type**: Mobile Development (Android)

## Objective

Implement camera preview, still capture with CameraX (ImageCapture), permission handling, and integrate with LiteRT inference pipeline.

## Knowledge Requirements

- Model lifecycle: `idle → loading → ready → scanning → stopping → error`
- Input: letterboxed 640x640 BGR→RGB /255
- Detection output: boxes in photo space, then NMS IoU 0.7 threshold
- Assessment rules: port of Python `src/assessment/condition_assessment.py`

## File Scope

```
E:/AndroidProjects/canal_guard_app/app/src/main/java/ph/canalguard/
  ui/CameraScreen.kt                             # Preview UI + permission dialog
  ui/theme/Theme.kt                              # Material 3 tokens only
  core/lifecycle/LiteRTModelLifecycle.kt        # State machine, stop→release→load
  inference/Letterbox.kt                         # BGR→RGB conversion, 640×640
  inference/Detector.kt                          # TFLite interpreter wrapper
  infrastructure/permission/PermissionGate.kt    # CameraX camera permission
E:/AndroidProjects/canal_guard_app/app/src/main/AndroidManifest.xml
```

## Non-negotiables

1. **Model lifecycle states** — only one model resident at a time; switching waits for in-flight scan
2. **Permission flow** — request CAMERA permission on first scan, handle grant/deny
3. **No video stream AR** — still-photo capture ≤ 2s per scan
4. **Assessment parity** — Kotlin rules must match Python engine verbatim

## Workflow

1. Read `docs/PROJECT.MD §8 Model lifecycle` for state machine requirements
2. Implement CameraScreen with ImageCapture stills (no Preview frame analysis)
3. Permission dialog → grant → load model → start inference
4. Letterbox conversion → single TFLite call → boxes → NMS
5. Assess condition → save to Room + Firestore sync

## Testing

```bash
# Test permission flow
./gradlew testInstrumentationRun --class com.wendev.canalguard.CameraPermissionTest

# Test inference on sample stills
python src/evaluation/test_camera_integration.py --tflite damage_int8.tflite
```

## Review Gate

- **Before implementation**: `review/start` with `review-readability` (clear naming, structure)
- **After CameraScreen**: verify preview works without crashes, model loads in < 3s

## Anti-patterns

❌ Fabricating frame-by-frame AR capabilities  
❌ Modifying Material 3 tokens (theme source only)  
❌ Parallel model loading  
❌ Requesting unnecessary permissions beyond CAMERA

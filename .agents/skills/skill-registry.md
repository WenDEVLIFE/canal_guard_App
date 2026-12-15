# Skill Registry — CanalGuard AI Project

This index maps triggers to agent skills that understand the Python + Android pipeline.

**Why this matters**: Each skill knows its inputs/outputs so delegation is precise, review gates apply correctly, and artifacts don't drift. Skills are NOT implementation; they coordinate.

```yaml
---
version: 1
project: CanalGuard AI
created: 2026-12-15
---
skills:
  # Core ML skills
  - id: tflite-mobile-export
    name: TFLite & LiteRT Export for Mobile
    trigger: "deploying ML to mobile / exporting models"
    type: mobile_ml
    description: >
      Export trained models (Damage/Waste, Metal/Other) as TFLite (int8 preferred)
      and generate Flutter DNN bindings. Knows model input shapes: (1, 6, 8400).
    scope: [E:/AndroidProjects/canal_guard_app]
    inputs:
      - src/training/*.py
      - models/_dynamic_int8.tflite files
    outputs:
      - app/.tflite/*.tflite
      - Flutter .so bindings
    reviewLens: review-resilience

  - id: android-camera-inference
    name: Jetpack Compose + CameraX for Canal Detection
    trigger: "camera UI / ML inference"
    type: mobile_dev
    description: >
      Implement camera preview, still capture with CameraX (ImageCapture),
      permission handling. Knows model lifecycle states and LiteRT 2.3.0 usage.
    scope: [E:/AndroidProjects/canal_guard_app]
    inputs:
      - app/src/main/AndroidManifest.xml
      - docs/PROJECT.MD §8 Model lifecycle
    outputs:
      - CameraScreen.kt
      - inference/Letterbox/Detector
    reviewLens: review-readability

  - id: python-train-export
    name: Python Data Pipeline & Model Training
    trigger: "training models / preparing data"
    type: ml_training
    description: >
      Handle dataset preparation, model training pipelines. Knows the PH trash
      classifier and damage/waste canals. Never leak duplicates or repair labels.
    scope: [E:/AndroidProjects/canal_detection_v1]
    inputs:
      - src/preprocessing/*.py
    outputs:
      - trained checkpoints
    reviewLens: review-reliability

  # Review skills (4R lenses for ML)
  - id: ml-4r-review
    name: 4R Lens Review for ML Mobile Deployment
    trigger: "any change to code/config"
    type: code_review
    description: >
      Adversarial review of ML pipeline changes. Risk = model/data/permissions,
      Resilience = partial failures/recovery, Reliability = determinism/state,
      Readability = maintainability/refactoring. Never fabricate metrics or accuracy.
    scope: [E:/AndroidProjects/canal_guard_app E:/AndroidProjects/canal_detection_v1]
    inputs:
      - Staged changes
    outputs:
      - review/4r_results.json
    reviewLens: all

  # Coordination skills
  - id: canalguard-sdd
    name: CanalGuard AI Project Management
    trigger: "orchestration / pipeline coordination"
    type: orchestration
    description: >
      Coordinate Python model training and Android mobile app integration.
      Never touch unrelated files, run long training, or install packages without permission.
    scope: [E:/AndroidProjects/canal_guard_app E:/AndroidProjects/canal_detection_v1]
    inputs:
      - User request + existing models
    outputs:
      - Implementation plan with PR slices
    reviewLens: review-risk
```

## Skills to load before work

Copy the matching `SKILL.md` paths into each sub-agent prompt BEFORE starting. The orchestrator resolves skills from this registry ONCE per session and passes exact skill paths.

**Self-check after delegation**: Check `skill_resolution` field — if it says `fallback-registry` or `none`, re-read this file immediately.
<!-- /gentle-ai:skill-registry -->

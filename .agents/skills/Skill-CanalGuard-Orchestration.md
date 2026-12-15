# CanalGuard AI Project Management

**Trigger**: Orchestration / pipeline coordination  
**Type**: Orchestration & Project Management

## Objective

Coordinate Python model training and Android mobile app integration without fabricating results or running long training without permission. Keep changes minimal, explain decisions.

## Knowledge Requirements

- Two separate models: Damage/Waste detector AND Metal/Other detector
- TFLite int8 preferred over full integer quant (see MODEL.md §2)
- Model lifecycle states: `idle → loading → ready → scanning → stopping`
- Firebase Auth + Firestore for backend, CameraX for still capture

## File Scope

```
E:/AndroidProjects/canal_guard_app/README.md  PROJECT.MD DESIGN.md
E:/AndroidProjects/canal_detection_v1/README.md src/preprocessing/*.py
models/damage_detector.py                  android/app/src/main/java/ph/canalguard/
```

## Non-negotiables

1. **Never run long training** — delegate to specific training skill
2. **Never fabricate accuracy/class counts/license terms** — verify from actual files
3. **Keep changes minimal** — explain every modification
4. **Two-model architecture** — damage/waste and metal/other are separate, one per detector

## Workflow

1. Understand the request via `docs/PROJECT.MD` and existing context
2. Delegate specific work to matching skill (export, training, camera, review)
3. Review artifacts before allowing any deployment boundary crossing
4. Report findings neutrally — no AI attribution in commits or PRs

## Trigger Examples

- "Export the damage model to TFLite" → Skill-TFLite-Export
- "Implement camera preview" → Skill-Camera-Android  
- "Train a new canals detector" → Skill-Python-Training
- "Review changes to inference code" → Skill-ML-4R-Review

## Anti-patterns

❌ Running long training without explicit permission  
❌ Fabricating benchmarks or class counts  
❌ Injecting AI attribution in commits  
❌ Ignoring review gate boundaries for speed

# 4R Lens Review for ML Mobile Deployment

**Trigger**: Any change to code/config  
**Type**: Code Review (Machine Learning)

## Objective

Adversarial review of ML pipeline changes using all 4R lenses. Never fabricate metrics, accuracy, class counts, or license terms. Evidence from tests/CI required before allowing any severe finding.

## Knowledge Requirements

- Risk lens: model/data exposure, architecture changes, security
- Resilience lens: partial failures, recovery mechanisms
- Reliability lens: determinism, state management, regression prevention
- Readability lens: maintainability, clear naming, refactoring decisions
- TFLite input shape: (1, 6, 8400) — letterboxed 640x640 BGR→RGB /255

## File Scope

```
E:/AndroidProjects/canal_guard_app/
  src/inference/Letterbox.kt   inference/Detector.kt ModelRegistry.kt
  AndroidManifest.xml           build.gradle.kts
E:/AndroidProjects/canal_detection_v1/
  src/models/*.py               src/preprocessing/*.py
  src/assessment/*.py           docs/DATASET.md
```

## Workflow

1. Stage all reviewed paths (untracked must remain untracked or move to index)
2. Run `review/start` with ONE dominant risk lens for standard changes:
   - Clear naming/refactors → `review-readability`
   - Tests/state/regressions → `review-reliability`
   - Shell/process recovery → `review-resilience`
   - Security/data loss/permissions → `review-risk`
3. If >400 changed lines or security path: run all 4R lenses (`review/start` canonical)
4. Finalize with `review/finalize --result <file>` — evidence required for blocking findings

## Blocking Rules

- CRITICAL/blocker: `introduced`, `behavior-activated`, `worsened` + proof
- WARNING/suggestion: always report, never block
- Pre-existing or base-only findings: route to follow-up review, not current budget

## Review Gate

- **Pre-commit**: `gentle-ai review validate --gate <gate>`
- **Post-training export**: re-run validation to confirm determinism intact
- **Before mobile integration**: full 4R sweep

## Anti-patterns

❌ Creating new review budgets for unchanged code  
❌ Skipping lenses because "it looks right"  
❌ Fabricating evidence in review results  
❌ Over-budget proofing without correction forecast

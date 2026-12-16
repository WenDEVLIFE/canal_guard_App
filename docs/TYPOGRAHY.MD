# CanalGuard Typography

Typography scale implemented in `app/src/main/java/com/wendev/canalguard/ui/theme/Type.kt`
from `docs/UI.MD`. Styles are exposed as `CanalGuardTextStyles` and mapped into
`CanalGuardTypography` for Material 3.

## Scale

| Style | Size / weight | Line height | Usage |
|---|---|---|---|
| `display` | 32sp / SemiBold (600) | 40sp | Verdict on Result, sign-in wordmark, hero headline |
| `title` | 24sp / SemiBold (600) | 32sp | App bar title, screen headings |
| `section` | 20sp / SemiBold (600) | 28sp | Section headings ("Recent"), bottom-sheet title, primary button label |
| `body` | 16sp / Normal (400) | 24sp | Primary body text, secondary button label, note values, record canal name |
| `meta` | 14sp / Normal (400) | 20sp | Secondary/meta text, severity chip word, metric tile caption, field labels, error messages |
| `caption` | 12sp / Normal (400) | 16sp | Record detail metadata block (timestamp, ids, versions) |
| `numericLarge` | 32sp / SemiBold (600), mono | 40sp | Metric tile values |
| `numericMeta` | 14sp / Normal (400), mono | 20sp | Coverage percentage, canal count, other numeric meta |

## Rules

- Numbers use the monospace family with `fontFeatureSettings = "tnum"` (tabular figures).
  `numericLarge` (metric tile values) and `numericMeta` (coverage percentage, canal
  count) apply this directly; any other numeric mono text must also use
  `FontFamily.Monospace` with `"tnum"`.
- Body text is at least 16sp; nothing in the scan path is below 14sp.
- Weights come from the scale above (400 Normal, 600 SemiBold) — avoid intermediate
  weights for hierarchy.
- Inter and IBM Plex Mono are the intended bundled families. No font binaries exist in
  `res/font` yet, so `CanalGuardSans` / `CanalGuardMono` currently alias
  `FontFamily.SansSerif` / `FontFamily.Monospace`. Replace those aliases with the bundled
  `FontFamily` resources once the fonts are added.

## Text components

`ui/components/Text.kt` exposes role-specific composables that replace raw
Material 3 `Text` across the UI. Each accepts `text`, `modifier`, `color`
(role default shown below), `maxLines`, `overflow`, `textAlign`, and `softWrap`.
Display, Title, and Section apply `heading()` semantics automatically.

| Composable | Style | Default color | Notes |
|---|---|---|---|
| `CanalGuardDisplayText` | `display` | `ink` | Heading semantics |
| `CanalGuardTitleText` | `title` | `ink` | Heading semantics |
| `CanalGuardSectionText` | `section` | `ink` | Heading semantics |
| `CanalGuardBodyText` | `body` | `ink` | Optional `textDecoration` for underlined inline actions |
| `CanalGuardMetaText` | `meta` | `inkMuted` | Optional `fontWeight` and `letterSpacing` overrides (e.g. camera mode banner) |
| `CanalGuardCaptionText` | `caption` | `inkMuted` | |
| `CanalGuardNumericLargeText` | `numericLarge` | `ink` | Mono + `tnum`; `maxLines = 1`, `softWrap = false` by default |
| `CanalGuardNumericMetaText` | `numericMeta` | `ink` | Mono + `tnum`; `maxLines = 1`, `softWrap = false` by default |

Rule: UI code uses these components instead of raw Material `Text`.

## Material 3 slot mapping

`CanalGuardTypography` maps the scale onto Material 3 `Typography` slots so existing
`MaterialTheme.typography.*` call sites stay sensible:

| Material 3 slot | Scale style |
|---|---|
| `displayLarge`, `displayMedium` | `display` |
| `displaySmall` | `title` |
| `headlineLarge` | `display` |
| `headlineMedium` | `title` |
| `headlineSmall` | `section` |
| `titleLarge` | `title` |
| `titleMedium` | `section` |
| `titleSmall` | `body` with SemiBold weight |
| `bodyLarge` | `body` |
| `bodyMedium` | `meta` |
| `bodySmall` | `caption` |
| `labelLarge` | `section` (primary button label 20/600) |
| `labelMedium` | `meta` |
| `labelSmall` | `caption` |

For new code, use the `CanalGuard*Text` components from `ui/components/Text.kt`
so the scale, default colours, heading semantics, and numeric non-wrapping
defaults stay consistent. Access `CanalGuardTextStyles` directly only for
non-text uses (such as an `OutlinedTextField` `textStyle`) or preview edge cases.

# CanalGuard Compose Components

Package: `com.wendev.canalguard.ui.components`
Path: `app/src/main/java/com/wendev/canalguard/ui/components/`

All components read colours from `MaterialTheme.canalGuardColors`, type from
`CanalGuardTextStyles`, spacing from `CanalGuardSpacing`, and radii from
`CanalGuardRadii` (see `ui/theme/Tokens.kt`). They follow `docs/UI.MD`: 0 elevation,
1dp `line` borders, 8/12/999dp radii, 48dp minimum touch targets, and no hard-coded
hex colours.

## Catalog

| File | Composables / types | UI.MD mapping and notes |
|---|---|---|
| `Logo.kt` | `CanalGuardWordmark(modifier, color)`, `CanalGuardLogo(modifier, showMark)` | Sign-in wordmark in `display` 32/600 (heading semantics). Logo adds a decorative 32dp rounded WaterInk tile showing the `ic_launcher_foreground` resource artwork, 8dp gap. |
| `Buttons.kt` | `CanalGuardPrimaryButton(text, onClick, modifier, enabled, loading)`, `CanalGuardSecondaryButton(text, onClick, modifier, enabled)`, `CanalGuardTextButton(text, onClick, modifier, enabled, underlined, color)` | §3 primary/secondary/text buttons. Primary is ink fill, surface `section` label, `heightIn(min = 56dp)`, zero elevation; `loading` swaps the label for a 24dp surface spinner. Secondary is transparent with 1dp line border and ink `body` label. Text button is 48dp target, water-ink label, optional underline. |
| `TextFields.kt` | `CanalGuardTextField(...)`, `CanalGuardPasswordField(...)` | Outline text field: 8dp radius, surface fill, 1dp line border, water focus, severe error; `meta` label/error, `body` input. Password field adds a 48dp visibility toggle with Canvas-drawn 24dp eye and `password_show`/`password_hide` labels. |
| `SeverityChip.kt` | `enum SeverityLevel`, `CanalGuardSeverityChip(severity, label, modifier)` | §3 severity chip: 32dp tall, pill radius, 16dp glyph (▲ ● ○ ?) + 6dp gap + `meta` word, 12% tint fill with matching 1dp border/text; Inconclusive uses paper/line/ink-muted. Clears child semantics and announces "Severity, `<label>`". |
| `MetricTile.kt` | `CanalGuardMetricTile(caption, value, modifier, contentDescription)` | §3 metric tile: 96dp min height, 8dp radius, surface fill, 1dp line border, 16dp padding, `meta` caption and `numericLarge` value. Clears semantics to the supplied localized description. |
| `CoverageBar.kt` | `CanalGuardCoverageBar(progress, percentageText, modifier)` | §3 coverage bar: 8dp pill track in `line`, ink fill clamped 0..1, 12dp gap to a non-wrapping `numericMeta` percentage, with `progressBarRangeInfo`. |
| `ModeSegmentedControl.kt` | `enum DetectionMode`, `CanalGuardModeSegmentedControl(selected, onSelect, modifier, enabled)` | §3 mode segmented control: 44dp visual, 8dp radius, 1dp line border on paper, equal segments, selected fill `waterInk` with surface label, inactive ink label. 48dp touch wrapper, `selectableGroup` + `Role.RadioButton`; disabled dims and blocks. |
| `SyncPill.kt` | `enum SyncPillState`, `CanalGuardSyncPill(state, text, modifier)` | §3 sync pill: 28dp tall, pill radius, 10dp horizontal padding, 6dp state dot (ink-muted/water/severe) + 6dp gap + `meta` text, surface fill, 1dp line border. Announces `text`. |
| `AppBar.kt` | `CanalGuardTopAppBar(title, modifier, navigationIcon, trailingIcon)` | §3 app bar: 56dp on paper, `title` 24/600 heading, optional 48dp start/end icon slots, 1dp bottom line, no elevation. |
| `FilterChip.kt` | `CanalGuardFilterChip(label, selected, onClick, modifier, enabled)` | §3 filter chip: 32dp visual pill inside 48dp target, 1dp line border, selected ink fill/surface label, unselected transparent/ink label, `meta` single-line label, `Role.Checkbox` selectable semantics. |
| `CameraControls.kt` | `CanalGuardShutter(onClick, modifier, enabled, contentDescription)`, `CanalGuardTorchToggle(torchOn, onToggle, modifier, contentDescription)`, `CanalGuardFramingHint(text, modifier)`, `CanalGuardCameraModeBanner(mode, modifier)` | §4.3 camera. Shutter: 72dp Canvas circle, 4dp ink ring (`line` when disabled), 56dp surface disc, default `shutter_description`. Torch: 48dp disc, filled ink when on, outline when off, Canvas lightning glyph, default `torch_on`/`torch_off`. Framing hint: paper 90% pill, body 16, 16/8 padding. Mode banner: 40dp ink bar, uppercase surface `meta` 600 with 1sp tracking. |
| `Rows.kt` | `CanalGuardNoteRow(label, value, onClick, modifier)`, `CanalGuardRecordRow(canalName, timestamp, severity, severityLabel, onClick, modifier, syncText, syncState)` | §3 note row: 56dp, 8dp radius, surface + 1dp line, `meta` label, `body` value, 16dp Canvas chevron, merged semantics, button role. Record row: 88dp, 8dp radius, surface + 1dp line, 12dp vertical / 16dp horizontal padding; line 1 canal name + `CanalGuardSeverityChip`, line 2 timestamp + optional 6dp sync dot and sync text. |
| `Card.kt` | `CanalGuardCard(modifier, onClick, content)` | Surface card: 8dp radius, 1dp line border, 16dp inner padding, zero elevation; button role when `onClick` is non-null and content is `ColumnScope`. |

## Default strings

Added to `app/src/main/res/values/strings.xml` (existing `app_name` kept):

| Key | Value |
|---|---|
| `mode_damage` | Damage |
| `mode_waste` | Waste |
| `password_show` | Show password |
| `password_hide` | Hide password |
| `shutter_description` | Take photo |
| `torch_on` | Torch on |
| `torch_off` | Torch off |
| `severity_semantics` | Severity, %1$s |

## Previews

Preview support lives in `ui/previews/`:

- `PreviewSurface.kt` — `PreviewSurface(modifier, content)` wraps preview content in `CanalGuardTheme` on the `paper` surface.
- `PreviewFixtures.kt` — internal sample `Assignment` fixtures (`previewAssignment`, `previewAssignments`) for screen previews.
- `ComponentPreviews.kt` — parameterless `@Preview` wrappers covering every component in `ui/components/` and its meaningful variants. Component previews belong here, not in the component source files.

Screen previews are colocated with their screens (`SignInScreenPreview`, `AssignmentListScreenPreview`, `AssignmentDetailScreenPreview`, `ScanContextScreenPreview`, plus message/error variants). All `@Preview` wrappers must be parameterless and never annotate a screen composable that has required parameters directly; use `PreviewSurface`, `remember { mutableStateOf(...) }` for interactive controls, and realistic English fixture data.

## Icons

No icon library or bundled icon asset set is used. All icons (logo mark, eye,
lightning bolt, chevron, shutter ring, severity glyphs) are drawn with Compose
`Canvas`/`Path` or plain text glyphs. No third-party icon dependency
(`material-icons-extended` or similar) was added. When a bundled icon asset set is
introduced later, these Canvas drawings can be swapped for painter resources.

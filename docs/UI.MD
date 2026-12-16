# Mobile — UI Specification

Layout, components and states for the Compose app. Tokens are shared with the web
(`docs/DESIGN.md` §2–§4); sizes here are dp/sp and Android-specific.

## 1. Colour usage

| Element | Fill | Border / line | Text |
|---|---|---|---|
| Screen background | `paper` `#F7F6F3` | — | `ink` |
| Card, sheet, list row | `surface` `#FFFFFF` | 1dp `line` `#C9C6BF` | `ink` |
| Primary text | — | — | `ink` `#12181B` |
| Secondary text, meta | — | — | `ink-muted` `#475569` |
| Focus ring, selected segment, active icon | — | 2dp `water` `#0E7C86` | `water-ink` `#0B5F66` |
| Filled accent under white text (active mode) | `water-ink` | — | `surface` |
| Primary button | `ink` | — | `surface` |
| Severity `severe` | 12% tint | 1dp `severe` | `severe` |
| Severity `moderate` | 12% tint | 1dp `moderate` | `moderate` |
| Severity `minor` | 12% tint | 1dp `minor` | `minor` |
| Severity `inconclusive` / no target defect | `paper` | 1dp `line` | `ink-muted` |
| Error / failed sync | — | — | `severe` |

`water` is never used as a background behind white text (it sits near 5:1). Filled accents
that carry white labels use `water-ink`. There is no green anywhere in the palette, and no
"success" colour: a scan with nothing found is neutral grey with an explicit sentence.

Severity is always icon + word + colour: ▲ severe, ● moderate, ○ minor, ? inconclusive.

## 2. Spacing and shape

- Grid 4dp. The only spacing values are **4, 8, 12, 16, 24, 32, 48**.
- Page horizontal padding 16dp; card inner padding 16dp; list row vertical padding 12dp.
- Gap between related items 8dp, between groups 24dp, above a sticky action 16dp.
- Radii: 8dp cards, buttons, tiles, image thumbnails; 12dp bottom sheets; 999 chips and pills.
- Borders 1dp `line`. Elevation is **0** everywhere. No `shadowElevation`, no tonal
  elevation, no `surfaceVariant` tints. A sheet may carry a 2dp top border in `line`.
- Minimum touch target 48dp, even when the visual is 32dp (chip, icon button, pill):
  wrap in `Modifier.size(48.dp)` / `minimumInteractiveComponentSize`.

## 3. Component inventory

| Component | Dimensions | Detail |
|---|---|---|
| Severity chip | height 32dp, radius 999, padding 8dp h | icon 16dp + 6dp gap + word in `meta` 14/400. Never colour alone. Does not wrap |
| Metric tile | height 96dp, radius 8, padding 16dp | caption `meta` 14 muted on top, value `numericLarge` 32/600 below. No sparkline, no trend arrow |
| Coverage bar | height 8dp, radius 999, full width | track `line`, fill `ink`, gap 12dp to the mono percentage in `meta` 14 |
| Mode segmented control | height 44dp, radius 8, 2 segments | container 1dp `line` on `paper`; active segment fill `water-ink`, label `surface` 16/400; inactive label `ink`. Equal widths |
| Sync pill | height 28dp, radius 999, padding 10dp h | dot 6dp + 6dp gap + text `meta` 14. Offline dot `ink-muted`, synced dot `water`, failed dot `severe` |
| Primary button | height 56dp, full width, radius 8 | fill `ink`, label `surface` 20/600. Wrapped label grows to 64dp |
| Secondary button | height 56dp, 1dp `line`, radius 8 | label `ink` 16/400 |
| Text button (inline) | 48dp target, no border | label `water-ink` 16/400, underlined only for "Forgot password" |
| Shutter | 72dp circle, bottom centre | 4dp ring `ink`, inner disc `surface` 56dp. Inner 24dp from nav bar inset |
| Torch toggle | 48dp icon button, top-right | filled `ink` disc when on, outline when off; TalkBack "Torch on/off" |
| Note row (on Result) | height 56dp, 1dp `line`, radius 8 | label `meta` 14 muted, value `body` 16, chevron 16dp |
| Record row | height 88dp, padding 12dp v | line 1: canal name `body` 16 + severity chip right-aligned; line 2: `meta` 14 muted timestamp + sync state |
| App bar | height 56dp, no elevation | title `title` 24/600, 1dp bottom `line`, trailing icon 48dp. Back navigation uses a 48dp Solar Icons Linear `AltArrowLeft` icon in a circular target, TalkBack "Back" (`nav_back`) |
| Bottom navigation | height 64dp + navigation bar inset, full width, no elevation | surface fill, 1dp top `line`, 4 equal tabs: Home, Scan, Records, Settings. Each tab: 24dp Solar Icons Linear glyph + `meta` label inside a ≥48dp target, `Role.Tab` selectable. Active tab: `waterInk` icon and SemiBold label with a 24dp × 2dp `water` indicator above the icon; inactive: `inkMuted` normal weight |
| Filter chip (Records) | height 32dp, radius 999, 1dp `line` | selected: `ink` fill, `surface` label |

## 4. Screens

Global frame: app bar 56dp, content 16dp horizontal padding, sticky action area 16dp above
the gesture inset. One scroll container per screen; the sticky action never scrolls away.

### 4.1 Sign in

```
[wordmark, Display 32]           24dp
Email                            56dp
Password                         56dp   (48dp eye toggle inside)
Forgot password                  48dp, left-aligned text button
[ Sign in ]                      56dp primary
Language  [ English ][ Tagalog ] 32dp chips, 24dp above the inset
```

Centred column, max width 400dp, vertical padding 24dp. Fields use outline style with
1dp `line`; error state outline `severe` plus a `meta` 14 message below the field.

### 4.2 Home

```
App bar: worker name (title 24)          sync pill right
Assigned work                             meta 14, active task count
[ Damage | Waste ]  segmented            44dp
[ Scan canal ]  primary                  56dp
Recent                                  section 20/600
record row                               88dp × up to 3
```

Canal count is numeric-mono. "Scan canal" is always enabled when the model is `ready`;
while `loading` it is disabled with label "Loading scanner…".

### 4.3 Camera

| Region | Content |
|---|---|
| Top banner 40dp | `DAMAGE` / `WASTE` — fill `ink`, text `surface` 14/600, tracking +1 |
| Preview | full-bleed, `PreviewView` `FILL_CENTER`, no crop of the framing hint |
| Framing hint | *"Fill the frame with the canal surface"* — `paper` 90% pill, `body` 16, 16dp above the shutter |
| Torch | 48dp, top-right, 16dp inset |
| Cancel | 48dp, top-left |
| Shutter | 72dp circle, bottom centre, 24dp above inset |

Inline hints (*"Too dark"*, *"Hold steady"*) replace the framing hint for 2 s. They are text,
not toast, and never overdrawn on the shutter.

### 4.4 Result

Image area 45% of viewport height, `ContentScale.Crop`, boxes drawn as 2dp strokes in the
severity colour with a 1dp `surface` halo — no labels on boxes, no confidence numbers.

Then, in order: verdict in `display` 32/600 (sentence case, e.g. "Possible damage
detected"), severity chip, three metric tiles in one row (gap 8dp; detections, coverage,
severity), recommendation in `body` 16, note row, 16dp, Save 56dp.

### 4.5 Note sheet

Bottom sheet, radius 12dp top, 2dp top border. Title `section` 20/600, six preset chips
(wrapped, 32dp, 8dp gaps), free-text field 96dp, character counter `meta` 14 (limit 300),
"Done" 56dp. Height wraps content, max 70% of screen.

### 4.6 Records / Record detail

Rows as in §3. Detail: local photo (if `has_photo`) at 4:3, verdict, severity chip, metric
tiles, recommendation, note in a `surface` card, and a `meta` block with timestamp, canal id,
`model_version`, `app_version`, `id` in `caption` 12. Sync state is a pill in the app bar.

### 4.7 Settings

Scrollable body padded 16dp on `paper`, with a full-width 12dp-radius `waterInk` profile
header card followed by grouped `surface` cards (8dp radius, 1dp `line` border, 16dp inner
padding, zero elevation). The profile header and menu rows are `Role.Button` with merged
TalkBack semantics:

- **Profile header** — `waterInk` card with a 56dp `surface` circular avatar showing uppercase
  1–2 character initials from the worker's name/email (or a small spinner while loading, or a
  user glyph when no profile is available), the profile name and email (or
  "Loading profile…" / "Worker account" placeholders), and a 20dp trailing chevron. Tapping
  opens the worker account details loaded from `users/{uid}`.
- **Menu card** — 56dp icon menu rows with a 32dp rounded-8dp `paper` icon container holding a
  20dp `waterInk` Solar Icons glyph, ink label, muted supporting line, and 16dp trailing
  chevron, separated by 1dp `line` dividers:
  - **Profile** — supporting "Worker account"; opens worker account details loaded from
    `users/{uid}` (name, email, role, account active/disabled, worker ID) with loading,
    error + retry, and loaded states. The loaded Profile sub-screen shows a centered
    12dp-radius `waterInk` hero card (72dp `surface` avatar initials, name, email, and
    capitalized role + Active/Disabled status) above read-only Name, Email, Role, Account,
    and Worker ID rows.
  - **Change password** — supporting "Update password"; opens a three-field form (current,
    new, confirm); requires at least 12 characters and a different password; re-authenticates
    before updating.
  - **About the app** — supporting "Version `<version>`"; opens the logo, app description,
    safety note, and read-only info rows (56dp each): app version, model version, schema
    version, language, pending sync count. App metadata lives in About; Settings only shows
    the version as supporting text.
- **Theme card** — header row with a 32dp `paper` icon tile (Solar Icons Palette glyph) and a
  "Theme" section title plus "Choose Light, System, or Dark." supporting line, followed by
  Light / System / Dark filter chips. Selection is persisted locally
  (`canalguard_preferences` / `theme_mode`) and applied immediately. System follows device
  appearance. Dark mode uses a dark `paper`/`surface`/`line`/`ink`/`inkMuted` palette with
  water and severity accents tuned for dark surfaces; no green.
- **Sign out** — modern menu row in its own `surface` card with a 32dp `severeTint` tile and
  `severe` Logout glyph, no trailing chevron, disabled with "Signing out…" while signing out.

Profile, Change password, and About are sub-screens: the bottom navigation is hidden and
the app bar carries a 48dp Solar Icons `AltArrowLeft` back icon button (TalkBack "Back").
No worker-facing accuracy numbers; model file names only.

## 5. States

| Screen | Loading | Empty | Offline | Error |
|---|---|---|---|---|
| Sign in | button shows spinner, label hidden, still 56dp | — | banner: "Connect once to sign in" | field-level message, plus "Check your connection" for network codes |
| Home | "Loading scanner…" disabled button | "No canals assigned. Ask your supervisor." | pill `Offline · N pending`; everything else identical | "Scanner unavailable — contact your supervisor." |
| Camera | shutter disabled, `line` ring | — | identical to online; no network banner in camera | permission denied: full-screen explanation + "Open settings" |
| Result | "Assessing…" skeleton over the 3 tiles, 400 ms max | status `NO_*` → neutral sentence, chip hidden | save still allowed | inference failed: "Scan did not complete — retake" |
| Records | 3 skeleton rows | "No scans yet. Start with Scan canal." | every row shows its own sync state | row-level `failed` with `last_error` in `meta` |
| Record detail | spinner in image area | — | `pending` pill | "Photo removed from this device." when the JPEG is gone |

Empty and offline are different states; never render one as the other. No screen ever
shows "0 results" for an error.

## 6. Hard rules

1. Page padding 16dp, spacing from `{4, 8, 12, 16, 24, 32, 48}` only.
2. Radii 8 / 12 / 999 only.
3. Elevation 0. A 1dp `line` border replaces every shadow.
4. Touch targets ≥ 48dp; visual size may be smaller.
5. Severity = icon + word + colour, in that order, always all three.
6. No green. No "safe", "passed", "OK" styling for a no-detection result.
7. Body text ≥ 16sp; nothing in the scan path below 14sp.
8. Numbers in mono with `fontFeatureSettings = "tnum"`.
9. Colour comes from `Theme.kt`; no hex literal in a composable.
10. Every icon button has a TalkBack label from `strings.xml`.
11. Every state in §5 exists in code; a missing state is a bug, not a polish item.
12. One primary button per screen.

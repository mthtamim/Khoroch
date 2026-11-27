# VALIDATION.md — খরচের হিসাব v1.0.0 (code-only, CI not run yet)

Local static checks run on 2026-11-27. **A local pass does NOT prove CI will pass —
Kotlin compilation and AAPT resource linking can only be proven by the CI build.**

## Checked locally — PASS

- **Tokenizer check** (`~/workspace/tools/kt_check.py` on all 15 `.kt` files):
  braces/parens/brackets balanced, 0 stray quotes in every file.
- **Cross-reference validation** (`/tmp/khoroch_validate.py`, 0 errors):
  - Every `R.id.*` used in Kotlin exists in a layout that file inflates
    (layout-scope check, not just global existence).
  - Every `@string/*`, `@color/*`, `@drawable/*`, `@dimen/*`, `@style/*`,
    `?attr/*`, `@layout/*`, `@menu/*`, `@mipmap/*` in XML resolves.
  - Every `R.string.*`, `R.color.*`, `R.drawable.*`, `R.layout.*`,
    `R.style.*`, `R.attr.*` in Kotlin resolves.
  - All XML files parse (well-formed).
  - `strings.xml`: no bare apostrophes.
  - No `BuildConfig` use anywhere.
  - No expression-body function contains a bare `return`.
  - Every dotted style name has an explicit `parent` (AAPT trap avoided).
  - Manifest activities (MainActivity, TxEditorActivity, SettingsActivity)
    all exist as Kotlin classes; no services/receivers/providers declared.
  - Custom views in layouts (BarChartView, PieChartView, HeatmapView)
    all exist as classes.
  - Unused-import scan: clean (1 unused import found and removed).
  - Bare-`return` audit: every bare `return` sits in a regular block-body
    function (guard clause); every `return` inside a lambda is labeled
    (`return@show`, `return@setOnClickListener`, `return@simple`, `return@input`).
- **Workflow YAML** (`.github/workflows/android.yml`) parses.
- **Gradle files** follow the SudokuMaster pattern exactly (AGP 8.6.1,
  Gradle 8.7, compileSdk/targetSdk 34, minSdk 24, JDK 17, same repositories
  in `settings.gradle`).

## Warnings reviewed — NOT problems

- `Models.kt`: `toJson/0` ×18 and `fromJson/1` ×18 — these are the same-named
  functions on 18 different data classes / companion objects (different
  receiver types), legal overloads, not duplicates.

## CI run #1 failures — FIXED (2026-11-27, local only, not yet re-run in CI)

Two error patterns from CI run #1 (commit fb6eaa0), both verified against the
actual files before fixing:

1. **"Unresolved reference: colorOnSurface / colorOnSurfaceVariant"**
   (MessFragment.kt, PieChartView.kt) — the code calls
   `ctx.attrColor(R.attr.colorOnSurface)`. AGP 8 uses non-transitive R
   classes, so the app's own `R.attr` does not contain Material library
   attrs. Fixed in `app/src/main/res/values/attrs.xml`: declared
   `<attr name="colorOnSurface" format="color" />` and
   `<attr name="colorOnSurfaceVariant" format="color" />` (same format as
   Material's own declarations, so AAPT merges without conflict; the six
   pre-existing custom attrs there use the same pattern). Grep confirmed
   these are the only non-`android.R.attr` uses in Kotlin — all other
   `R.attr.*` references are `android.R.attr.*` (framework R, unaffected).
   Note: the cross-reference validator's KNOWN_ATTRS allowlist contains
   these two names, so the validator's 0-error result does NOT by itself
   prove this fix — the proof is the declaration itself; CI is the judge.
2. **FormBuilder trailing-lambda trap** ("No value passed for parameter
   'onOk'" at 13 call sites) — `FormBuilder.show()` had `onOk` as the 3rd
   parameter and `onNeutral` (with a default) last, so Kotlin bound every
   trailing `{ values, _ -> }` lambda to `onNeutral`. Fixed in
   `Dialogs.kt`: reordered the signature so `onOk` is the LAST parameter
   (title, okLabel, neutralLabel = null, onNeutral = null, onOk) and added
   a comment explaining why. The body uses `onOk`/`onNeutral` by name only,
   so the reorder is body-safe.
   - Audited all 14 `.show()` call sites: 13 use the trailing-lambda form
     `.show(title, okLabel) { values, _ -> ... }` and now bind correctly to
     `onOk` — MessFragment.kt 224, 476, 589, 666, 698, 802, 957, 997, 1016;
     PlanFragment.kt 168, 285, 351, 445.
   - 1 site needed restructuring: **HistoryFragment.kt:294** passed `onOk`
     positionally as the 3rd argument AND `neutralLabel` positionally as
     the 4th, with `onNeutral` as the trailing lambda. Rewritten with named
     arguments (`neutralLabel = ...`, `onNeutral = { ... }`) and the `onOk`
     lambda as the trailing lambda. It is the only call site in the tree
     that uses `neutralLabel`/`onNeutral` at all.
   - Also audited every other function in the tree that takes a function
     type: `Dialogs.confirm` (onYes last), `Dialogs.input` (onOk last),
     `Dialogs.singleChoice` (onPick last), `Rows.simple` (onClick last,
     only function param), `Store.loadList`/`saveList`/`readList`
     (function param last) — none has the trap.

## Re-checked after the fix (2026-11-27)

- **Tokenizer check** (`kt_check.py`, all 15 `.kt` files): balanced,
  0 stray quotes.
- **Cross-reference validation** (`/tmp/khoroch_validate.py`): **0 errors**,
  2 pre-existing warnings (Models.kt `toJson`/`fromJson` ×18 overloads —
  same-named functions on different classes, not duplicates). Every
  `R.id`/`R.string`/`R.color`/`R.drawable`/`R.attr`/`R.layout`/`R.menu`
  reference resolves; XML well-formed; no bare apostrophes in strings.xml;
  no BuildConfig; no expression-body bare returns; dotted styles have
  explicit parents; manifest classes exist.
- **Not re-checkable locally:** Kotlin compilation / AAPT linking — CI
  remains the final judge.

## Fixes made during validation

- `ic_share.xml` was a duplicate plus icon — redrawn as a proper share icon.
- `HeatmapView` weekday offset was wrong (`(dow+6)%7`) — fixed to `dow % 7`
  (Saturday = column 0).
- `PieChartView` center text used fixed light color — now resolves
  `?attr/colorOnSurface` from the theme so it stays readable in Light theme.
- `MessFragment` was missing `import java.util.Calendar`.
- 20 unused strings and 7 unused drawables removed.
- 1 unused import removed (`ArrayAdapter` in HistoryFragment).

## NOT checkable locally

- Kotlin type checking / compilation (no kotlinc here) — CI is the final judge.
- AAPT resource linking (theme-attribute references in drawables, style
  resolution) — CI is the final judge.
- Runtime behaviour (fragment navigation, SAF export/import, dialogs,
  charts) — needs a real device / emulator run.
- The `android:progressTint="?attr/dangerColor"` reference in `item_trend.xml`
  and `?attr/*` references inside shape drawables resolve at runtime; AAPT
  accepts them, but only CI + a phone run prove they render.

## Deliberate decisions (see README.md)

- Payment method "ক্যাশ" instead of a second "নগদ" (Nagad mobile banking
  is also "নগদ" in Bangla).
- Guest +/- attaches guests to the first meal that is on (lunch, then
  dinner, then breakfast).
- Week starts on Saturday.
- Light theme exists but Emerald Dark is the default.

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

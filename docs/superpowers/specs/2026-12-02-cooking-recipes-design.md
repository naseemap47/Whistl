# Cooking Recipes Feature Design

**Date:** 2026-12-02  
**Status:** Draft (pending user approval)

## Intent & Why

Whistl currently helps users count pressure cooker whistles on a single screen (`WhistleCounterScreen`). Users cooking a dish often need both: a way to follow a recipe (scaling ingredients to the amount of meat they have, gathering everything beforehand, and tracking steps/timers) and a way to count pressure cooker whistles without losing their place.

Adding a **Cooking Recipes** feature—starting with **Simple & Easy Chicken Curry** from `recipes/chicken_curry_recipe.json` and the scaling logic from `recipes/scaleRecipe.js`—turns Whistl into a cohesive kitchen companion where users can prep ingredients, complete cooking steps with a progress bar, and jump straight into the Whistle Counter whenever a step calls for cooker whistles.

## Goals, Non-Goals & Anti-Goals

### Goals
- Allow seamless two-way switching between **Whistle Counter** and **Recipes** without losing active whistle counting or cooking progress.
- Let users choose the chicken weight (in grams) **before** starting to cook and immediately see scaled quantities for all remaining ingredients so they can prepare everything upfront.
- Provide a task-completing **Cooking Mode** with a progress bar, step check-offs, and inline countdown timers for timed steps (`timerSeconds`).
- Support pressure-cooker whistle steps (`whistleCount`) so users can set the target whistle count and start the Whistle Counter directly from a recipe step.
- Port `recipes/scaleRecipe.js` accurately to Kotlin with unit tests covering scaling, rounding, fraction formatting, `tbsp`→`tsp` conversion, grouped ingredients (e.g., `salt_total`), out-of-range detection, and step placeholder interpolation.

### Non-Goals
- Remote recipe fetching, user accounts, or cloud sync (recipes are bundled locally in Android assets).
- Custom user-created recipe editor.
- Background foreground-service notifications for recipe step timers (in-app countdown is sufficient for v1; Whistle Counter already has its foreground service).

### Anti-Goals
- Losing active whistle count or cooking progress when switching tabs.
- Duplicating `BannerAdView` or stacking multiple scaffolds.
- Blocking the user from cooking if they pick a chicken weight outside `minAmount..maxAmount` (warn gently instead).

## Constraints
- Native Android app in Kotlin + Jetpack Compose (`minSdk = 26`, `targetSdk = 36`, `WhistlTheme`).
- No new heavy third-party dependencies required; Android's built-in `org.json` parses bundled recipe JSON files from `assets/recipes/`.
- Keep `recipes/chicken_curry_recipe.json` and `recipes/scaleRecipe.js` as the source of truth for the initial recipe and scaling behavior.

## Approaches Considered

1. **Option 1: Bottom Navigation Bar (`Counter` | `Recipes`) — Chosen**
   - A 2-tab Material 3 `NavigationBar` at the bottom of a shared root `Scaffold`, placed directly above the existing `BannerAdView`.
   - *Trade-off:* Most thumb-friendly for one-handed kitchen use and keeps both tabs' state alive; adds a small amount of vertical chrome above the banner ad.
2. **Option 2: Top Segmented Toggle (`Counter` | `Recipes`) in the Header**
   - A pill toggle next to the "Whistl" title in the top bar.
   - *Trade-off:* Saves vertical space at the bottom, but is harder to reach one-handed while cooking.

**Decision:** The user selected **Option 1 (Bottom Navigation Bar)**.

## Architecture & UX Design

### 1. Navigation & Shared State
- **Root Shell (`WhistlApp` in `MainActivity`):**
  - Owns the top-level `Scaffold` with `bottomBar` containing:
    1. A 2-tab `NavigationBar`: **Counter** (`Icons.Default.Timer` or `Icons.Default.NotificationsActive`) and **Recipes** (`Icons.Default.RestaurantMenu`).
    2. `BannerAdView(modifier = Modifier.navigationBarsPadding())` below the `NavigationBar`.
  - Refactor `WhistleCounterScreen` so it renders its content inside the shared root `Scaffold` (removing its own inner `Scaffold` and `BannerAdView` so there is no double padding or duplicate ad).
- **State Preservation:**
  - `AppSessionRepository.sessionState` continues to hold the Whistle Counter state.
  - A `RecipeSessionState` (held in a repository or top-level state holder above tab switching) preserves the selected recipe, chosen chicken weight (grams), `tbspToTsp` toggle, checked prep ingredients, completed step IDs, and active step timer state across tab switches.

### 2. Recipe Data Model & Scaling Engine (Kotlin)
- **Bundled Assets:** Copy `recipes/chicken_curry_recipe.json` to `android/app/src/main/assets/recipes/chicken_curry_recipe.json`. `RecipeRepository` loads all `.json` files from `assets/recipes/`.
- **Models (`com.whistl.app.recipes`):**
  - `Recipe(id, title, description, baseChicken, ingredients, steps)`
  - `BaseChicken(amount, unit, minAmount, maxAmount)`
  - `Ingredient(id, name, amount, unit, roundTo, group, isBase, note)`
  - `RecipeStep(id, title, text, tip, timerSeconds, whistleCount)` — `whistleCount: Int?` is optional so pan-cooked recipes like Simple & Easy Chicken Curry work as-is while pressure-cooker steps get whistle integration.
- **`RecipeScaler` (port of `recipes/scaleRecipe.js`):**
  - `factor = chickenGrams / baseChicken.amount.toDouble()`
  - Base ingredient (`isBase == true`): rounded to nearest 5 g (`round(chickenGrams / 5.0) * 5`).
  - Other ingredients: `raw = ing.amount * factor`; if `tbspToTsp && unit == "tbsp"`, multiply `raw * 3.0`, set `unit = "tsp"`, `step = 0.25`; round via `max(step, round(raw / step) * step)`.
  - `formatAmount(n)`: formats whole + fractional glyphs (`⅛`, `¼`, `½`, `¾`).
  - `shoppingList`: merges ingredients sharing a `group` (e.g., `salt_1` + `salt_2` -> `salt_total`) for the Prep view.
  - `steps`: interpolates `{ingredient_id}` and `{salt_total}` in `text` and `tip`.
  - `outOfRange`: `chickenGrams < minAmount || chickenGrams > maxAmount`.

### 3. Recipes Tab Flow (3 Stages)

1. **Recipe List (when no recipe is active):**
   - Displays available recipes as cards (initially *Simple & Easy Chicken Curry* with title, description, and base weight). Tapping a card opens the **Prep View**.

2. **Prep View (Before Cooking):**
   - **Chicken Weight Selector:** Slider + quick-select chips (e.g., `500g`, `800g`, `1000g`, `1200g`, `1400g`) and `-50g` / `+50g` buttons.
   - **Out-of-Range Banner:** Shown if `outOfRange` is true (e.g., *"Recommended range is 1000–1400 g; amounts are scaled proportionally."*).
   - **Unit Preference:** Toggle switch for *"Show tbsp as tsp"*.
   - **Scaled Ingredients Checklist:** Lists `shoppingList` items with scaled amounts (and `note` where present). Users can tap ingredients to check them off as they gather them.
   - **Primary CTA:** **"Start Cooking"** button transitions into Cooking Mode.

3. **Cooking Mode (Task-Completing):**
   - **Header & Progress Bar:**
     - Shows recipe title, chosen chicken weight, **"Back to Prep"** action, and a `LinearProgressIndicator` with `"X of Y steps completed"`.
   - **Step Cards (`LazyColumn`):**
     - Each step card displays step number, title, scaled instruction text, optional `tip` box, and a completion checkbox (tapping toggles completion and updates the progress bar).
     - **Inline Timer (when `timerSeconds != null`):** Shows countdown (`MM:SS`) with Start / Pause / Reset buttons.
     - **Cooker Whistle Action (when `whistleCount != null`):** Shows a button (e.g., *"Set $whistleCount Whistles & Start"*).
       - If the Whistle Counter is idle with `currentCount == 0`, tapping resets `AppSessionRepository` (`resetSession()`), sets `targetCount = whistleCount`, triggers the permission check + `startDetectionService()` flow used by `MainActivity`, and switches to the **Counter** tab.
       - *(Builder/architect call)* If `isListening || currentCount > 0`, a confirmation dialog asks whether to replace the active/existing count before resetting and starting, so a stale count never triggers false completion and an active session isn't silently wiped.
   - **Completion Card:** When all steps are completed, displays a completion summary with a button to cook again or return to the recipe list.

## What's Left to the Builder
- Exact spacing, typography weights, card corner radii, and animation transitions within `WhistlTheme`.
- Choice of subtle in-app audio/vibration cue when a step countdown timer finishes.
- Exact layout of the `NavigationBar` icons/labels and recipe card styling.


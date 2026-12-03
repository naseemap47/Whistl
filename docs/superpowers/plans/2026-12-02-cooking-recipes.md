# Cooking Recipes Feature Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a Cooking Recipes feature to Whistl—starting with Simple & Easy Chicken Curry—with pre-cooking ingredient scaling, task-completing steps with progress bar and timers, and two-way switching with the Whistle Counter.

**Architecture:** A shared root `Scaffold` in `MainActivity` hosts a 2-tab Material 3 `NavigationBar` (`Counter` | `Recipes`) above `BannerAdView`, preserving both `AppSessionRepository` (Whistle Counter) and `RecipeSessionRepository` (Recipes) across tab switches. Recipe JSON files live in `assets/recipes/`, parsed with Android's built-in `org.json` and scaled in pure Kotlin (`RecipeScaler`, ported from `recipes/scaleRecipe.js`).

**Tech Stack:** Kotlin, Jetpack Compose (Material 3), `org.json`, JUnit 4, `kotlinx-coroutines-test`, Gradle (`./gradlew testDebugUnitTest`).

**Spec:** [2026-12-02-cooking-recipes-design.md](file:///home/dilu-hamna/Projects/Whistl/docs/superpowers/specs/2026-12-02-cooking-recipes-design.md)

## Global Constraints
- Native Android app in Kotlin + Jetpack Compose (`minSdk = 26`, `targetSdk = 36`, `WhistlTheme`).
- No new third-party dependencies; use Android SDK's built-in `org.json` for JSON parsing.
- Keep `recipes/chicken_curry_recipe.json` and `recipes/scaleRecipe.js` as the source of truth for the initial recipe and scaling behavior.
- Never lose active whistle count or cooking progress when switching tabs.
- Do not duplicate `BannerAdView` or nest `Scaffold`s.
- Warn gently when chicken weight is outside `minAmount..maxAmount`, never block cooking.

## Review Focus
1. **Tiny chicken weight (`chickenGrams <= 0` or `100g`):** `RecipeScaler` clamps non-base rounded amounts to at least `step` (`max(step, ...)`) and handles small weights without `0` or negative values (tested in Task 2).
2. **Fraction carry-over (`0.95` -> `"1"`, `1.95` -> `"2"`):** `formatAmount` increments `whole` when rounded fraction reaches `1.0` (tested in Task 2).
3. **Unknown `{placeholder}` or null `tip` in steps:** `RecipeScaler` leaves unknown tokens or empty safely without throwing (tested in Task 2).
4. **Optional JSON fields (`whistleCount`, `tip`, `note`, `group`, `isBase`, `timerSeconds`):** `RecipeJsonParser` parses recipes cleanly when optional fields are absent (tested in Task 1).
5. **Active/non-zero Whistle Counter handoff:** Tapping "Set N Whistles & Start" when `isListening || currentCount > 0` prompts for confirmation before resetting `AppSessionRepository` and starting (implemented in Task 5).

---

### Task 1: Recipe Models, Asset Bundling & JSON Parser

**Files:**
- Create: `android/app/src/main/assets/recipes/chicken_curry_recipe.json` (copy of `recipes/chicken_curry_recipe.json`)
- Create: `android/app/src/main/java/com/whistl/app/recipes/RecipeModels.kt`
- Create: `android/app/src/main/java/com/whistl/app/recipes/RecipeJsonParser.kt`
- Create: `android/app/src/main/java/com/whistl/app/recipes/RecipeRepository.kt`
- Test: `android/app/src/test/java/com/whistl/app/recipes/RecipeJsonParserTest.kt`

**Interfaces:**
- Produces:
  - `data class Recipe(val id: String, val title: String, val description: String, val baseChicken: BaseChicken, val ingredients: List<Ingredient>, val steps: List<RecipeStep>)`
  - `data class BaseChicken(val amount: Int, val unit: String, val minAmount: Int, val maxAmount: Int)`
  - `data class Ingredient(val id: String, val name: String, val amount: Double, val unit: String, val roundTo: Double = 0.25, val group: String? = null, val isBase: Boolean = false, val note: String? = null)`
  - `data class RecipeStep(val id: Int, val title: String, val text: String, val tip: String? = null, val timerSeconds: Int? = null, val whistleCount: Int? = null)`
  - `data class ScaledIngredient(val id: String, val name: String, val scaledAmount: Double, val unit: String, val display: String, val group: String? = null, val isBase: Boolean = false, val note: String? = null)`
  - `data class ShoppingListItem(val name: String, val display: String, val note: String? = null)`
  - `data class ScaledStep(val id: Int, val title: String, val text: String, val tip: String? = null, val timerSeconds: Int? = null, val whistleCount: Int? = null)`
  - `data class ScaledRecipeResult(val factor: Double, val outOfRange: Boolean, val ingredients: List<ScaledIngredient>, val shoppingList: List<ShoppingListItem>, val steps: List<ScaledStep>)`
  - `object RecipeJsonParser { fun parse(jsonString: String): Recipe }`
  - `class RecipeRepository(private val assetManager: AssetManager) { fun loadRecipes(): List<Recipe> }`

- [ ] **Step 1: Copy `recipes/chicken_curry_recipe.json` into Android assets**

Copy `recipes/chicken_curry_recipe.json` to `android/app/src/main/assets/recipes/chicken_curry_recipe.json`.

- [ ] **Step 2: Write the failing test in `RecipeJsonParserTest.kt`**

```kotlin
package com.whistl.app.recipes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RecipeJsonParserTest {
    @Test
    fun `parses chicken_curry_recipe json accurately`() {
        val json = File("src/main/assets/recipes/chicken_curry_recipe.json").readText()
        val recipe = RecipeJsonParser.parse(json)

        assertEquals("simple-chicken-curry", recipe.id)
        assertEquals("Simple & Easy Chicken Curry", recipe.title)
        assertEquals(1200, recipe.baseChicken.amount)
        assertEquals(1000, recipe.baseChicken.minAmount)
        assertEquals(1400, recipe.baseChicken.maxAmount)
        assertEquals(15, recipe.ingredients.size)
        assertTrue(recipe.ingredients.first().isBase)
        assertEquals(9, recipe.steps.size)
        assertEquals(60, recipe.steps[3].timerSeconds)
        assertNull(recipe.steps[0].whistleCount)
    }

    @Test
    fun `parses optional whistleCount when present and omits missing optional fields`() {
        val json = """
            {
              "id": "dal",
              "title": "Simple Dal",
              "description": "Quick pressure cooker dal.",
              "baseChicken": { "amount": 500, "unit": "g", "minAmount": 300, "maxAmount": 800 },
              "ingredients": [
                { "id": "chicken", "name": "Base", "amount": 500, "unit": "g", "isBase": true }
              ],
              "steps": [
                { "id": 1, "title": "Cook", "text": "Cook for 3 whistles.", "whistleCount": 3 }
              ]
            }
        """.trimIndent()
        val recipe = RecipeJsonParser.parse(json)
        assertEquals(3, recipe.steps.single().whistleCount)
        assertNull(recipe.steps.single().tip)
        assertNull(recipe.steps.single().timerSeconds)
    }
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `cd android && ./gradlew testDebugUnitTest --tests "com.whistl.app.recipes.RecipeJsonParserTest"`
Expected: FAIL with unresolved reference `RecipeJsonParser`.

- [ ] **Step 4: Implement `RecipeModels.kt`, `RecipeJsonParser.kt`, and `RecipeRepository.kt`**

Create `RecipeModels.kt` with the exact data classes in **Interfaces**, `RecipeJsonParser.kt` using `org.json.JSONObject` (using `optString`/`takeIf { it.isNotEmpty() }` and `has(...) && !isNull(...)` for optional `Int?`/`String?` fields), and `RecipeRepository.kt` listing `recipes/` in `AssetManager`, sorting by file name, and parsing each `.json` file.

- [ ] **Step 5: Run test to verify it passes**

Run: `cd android && ./gradlew testDebugUnitTest --tests "com.whistl.app.recipes.RecipeJsonParserTest"`
Expected: PASS (2 tests).

- [ ] **Step 6: Commit**

```bash
git add android/app/src/main/assets/recipes/chicken_curry_recipe.json \
        android/app/src/main/java/com/whistl/app/recipes/RecipeModels.kt \
        android/app/src/main/java/com/whistl/app/recipes/RecipeJsonParser.kt \
        android/app/src/main/java/com/whistl/app/recipes/RecipeRepository.kt \
        android/app/src/test/java/com/whistl/app/recipes/RecipeJsonParserTest.kt
git commit -m "feat(recipes): add recipe models, asset, and JSON parser"
```

---

### Task 2: RecipeScaler (Kotlin Port of `scaleRecipe.js`)

**Files:**
- Create: `android/app/src/main/java/com/whistl/app/recipes/RecipeScaler.kt`
- Test: `android/app/src/test/java/com/whistl/app/recipes/RecipeScalerTest.kt`

**Interfaces:**
- Consumes: `Recipe`, `BaseChicken`, `Ingredient`, `RecipeStep`, `ScaledIngredient`, `ShoppingListItem`, `ScaledStep`, `ScaledRecipeResult` (from Task 1)
- Produces:
  - `object RecipeScaler { fun formatAmount(n: Double): String; fun scaleRecipe(recipe: Recipe, chickenGrams: Int, tbspToTsp: Boolean = false): ScaledRecipeResult }`

- [ ] **Step 1: Write the failing tests in `RecipeScalerTest.kt`**

```kotlin
package com.whistl.app.recipes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RecipeScalerTest {
    private val chickenCurry by lazy {
        RecipeJsonParser.parse(File("src/main/assets/recipes/chicken_curry_recipe.json").readText())
    }

    @Test
    fun `formatAmount formats whole numbers and Unicode fractions`() {
        assertEquals("3", RecipeScaler.formatAmount(3.0))
        assertEquals("½", RecipeScaler.formatAmount(0.5))
        assertEquals("1¼", RecipeScaler.formatAmount(1.25))
        assertEquals("⅛", RecipeScaler.formatAmount(0.125))
        assertEquals("1", RecipeScaler.formatAmount(0.95))
        assertEquals("2", RecipeScaler.formatAmount(1.95))
    }

    @Test
    fun `scales chicken curry down to 800g with outOfRange true and merged salt`() {
        val result = RecipeScaler.scaleRecipe(chickenCurry, 800)

        assertTrue(result.outOfRange)
        assertEquals("800 g", result.ingredients.first { it.isBase }.display)
        assertEquals("2¾ tbsp", result.ingredients.first { it.id == "oil" }.display)
        // salt_1 (1 * 800/1200 = 0.67 -> 0.75) + salt_2 (0.5 * 800/1200 = 0.33 -> 0.25) = 1 tsp
        val saltInShoppingList = result.shoppingList.single { it.name == "Salt" }
        assertEquals("1 tsp", saltInShoppingList.display)
        assertTrue(result.steps[4].text.contains("total salt: 1 tsp"))
    }

    @Test
    fun `converts tbsp to tsp when tbspToTsp is true`() {
        val result = RecipeScaler.scaleRecipe(chickenCurry, 1200, tbspToTsp = true)
        assertFalse(result.outOfRange)
        val oil = result.ingredients.first { it.id == "oil" }
        assertEquals("tsp", oil.unit)
        assertEquals("12 tsp", oil.display)
    }

    @Test
    fun `clamps tiny weights to step and ignores unknown placeholders safely`() {
        val result = RecipeScaler.scaleRecipe(chickenCurry, 50)
        assertTrue(result.ingredients.filterNot { it.isBase }.all { it.scaledAmount > 0.0 })
        // Step with null tip stays null; unknown placeholder does not throw
        val customRecipe = chickenCurry.copy(
            steps = listOf(RecipeStep(1, "Test", "Use {unknown} safely", tip = null))
        )
        val customResult = RecipeScaler.scaleRecipe(customRecipe, 1200)
        assertEquals("Use  safely", customResult.steps.single().text)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `cd android && ./gradlew testDebugUnitTest --tests "com.whistl.app.recipes.RecipeScalerTest"`
Expected: FAIL with unresolved reference `RecipeScaler`.

- [ ] **Step 3: Implement `RecipeScaler.kt`**

Port `recipes/scaleRecipe.js` faithfully:
- `FRACTIONS = mapOf(0.125 to "⅛", 0.25 to "¼", 0.5 to "½", 0.75 to "¾")`.
- `roundTo(value, step) = max(step, round(value / step) * step)`.
- `formatAmount(n)` handles `whole = floor(n + 1e-9).toInt()`, `frac = round((n - whole) * 8.0) / 8.0`, carry-over when `frac == 1.0`.
- `scaleRecipe(recipe, chickenGrams, tbspToTsp)`: scales base chicken to nearest 5 g, converts `tbsp` -> `tsp` (`* 3.0`, `step = 0.25`) before rounding when `tbspToTsp == true`, builds `salt_total` and `shoppingList`, and replaces `\{(\w+)\}` tokens in `step.text` and `step.tip`.

- [ ] **Step 4: Run test to verify it passes**

Run: `cd android && ./gradlew testDebugUnitTest --tests "com.whistl.app.recipes.RecipeScalerTest"`
Expected: PASS (4 tests).

- [ ] **Step 5: Commit**

```bash
git add android/app/src/main/java/com/whistl/app/recipes/RecipeScaler.kt \
        android/app/src/test/java/com/whistl/app/recipes/RecipeScalerTest.kt
git commit -m "feat(recipes): port scaleRecipe.js to Kotlin RecipeScaler"
```

---

### Task 3: Recipe Session State & Step Timer Controller

**Files:**
- Create: `android/app/src/main/java/com/whistl/app/recipes/RecipeSessionRepository.kt`
- Test: `android/app/src/test/java/com/whistl/app/recipes/RecipeSessionRepositoryTest.kt`

**Interfaces:**
- Consumes: `Recipe`, `ScaledRecipeResult`, `RecipeScaler` (from Tasks 1-2)
- Produces:
  - `enum class RecipeStage { LIST, PREP, COOKING }`
  - `data class RecipeSessionState(val stage: RecipeStage = RecipeStage.LIST, val selectedRecipe: Recipe? = null, val chickenGrams: Int = 1200, val tbspToTsp: Boolean = false, val scaledRecipe: ScaledRecipeResult? = null, val checkedIngredientNames: Set<String> = emptySet(), val completedStepIds: Set<Int> = emptySet(), val activeTimerStepId: Int? = null, val remainingSeconds: Int = 0, val isTimerRunning: Boolean = false)`
  - `class RecipeSessionRepository { val state: StateFlow<RecipeSessionState>; fun selectRecipe(recipe: Recipe); fun backToList(); fun setChickenGrams(grams: Int); fun toggleTbspToTsp(); fun toggleIngredientChecked(name: String); fun startCooking(); fun backToPrep(); fun toggleStepCompleted(stepId: Int); fun resetCooking(); fun startStepTimer(stepId: Int, durationSeconds: Int); fun pauseStepTimer(); fun resetStepTimer(stepId: Int, durationSeconds: Int); fun tickTimer() }`

- [ ] **Step 1: Write the failing tests in `RecipeSessionRepositoryTest.kt`**

```kotlin
package com.whistl.app.recipes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RecipeSessionRepositoryTest {
    private val chickenCurry by lazy {
        RecipeJsonParser.parse(File("src/main/assets/recipes/chicken_curry_recipe.json").readText())
    }

    @Test
    fun `selectRecipe enters PREP with base weight and scaled recipe`() {
        val repo = RecipeSessionRepository()
        repo.selectRecipe(chickenCurry)

        val s = repo.state.value
        assertEquals(RecipeStage.PREP, s.stage)
        assertEquals(1200, s.chickenGrams)
        assertNotNull(s.scaledRecipe)
    }

    @Test
    fun `startCooking and toggleStepCompleted tracks progress and resets cleanly`() {
        val repo = RecipeSessionRepository()
        repo.selectRecipe(chickenCurry)
        repo.setChickenGrams(800)
        repo.startCooking()

        assertEquals(RecipeStage.COOKING, repo.state.value.stage)
        repo.toggleStepCompleted(1)
        repo.toggleStepCompleted(2)
        assertEquals(setOf(1, 2), repo.state.value.completedStepIds)

        repo.toggleStepCompleted(1)
        assertEquals(setOf(2), repo.state.value.completedStepIds)

        repo.resetCooking()
        assertTrue(repo.state.value.completedStepIds.isEmpty())
    }

    @Test
    fun `tickTimer counts down and stops at zero`() {
        val repo = RecipeSessionRepository()
        repo.selectRecipe(chickenCurry)
        repo.startStepTimer(stepId = 4, durationSeconds = 2)
        assertTrue(repo.state.value.isTimerRunning)

        repo.tickTimer()
        assertEquals(1, repo.state.value.remainingSeconds)
        assertTrue(repo.state.value.isTimerRunning)

        repo.tickTimer()
        assertEquals(0, repo.state.value.remainingSeconds)
        assertFalse(repo.state.value.isTimerRunning)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `cd android && ./gradlew testDebugUnitTest --tests "com.whistl.app.recipes.RecipeSessionRepositoryTest"`
Expected: FAIL with unresolved reference `RecipeSessionRepository`.

- [ ] **Step 3: Implement `RecipeSessionRepository.kt`**

Implement `RecipeStage`, `RecipeSessionState`, and `RecipeSessionRepository` backed by `MutableStateFlow`. Ensure `setChickenGrams` clamps `grams` to a safe minimum (e.g., `coerceIn(100, 5000)`) and recomputes `scaledRecipe` via `RecipeScaler.scaleRecipe(...)`. Ensure `startStepTimer` preserves `remainingSeconds` if resuming the same `stepId` when `remainingSeconds > 0`, or initializes to `durationSeconds` for a new step or finished timer.

- [ ] **Step 4: Run test to verify it passes**

Run: `cd android && ./gradlew testDebugUnitTest --tests "com.whistl.app.recipes.RecipeSessionRepositoryTest"`
Expected: PASS (3 tests).

- [ ] **Step 5: Commit**

```bash
git add android/app/src/main/java/com/whistl/app/recipes/RecipeSessionRepository.kt \
        android/app/src/test/java/com/whistl/app/recipes/RecipeSessionRepositoryTest.kt
git commit -m "feat(recipes): add RecipeSessionRepository for prep, cooking, and timer state"
```

---

### Task 4: Recipes UI (List, Prep Screen, Cooking Mode Screen)

**Files:**
- Create: `android/app/src/main/java/com/whistl/app/ui/recipes/RecipesScreen.kt`

**Interfaces:**
- Consumes: `Recipe`, `RecipeSessionState`, `RecipeStage`, `ScaledRecipeResult`, `ShoppingListItem`, `ScaledStep` (from Tasks 1-3)
- Produces:
  - `@Composable fun RecipesScreen(recipes: List<Recipe>, state: RecipeSessionState, onSelectRecipe: (Recipe) -> Unit, onBackToList: () -> Unit, onChickenGramsChange: (Int) -> Unit, onToggleTbspToTsp: () -> Unit, onToggleIngredientChecked: (String) -> Unit, onStartCooking: () -> Unit, onBackToPrep: () -> Unit, onToggleStepCompleted: (Int) -> Unit, onResetCooking: () -> Unit, onStartStepTimer: (Int, Int) -> Unit, onPauseStepTimer: () -> Unit, onResetStepTimer: (Int, Int) -> Unit, onStartWhistlesFromStep: (Int) -> Unit, modifier: Modifier = Modifier)`

- [ ] **Step 1: Implement `RecipesScreen.kt` with 3 stage views (`LIST`, `PREP`, `COOKING`)**

Build the three views cleanly in `RecipesScreen.kt` (using small private composables `RecipeListView`, `RecipePrepView`, `RecipeCookingView`):
1. `RecipeListView`: Top header ("Recipes"), cards for each `Recipe` showing title, description, and base weight (`1200 g`).
2. `RecipePrepView`:
   - Back button to `LIST` + recipe title.
   - Chicken weight card: current weight in grams, `-50g` / `+50g` buttons, `Slider` (`250f..2500f`), quick preset chips (`500g`, `800g`, `1000g`, `1200g`, `1400g`).
   - Out-of-range warning card when `scaledRecipe.outOfRange` is true (shows `minAmount..maxAmount` recommended range).
   - `Switch` row: `"Show tbsp as tsp"`.
   - Scaled ingredients checklist (`shoppingList`), showing `display`, `name`, optional `note`, and check-off toggle.
   - Primary `"Start Cooking"` button at the bottom.
3. `RecipeCookingView`:
   - Header with recipe title, `"Prep"` button, `"Reset"` button, and `LinearProgressIndicator` showing `completedStepIds.size / steps.size` with `"X of Y steps completed"`.
   - `LazyColumn` of step cards: step number badge, title, scaled instruction text, optional `tip` callout, and completion checkbox/toggle.
   - Inline timer row when `step.timerSeconds != null`: formatted `MM:SS` countdown + Play/Pause/Reset controls.
   - Cooker whistle button when `step.whistleCount != null`: `"Set ${step.whistleCount} Whistles & Start"` calling `onStartWhistlesFromStep(step.whistleCount)`.
   - Completion card when all steps are checked off, with `"Cook Again"` (`onResetCooking`) and `"All Recipes"` (`onBackToList`).

- [ ] **Step 2: Verify compilation**

Run: `cd android && ./gradlew compileDebugKotlin`
Expected: `BUILD SUCCESSFUL` with no errors.

- [ ] **Step 3: Commit**

```bash
git add android/app/src/main/java/com/whistl/app/ui/recipes/RecipesScreen.kt
git commit -m "feat(recipes): add RecipesScreen with prep, progress bar, timers, and whistle action"
```

---

### Task 5: Root Bottom Navigation & Whistle Counter Handoff

**Files:**
- Modify: `android/app/src/main/java/com/whistl/app/ui/WhistleCounterScreen.kt:60-85`
- Modify: `android/app/src/main/java/com/whistl/app/ui/MainActivity.kt:47-96`

**Interfaces:**
- Consumes: `RecipesScreen`, `RecipeRepository`, `RecipeSessionRepository`, `AppSessionRepository`
- Produces:
  - `WhistleCounterScreen` refactored to accept `modifier: Modifier = Modifier` and render its content without an inner `Scaffold` or `BannerAdView` (since `MainActivity` owns the shared root `Scaffold`).
  - `MainActivity` hosting `WhistlTab { COUNTER, RECIPES }`, 2-tab `NavigationBar` + `BannerAdView` in `Scaffold.bottomBar`, `LaunchedEffect` timer ticker for `RecipeSessionRepository.tickTimer()`, and whistle handoff confirmation dialog when `state.isListening || state.currentCount > 0`.

- [ ] **Step 1: Refactor `WhistleCounterScreen.kt` to remove inner `Scaffold` and `BannerAdView`**

Add `modifier: Modifier = Modifier` to `WhistleCounterScreen(...)`. Replace the outer `Scaffold(containerColor = ..., bottomBar = { BannerAdView(...) }) { padding -> ... }` with a `Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))` wrapping the main `Column` and the `"Cooker Ready!"` `AlertDialog`.

- [ ] **Step 2: Update `MainActivity.kt` with shared `Scaffold`, `NavigationBar`, timer ticker, and whistle handoff**

In `MainActivity.kt`:
- Remember `recipes = remember { RecipeRepository(assets).loadRecipes() }` and `recipeRepo = remember { RecipeSessionRepository() }`.
- Collect `recipeState by recipeRepo.state.collectAsState()`.
- Run a `LaunchedEffect(recipeState.isTimerRunning)` loop calling `delay(1000L); recipeRepo.tickTimer()` while `isTimerRunning` is true.
- Track `selectedTab` (`COUNTER` vs `RECIPES`) with `rememberSaveable` and `pendingWhistleTarget: Int?` for confirmation when `state.isListening || state.currentCount > 0`.
- Helper `launchWhistlesFromRecipe(count: Int)`:
  1. `AppSessionRepository.resetSession()`
  2. `AppSessionRepository.updateState { it.copy(targetCount = count) }`
  3. `checkAndRequestPermissions()`
  4. `selectedTab = WhistlTab.COUNTER`
- Root `Scaffold(bottomBar = { Column(Modifier.navigationBarsPadding()) { NavigationBar { ... }; BannerAdView() } })` switching between `WhistleCounterScreen` and `RecipesScreen`.
- Confirmation `AlertDialog` when `pendingWhistleTarget != null` asking `"Replace active whistle count?"` before calling `launchWhistlesFromRecipe`.

- [ ] **Step 3: Run all unit tests and compile debug APK**

Run: `cd android && ./gradlew testDebugUnitTest assembleDebug`
Expected: `BUILD SUCCESSFUL` and all unit tests pass.

- [ ] **Step 4: Commit**

```bash
git add android/app/src/main/java/com/whistl/app/ui/WhistleCounterScreen.kt \
        android/app/src/main/java/com/whistl/app/ui/MainActivity.kt
git commit -m "feat(nav): add bottom navigation and recipe-to-whistle-counter handoff"
```


package com.whistl.app.recipes

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Active UI stage within the recipe browsing, prep, and cooking flow. */
enum class RecipeStage {
    LIST,
    PREP,
    COOKING
}

/** Immutable snapshot of the active recipe selection, scaling, checklist, and timer state. */
data class RecipeSessionState(
    val stage: RecipeStage = RecipeStage.LIST,
    val selectedRecipe: Recipe? = null,
    val chickenGrams: Int = 1200,
    val tbspToTsp: Boolean = false,
    val scaledRecipe: ScaledRecipeResult? = null,
    val checkedIngredientNames: Set<String> = emptySet(),
    val completedStepIds: Set<Int> = emptySet(),
    val activeTimerStepId: Int? = null,
    val remainingSeconds: Int = 0,
    val isTimerRunning: Boolean = false
)

/** Manages in-memory recipe session state, scaling parameters, checklists, and step timer state. */
class RecipeSessionRepository {

    private val _state = MutableStateFlow(RecipeSessionState())
    val state: StateFlow<RecipeSessionState> = _state.asStateFlow()

    /** Selects [recipe] and enters the prep stage scaled to the recipe's base chicken weight. */
    fun selectRecipe(recipe: Recipe) {
        val baseGrams = recipe.baseChicken.amount.coerceIn(MIN_CHICKEN_GRAMS, MAX_CHICKEN_GRAMS)
        _state.value = RecipeSessionState(
            stage = RecipeStage.PREP,
            selectedRecipe = recipe,
            chickenGrams = baseGrams,
            scaledRecipe = RecipeScaler.scaleRecipe(recipe, baseGrams, tbspToTsp = false)
        )
    }

    /** Returns to the recipe list and clears the active recipe session and timer state. */
    fun backToList() {
        _state.value = RecipeSessionState()
    }

    /** Updates the target chicken weight (clamped to safe bounds) and recomputes the scaled recipe. */
    fun setChickenGrams(grams: Int) {
        val clamped = grams.coerceIn(MIN_CHICKEN_GRAMS, MAX_CHICKEN_GRAMS)
        _state.update { current ->
            current.copy(
                chickenGrams = clamped,
                scaledRecipe = rescale(current.selectedRecipe, clamped, current.tbspToTsp)
            )
        }
    }

    /** Toggles tablespoon-to-teaspoon conversion and recomputes the scaled recipe. */
    fun toggleTbspToTsp() {
        _state.update { current ->
            val nextTbspToTsp = !current.tbspToTsp
            current.copy(
                tbspToTsp = nextTbspToTsp,
                scaledRecipe = rescale(current.selectedRecipe, current.chickenGrams, nextTbspToTsp)
            )
        }
    }

    /** Toggles the checked state of a shopping/prep ingredient by [name]. */
    fun toggleIngredientChecked(name: String) {
        _state.update { current ->
            current.copy(checkedIngredientNames = current.checkedIngredientNames.toggle(name))
        }
    }

    /** Advances from prep to the step-by-step cooking stage when a recipe is selected. */
    fun startCooking() {
        _state.update { current ->
            if (current.selectedRecipe == null) current else current.copy(stage = RecipeStage.COOKING)
        }
    }

    /** Returns from cooking back to the prep stage while preserving session state. */
    fun backToPrep() {
        _state.update { current ->
            if (current.selectedRecipe == null) current else current.copy(stage = RecipeStage.PREP)
        }
    }

    /** Toggles completion status for the step identified by [stepId]. */
    fun toggleStepCompleted(stepId: Int) {
        _state.update { current ->
            current.copy(completedStepIds = current.completedStepIds.toggle(stepId))
        }
    }

    /** Clears completed steps and resets any active step timer. */
    fun resetCooking() {
        _state.update { current ->
            current.copy(
                completedStepIds = emptySet(),
                activeTimerStepId = null,
                remainingSeconds = 0,
                isTimerRunning = false
            )
        }
    }

    /** Starts or resumes the countdown timer for [stepId] with [durationSeconds]. */
    fun startStepTimer(stepId: Int, durationSeconds: Int) {
        _state.update { current ->
            val nextRemaining = if (current.activeTimerStepId == stepId && current.remainingSeconds > 0) {
                current.remainingSeconds
            } else {
                durationSeconds.coerceAtLeast(0)
            }
            current.copy(
                activeTimerStepId = stepId,
                remainingSeconds = nextRemaining,
                isTimerRunning = nextRemaining > 0
            )
        }
    }

    /** Pauses the currently active step timer while preserving remaining seconds. */
    fun pauseStepTimer() {
        _state.update { current ->
            current.copy(isTimerRunning = false)
        }
    }

    /** Resets the timer for [stepId] to [durationSeconds] in a paused state. */
    fun resetStepTimer(stepId: Int, durationSeconds: Int) {
        _state.update { current ->
            current.copy(
                activeTimerStepId = stepId,
                remainingSeconds = durationSeconds.coerceAtLeast(0),
                isTimerRunning = false
            )
        }
    }

    /** Advances the running timer by one second and stops it automatically at zero. */
    fun tickTimer() {
        _state.update { current ->
            if (!current.isTimerRunning) return@update current
            val nextRemaining = (current.remainingSeconds - 1).coerceAtLeast(0)
            current.copy(
                remainingSeconds = nextRemaining,
                isTimerRunning = nextRemaining > 0
            )
        }
    }

    private fun rescale(
        recipe: Recipe?,
        chickenGrams: Int,
        tbspToTsp: Boolean
    ): ScaledRecipeResult? = recipe?.let {
        RecipeScaler.scaleRecipe(it, chickenGrams, tbspToTsp = tbspToTsp)
    }

    private fun <T> Set<T>.toggle(item: T): Set<T> =
        if (item in this) this - item else this + item

    private companion object {
        const val MIN_CHICKEN_GRAMS = 100
        const val MAX_CHICKEN_GRAMS = 5000
    }
}

/** Process-scoped holder preserving [RecipeSessionRepository] across configuration changes. */
object RecipeSessionHolder {
    val repository = RecipeSessionRepository()
}

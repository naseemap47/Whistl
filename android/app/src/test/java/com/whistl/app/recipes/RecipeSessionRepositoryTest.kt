package com.whistl.app.recipes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    @Test
    fun `setChickenGrams clamps bounds and toggleTbspToTsp rescales`() {
        val repo = RecipeSessionRepository()
        repo.selectRecipe(chickenCurry)

        repo.setChickenGrams(20)
        assertEquals(100, repo.state.value.chickenGrams)

        repo.setChickenGrams(9000)
        assertEquals(5000, repo.state.value.chickenGrams)

        repo.setChickenGrams(1200)
        repo.toggleTbspToTsp()
        assertTrue(repo.state.value.tbspToTsp)
        val oil = repo.state.value.scaledRecipe?.ingredients?.first { it.id == "oil" }
        assertEquals("tsp", oil?.unit)
        assertEquals("12 tsp", oil?.display)
    }

    @Test
    fun `navigation, ingredient checks, and timer pause resume reset work as expected`() {
        val repo = RecipeSessionRepository()
        // Guards: cannot enter COOKING or PREP without a selected recipe
        repo.startCooking()
        assertEquals(RecipeStage.LIST, repo.state.value.stage)

        repo.selectRecipe(chickenCurry)
        repo.toggleIngredientChecked("Salt")
        assertEquals(setOf("Salt"), repo.state.value.checkedIngredientNames)
        repo.toggleIngredientChecked("Salt")
        assertTrue(repo.state.value.checkedIngredientNames.isEmpty())

        repo.startCooking()
        assertEquals(RecipeStage.COOKING, repo.state.value.stage)
        repo.backToPrep()
        assertEquals(RecipeStage.PREP, repo.state.value.stage)

        // Pause and resume same step preserves remainingSeconds
        repo.startStepTimer(stepId = 3, durationSeconds = 10)
        repo.tickTimer()
        assertEquals(9, repo.state.value.remainingSeconds)
        repo.pauseStepTimer()
        assertFalse(repo.state.value.isTimerRunning)
        repo.tickTimer() // no-op while paused
        assertEquals(9, repo.state.value.remainingSeconds)

        repo.startStepTimer(stepId = 3, durationSeconds = 10)
        assertEquals(9, repo.state.value.remainingSeconds)
        assertTrue(repo.state.value.isTimerRunning)

        // Starting a different step resets duration
        repo.startStepTimer(stepId = 4, durationSeconds = 20)
        assertEquals(4, repo.state.value.activeTimerStepId)
        assertEquals(20, repo.state.value.remainingSeconds)

        repo.resetStepTimer(stepId = 4, durationSeconds = 20)
        assertFalse(repo.state.value.isTimerRunning)
        assertEquals(20, repo.state.value.remainingSeconds)

        repo.backToList()
        assertEquals(RecipeStage.LIST, repo.state.value.stage)
        assertNull(repo.state.value.selectedRecipe)
        assertNull(repo.state.value.scaledRecipe)
        assertNull(repo.state.value.activeTimerStepId)
    }

    @Test
    fun `completeCurrentAndNext, previousStep, and goToStep navigate focus steps`() {
        val repo = RecipeSessionRepository()
        repo.selectRecipe(chickenCurry)
        repo.startCooking()

        assertEquals(0, repo.state.value.currentStepIndex)
        assertFalse(repo.state.value.isCompleted)

        repo.completeCurrentAndNext()
        assertEquals(1, repo.state.value.currentStepIndex)
        assertEquals(setOf(1), repo.state.value.completedStepIds)

        repo.previousStep()
        assertEquals(0, repo.state.value.currentStepIndex)

        repo.goToStep(7)
        assertEquals(7, repo.state.value.currentStepIndex)

        repo.completeCurrentAndNext()
        assertTrue(repo.state.value.isCompleted)
        assertTrue(8 in repo.state.value.completedStepIds)

        repo.previousStep()
        assertFalse(repo.state.value.isCompleted)
        assertEquals(7, repo.state.value.currentStepIndex)

        repo.resetCooking()
        assertEquals(0, repo.state.value.currentStepIndex)
        assertFalse(repo.state.value.isCompleted)
        assertTrue(repo.state.value.completedStepIds.isEmpty())
    }
}

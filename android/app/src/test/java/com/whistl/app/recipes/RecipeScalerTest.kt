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

    @Test
    fun `extracts step ingredients and highlighted measurements for focus view`() {
        val result = RecipeScaler.scaleRecipe(chickenCurry, 1200)
        val step2 = result.steps[1] // onion, green_chilli, ginger_garlic_paste
        assertEquals(3, step2.ingredients.size)
        assertEquals("Onions (sliced)", step2.ingredients[0].name)
        assertEquals("4", step2.ingredients[0].display)
        assertEquals("2 tbsp", step2.ingredients[2].display)
        assertTrue("2 tbsp" in step2.highlightedMeasurements)
    }
}


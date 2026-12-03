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
        assertEquals(8, recipe.steps.size)
        assertEquals(60, recipe.steps[3].timerSeconds)
        assertEquals(1, recipe.steps[5].whistleCount)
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


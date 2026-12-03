package com.whistl.app.recipes

/** Complete recipe definition parsed from bundled JSON assets. */
data class Recipe(
    val id: String,
    val title: String,
    val description: String,
    val baseChicken: BaseChicken,
    val ingredients: List<Ingredient>,
    val steps: List<RecipeStep>
)

/** Reference base ingredient quantity and supported scaling bounds for a recipe. */
data class BaseChicken(
    val amount: Int,
    val unit: String,
    val minAmount: Int,
    val maxAmount: Int
)

/** Single recipe ingredient with rounding granularity and optional grouping/notes. */
data class Ingredient(
    val id: String,
    val name: String,
    val amount: Double,
    val unit: String,
    val roundTo: Double = 0.25,
    val group: String? = null,
    val isBase: Boolean = false,
    val note: String? = null
)

/** Cooking instruction step with optional tip, countdown timer, or whistle count. */
data class RecipeStep(
    val id: Int,
    val title: String,
    val text: String,
    val tip: String? = null,
    val timerSeconds: Int? = null,
    val whistleCount: Int? = null
)

/** Ingredient scaled to the active target quantity with a formatted display string. */
data class ScaledIngredient(
    val id: String,
    val name: String,
    val scaledAmount: Double,
    val unit: String,
    val display: String,
    val group: String? = null,
    val isBase: Boolean = false,
    val note: String? = null
)

/** Consolidated shopping list entry produced by combining grouped ingredients. */
data class ShoppingListItem(
    val name: String,
    val display: String,
    val note: String? = null
)

/** Ingredient and scaled measurement referenced in a single cooking step. */
data class StepIngredient(
    val name: String,
    val display: String
)

/** Cooking instruction step with ingredient placeholders resolved for the scaled recipe. */
data class ScaledStep(
    val id: Int,
    val title: String,
    val text: String,
    val tip: String? = null,
    val timerSeconds: Int? = null,
    val whistleCount: Int? = null,
    val ingredients: List<StepIngredient> = emptyList(),
    val highlightedMeasurements: List<String> = emptyList()
)

/** Full scaled output containing factor, range status, ingredients, shopping list, and steps. */
data class ScaledRecipeResult(
    val factor: Double,
    val outOfRange: Boolean,
    val ingredients: List<ScaledIngredient>,
    val shoppingList: List<ShoppingListItem>,
    val steps: List<ScaledStep>
)


package com.whistl.app.recipes

import kotlin.math.floor
import kotlin.math.max

/** Scales recipe quantities, resolves step placeholders, and builds consolidated shopping lists. */
object RecipeScaler {

    private val FRACTIONS = mapOf(
        0.125 to "⅛",
        0.25 to "¼",
        0.5 to "½",
        0.75 to "¾"
    )

    private val PLACEHOLDER_REGEX = Regex("""\{(\w+)\}""")

    /** Formats a numeric ingredient amount using Unicode fractions rounded to the nearest eighth. */
    fun formatAmount(n: Double): String {
        val whole = floor(n + 1e-9).toInt()
        val frac = Math.round((n - whole) * 8.0) / 8.0
        if (frac == 0.0) return whole.toString()
        if (frac == 1.0) return (whole + 1).toString()
        val f = FRACTIONS[frac] ?: frac.toString().drop(1)
        return if (whole > 0) "$whole$f" else f
    }

    /** Scales [recipe] for [chickenGrams] of base chicken, optionally converting tbsp to tsp. */
    fun scaleRecipe(
        recipe: Recipe,
        chickenGrams: Int,
        tbspToTsp: Boolean = false
    ): ScaledRecipeResult {
        val baseGrams = recipe.baseChicken.amount
        val factor = chickenGrams.toDouble() / baseGrams

        val ingredients = recipe.ingredients.map { ing ->
            if (ing.isBase) {
                val grams = (Math.round(chickenGrams / 5.0) * 5).toInt()
                ScaledIngredient(
                    id = ing.id,
                    name = ing.name,
                    scaledAmount = grams.toDouble(),
                    unit = ing.unit,
                    display = "$grams g",
                    group = ing.group,
                    isBase = ing.isBase,
                    note = ing.note
                )
            } else {
                var raw = ing.amount * factor
                var unit = ing.unit
                var step = if (ing.roundTo > 0.0) ing.roundTo else 0.25
                if (tbspToTsp && unit == "tbsp") {
                    raw *= 3.0 // convert before rounding so we don't round twice
                    unit = "tsp"
                    step = 0.25
                }
                val scaledAmount = roundTo(raw, step)
                ScaledIngredient(
                    id = ing.id,
                    name = ing.name,
                    scaledAmount = scaledAmount,
                    unit = unit,
                    display = formatWithUnit(scaledAmount, unit),
                    group = ing.group,
                    isBase = ing.isBase,
                    note = ing.note
                )
            }
        }

        val byId = ingredients.associateBy { it.id }
        val saltTotal = ingredients
            .filter { it.group == "salt" }
            .sumOf { it.scaledAmount }
        val tokens = mapOf("salt_total" to formatWithUnit(saltTotal, "tsp"))

        fun render(text: String): String =
            PLACEHOLDER_REGEX.replace(text) { match ->
                val id = match.groupValues[1]
                tokens[id] ?: byId[id]?.display ?: ""
            }

        val steps = recipe.steps.map { step ->
            val stepTokens = PLACEHOLDER_REGEX.findAll(step.text)
                .map { it.groupValues[1] }
                .distinct()
                .toList()
            val stepIngredients = stepTokens.mapNotNull { id ->
                byId[id]?.let { StepIngredient(name = it.name, display = it.display) }
            }
            val highlightedMeasurements = stepTokens
                .mapNotNull { id -> tokens[id] ?: byId[id]?.display }
                .distinct()
                .sortedByDescending { it.length }

            ScaledStep(
                id = step.id,
                title = step.title,
                text = render(step.text),
                tip = step.tip?.takeIf { it.isNotEmpty() }?.let(::render),
                timerSeconds = step.timerSeconds,
                whistleCount = step.whistleCount,
                ingredients = stepIngredients,
                highlightedMeasurements = highlightedMeasurements
            )
        }

        val shoppingList = buildShoppingList(ingredients, tokens)

        return ScaledRecipeResult(
            factor = factor,
            outOfRange = chickenGrams < recipe.baseChicken.minAmount ||
                chickenGrams > recipe.baseChicken.maxAmount,
            ingredients = ingredients,
            shoppingList = shoppingList,
            steps = steps
        )
    }

    private fun buildShoppingList(
        ingredients: List<ScaledIngredient>,
        tokens: Map<String, String>
    ): List<ShoppingListItem> = buildList {
        val seenGroups = mutableSetOf<String>()
        for (ing in ingredients) {
            val group = ing.group
            if (group != null) {
                if (!seenGroups.add(group)) continue
                val totalDisplay = tokens["${group}_total"]
                    ?: formatWithUnit(
                        ingredients.filter { it.group == group }.sumOf { it.scaledAmount },
                        ing.unit
                    )
                add(ShoppingListItem(name = ing.name, display = totalDisplay))
            } else {
                add(ShoppingListItem(name = ing.name, display = ing.display, note = ing.note))
            }
        }
    }

    private fun roundTo(value: Double, step: Double): Double =
        max(step, Math.round(value / step) * step)

    private fun formatWithUnit(amount: Double, unit: String): String =
        if (unit.isNotEmpty()) "${formatAmount(amount)} $unit" else formatAmount(amount)
}


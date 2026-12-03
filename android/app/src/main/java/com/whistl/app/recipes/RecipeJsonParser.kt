package com.whistl.app.recipes

import org.json.JSONArray
import org.json.JSONObject

/** Parses bundled recipe JSON payloads into [Recipe] domain models. */
object RecipeJsonParser {

    /** Parses a JSON string representing a single recipe into a [Recipe]. */
    fun parse(jsonString: String): Recipe {
        val root = JSONObject(jsonString)
        return Recipe(
            id = root.getString("id"),
            title = root.getString("title"),
            description = root.getString("description"),
            baseChicken = parseBaseChicken(root.getJSONObject("baseChicken")),
            ingredients = parseIngredients(root.getJSONArray("ingredients")),
            steps = parseSteps(root.getJSONArray("steps"))
        )
    }

    private fun parseBaseChicken(obj: JSONObject): BaseChicken = BaseChicken(
        amount = obj.getInt("amount"),
        unit = obj.getString("unit"),
        minAmount = obj.getInt("minAmount"),
        maxAmount = obj.getInt("maxAmount")
    )

    private fun parseIngredients(array: JSONArray): List<Ingredient> =
        List(array.length()) { index ->
            val obj = array.getJSONObject(index)
            Ingredient(
                id = obj.getString("id"),
                name = obj.getString("name"),
                amount = obj.getDouble("amount"),
                unit = obj.optionalString("unit") ?: "",
                roundTo = if (obj.has("roundTo") && !obj.isNull("roundTo")) {
                    obj.getDouble("roundTo")
                } else {
                    0.25
                },
                group = obj.optionalString("group"),
                isBase = obj.optBoolean("isBase", false),
                note = obj.optionalString("note")
            )
        }

    private fun parseSteps(array: JSONArray): List<RecipeStep> =
        List(array.length()) { index ->
            val obj = array.getJSONObject(index)
            RecipeStep(
                id = obj.getInt("id"),
                title = obj.getString("title"),
                text = obj.getString("text"),
                tip = obj.optionalString("tip"),
                timerSeconds = obj.optionalInt("timerSeconds"),
                whistleCount = (obj.optionalInt("whistleCount") ?: obj.optionalInt("whistles"))
                    ?.coerceAtLeast(1)
            )
        }

    private fun JSONObject.optionalString(key: String): String? =
        if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotEmpty() } else null

    private fun JSONObject.optionalInt(key: String): Int? =
        if (has(key) && !isNull(key)) getInt(key) else null
}


package com.whistl.app.recipes

import android.content.res.AssetManager

/** Loads bundled recipe definitions from the app's `recipes` asset directory. */
class RecipeRepository(private val assetManager: AssetManager) {

    /** Reads and parses all `.json` recipe files in `recipes/`, sorted by file name. */
    fun loadRecipes(): List<Recipe> {
        val fileNames = assetManager.list(RECIPES_DIR)
            ?.filter { it.endsWith(".json") }
            ?.sorted()
            ?: return emptyList()

        return fileNames.map { fileName ->
            val json = assetManager.open("$RECIPES_DIR/$fileName")
                .bufferedReader()
                .use { it.readText() }
            RecipeJsonParser.parse(json)
        }
    }

    private companion object {
        const val RECIPES_DIR = "recipes"
    }
}


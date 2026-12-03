package com.whistl.app.ui.recipes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.whistl.app.recipes.Recipe
import com.whistl.app.recipes.RecipeSessionState
import com.whistl.app.recipes.RecipeStage
import com.whistl.app.recipes.ScaledRecipeResult
import com.whistl.app.recipes.ScaledStep
import com.whistl.app.recipes.ShoppingListItem
import java.util.Locale
import kotlin.math.roundToInt

private const val MIN_SLIDER_GRAMS = 250
private const val MAX_SLIDER_GRAMS = 2500
private const val WEIGHT_STEP_GRAMS = 50
private val WEIGHT_PRESETS = listOf(500, 800, 1000, 1200, 1400)

/**
 * Multi-stage Recipes screen supporting recipe browsing, ingredient scaling/prep,
 * and step-by-step cooking with timers and cooker whistle integration.
 */
@Composable
fun RecipesScreen(
    recipes: List<Recipe>,
    state: RecipeSessionState,
    onSelectRecipe: (Recipe) -> Unit,
    onBackToList: () -> Unit,
    onChickenGramsChange: (Int) -> Unit,
    onToggleTbspToTsp: () -> Unit,
    onToggleIngredientChecked: (String) -> Unit,
    onStartCooking: () -> Unit,
    onBackToPrep: () -> Unit,
    onToggleStepCompleted: (Int) -> Unit,
    onResetCooking: () -> Unit,
    onStartStepTimer: (Int, Int) -> Unit,
    onPauseStepTimer: () -> Unit,
    onResetStepTimer: (Int, Int) -> Unit,
    onStartWhistlesFromStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedRecipe = state.selectedRecipe
    val scaledRecipe = state.scaledRecipe

    Box(modifier = modifier.fillMaxSize()) {
        when {
            state.stage == RecipeStage.PREP && selectedRecipe != null && scaledRecipe != null -> {
                RecipePrepView(
                    recipe = selectedRecipe,
                    state = state,
                    scaledRecipe = scaledRecipe,
                    onBackToList = onBackToList,
                    onChickenGramsChange = onChickenGramsChange,
                    onToggleTbspToTsp = onToggleTbspToTsp,
                    onToggleIngredientChecked = onToggleIngredientChecked,
                    onStartCooking = onStartCooking
                )
            }

            state.stage == RecipeStage.COOKING && selectedRecipe != null && scaledRecipe != null -> {
                RecipeCookingView(
                    recipe = selectedRecipe,
                    state = state,
                    scaledRecipe = scaledRecipe,
                    onBackToPrep = onBackToPrep,
                    onBackToList = onBackToList,
                    onToggleStepCompleted = onToggleStepCompleted,
                    onResetCooking = onResetCooking,
                    onStartStepTimer = onStartStepTimer,
                    onPauseStepTimer = onPauseStepTimer,
                    onResetStepTimer = onResetStepTimer,
                    onStartWhistlesFromStep = onStartWhistlesFromStep
                )
            }

            else -> {
                RecipeListView(
                    recipes = recipes,
                    onSelectRecipe = onSelectRecipe
                )
            }
        }
    }
}

@Composable
private fun RecipeListView(
    recipes: List<Recipe>,
    onSelectRecipe: (Recipe) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Recipes",
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = (-0.5).sp
        )
        Text(
            text = "Scale ingredients & follow step-by-step",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (recipes.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No recipes available.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(recipes, key = { it.id }) { recipe ->
                    Card(
                        onClick = { onSelectRecipe(recipe) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = recipe.title,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = recipe.description,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 20.sp
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "Base: ${recipe.baseChicken.amount} ${recipe.baseChicken.unit}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "${recipe.steps.size} steps",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipePrepView(
    recipe: Recipe,
    state: RecipeSessionState,
    scaledRecipe: ScaledRecipeResult,
    onBackToList: () -> Unit,
    onChickenGramsChange: (Int) -> Unit,
    onToggleTbspToTsp: () -> Unit,
    onToggleIngredientChecked: (String) -> Unit,
    onStartCooking: () -> Unit
) {
    val checkedCount = scaledRecipe.shoppingList.count { it.name in state.checkedIngredientNames }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        // Top Header with Back Button + Title
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToList) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to recipes"
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = recipe.title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            item(key = "weight_card") {
                ChickenWeightCard(
                    chickenGrams = state.chickenGrams,
                    onChickenGramsChange = onChickenGramsChange
                )
            }

            if (scaledRecipe.outOfRange) {
                item(key = "out_of_range_warning") {
                    OutOfRangeWarningCard(
                        minAmount = recipe.baseChicken.minAmount,
                        maxAmount = recipe.baseChicken.maxAmount,
                        unit = recipe.baseChicken.unit
                    )
                }
            }

            item(key = "tbsp_to_tsp_switch") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onToggleTbspToTsp)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Show tbsp as tsp",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = state.tbspToTsp,
                            onCheckedChange = { onToggleTbspToTsp() }
                        )
                    }
                }
            }

            item(key = "ingredients_header") {
                Text(
                    text = "Ingredients ($checkedCount/${scaledRecipe.shoppingList.size})",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(scaledRecipe.shoppingList) { item ->
                IngredientChecklistRow(
                    item = item,
                    isChecked = item.name in state.checkedIngredientNames,
                    onToggle = { onToggleIngredientChecked(item.name) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = onStartCooking,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text(
                text = "Start Cooking",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChickenWeightCard(
    chickenGrams: Int,
    onChickenGramsChange: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "CHICKEN WEIGHT",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = {
                        onChickenGramsChange((chickenGrams - WEIGHT_STEP_GRAMS).coerceAtLeast(MIN_SLIDER_GRAMS))
                    },
                    enabled = chickenGrams > MIN_SLIDER_GRAMS,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(text = "-50g", fontWeight = FontWeight.SemiBold)
                }

                Text(
                    text = "$chickenGrams g",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedButton(
                    onClick = {
                        onChickenGramsChange((chickenGrams + WEIGHT_STEP_GRAMS).coerceAtMost(MAX_SLIDER_GRAMS))
                    },
                    enabled = chickenGrams < MAX_SLIDER_GRAMS,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(text = "+50g", fontWeight = FontWeight.SemiBold)
                }
            }

            Slider(
                value = chickenGrams.toFloat().coerceIn(MIN_SLIDER_GRAMS.toFloat(), MAX_SLIDER_GRAMS.toFloat()),
                onValueChange = { rawValue ->
                    val snapped = ((rawValue / 10f).roundToInt() * 10)
                        .coerceIn(MIN_SLIDER_GRAMS, MAX_SLIDER_GRAMS)
                    onChickenGramsChange(snapped)
                },
                valueRange = MIN_SLIDER_GRAMS.toFloat()..MAX_SLIDER_GRAMS.toFloat(),
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WEIGHT_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = chickenGrams == preset,
                        onClick = { onChickenGramsChange(preset) },
                        label = {
                            Text(
                                text = "${preset}g",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OutOfRangeWarningCard(
    minAmount: Int,
    maxAmount: Int,
    unit: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Outside recommended range ($minAmount–$maxAmount $unit). Adjust seasoning and cooking time as needed.",
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
private fun IngredientChecklistRow(
    item: ShoppingListItem,
    isChecked: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isChecked) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isChecked) 0.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isChecked,
                onCheckedChange = { onToggle() }
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isChecked) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.display,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isChecked) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None
                    )
                }
                if (!item.note.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.note,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipeCookingView(
    recipe: Recipe,
    state: RecipeSessionState,
    scaledRecipe: ScaledRecipeResult,
    onBackToPrep: () -> Unit,
    onBackToList: () -> Unit,
    onToggleStepCompleted: (Int) -> Unit,
    onResetCooking: () -> Unit,
    onStartStepTimer: (Int, Int) -> Unit,
    onPauseStepTimer: () -> Unit,
    onResetStepTimer: (Int, Int) -> Unit,
    onStartWhistlesFromStep: (Int) -> Unit
) {
    val totalSteps = scaledRecipe.steps.size
    val completedCount = scaledRecipe.steps.count { it.id in state.completedStepIds }
    val allCompleted = totalSteps > 0 && completedCount == totalSteps

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        CookingHeader(
            title = recipe.title,
            chickenGrams = state.chickenGrams,
            unit = recipe.baseChicken.unit,
            completedCount = completedCount,
            totalSteps = totalSteps,
            onBackToPrep = onBackToPrep,
            onResetCooking = onResetCooking
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(scaledRecipe.steps, key = { it.id }) { step ->
                val isCompleted = step.id in state.completedStepIds
                val isThisTimerActive = state.activeTimerStepId == step.id
                val remainingSeconds = if (isThisTimerActive) {
                    state.remainingSeconds
                } else {
                    step.timerSeconds ?: 0
                }
                val isThisTimerRunning = isThisTimerActive && state.isTimerRunning
                val isThisTimerCompleted = isThisTimerActive && remainingSeconds == 0 && !isThisTimerRunning

                RecipeStepCard(
                    step = step,
                    isCompleted = isCompleted,
                    remainingSeconds = remainingSeconds,
                    isTimerRunning = isThisTimerRunning,
                    isTimerCompleted = isThisTimerCompleted,
                    onToggleCompleted = { onToggleStepCompleted(step.id) },
                    onStartTimer = {
                        step.timerSeconds?.let { onStartStepTimer(step.id, it) }
                    },
                    onPauseTimer = onPauseStepTimer,
                    onResetTimer = {
                        step.timerSeconds?.let { onResetStepTimer(step.id, it) }
                    },
                    onStartWhistles = onStartWhistlesFromStep
                )
            }

            if (allCompleted) {
                item(key = "completion_card") {
                    CookingCompletedCard(
                        onResetCooking = onResetCooking,
                        onBackToList = onBackToList
                    )
                }
            }
        }
    }
}

@Composable
private fun CookingHeader(
    title: String,
    chickenGrams: Int,
    unit: String,
    completedCount: Int,
    totalSteps: Int,
    onBackToPrep: () -> Unit,
    onResetCooking: () -> Unit
) {
    val progress = if (totalSteps > 0) completedCount.toFloat() / totalSteps else 0f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onBackToPrep) {
                Text(text = "Prep", fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = onResetCooking) {
                Text(text = "Reset", fontWeight = FontWeight.SemiBold)
            }
        }

        Text(
            text = "$chickenGrams $unit • $completedCount of $totalSteps steps completed",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun RecipeStepCard(
    step: ScaledStep,
    isCompleted: Boolean,
    remainingSeconds: Int,
    isTimerRunning: Boolean,
    isTimerCompleted: Boolean,
    onToggleCompleted: () -> Unit,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onStartWhistles: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCompleted) 0.dp else 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleCompleted),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isCompleted) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${step.id}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCompleted) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = step.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.weight(1f)
                )

                Checkbox(
                    checked = isCompleted,
                    onCheckedChange = { onToggleCompleted() }
                )
            }

            Text(
                text = step.text,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = if (isCompleted) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )

            if (!step.tip.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = step.tip,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            if (step.timerSeconds != null) {
                StepTimerRow(
                    remainingSeconds = remainingSeconds,
                    isTimerRunning = isTimerRunning,
                    isTimerCompleted = isTimerCompleted,
                    onStartTimer = onStartTimer,
                    onPauseTimer = onPauseTimer,
                    onResetTimer = onResetTimer
                )
            }

            if (step.whistleCount != null) {
                Button(
                    onClick = { onStartWhistles(step.whistleCount) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val whistleLabel = if (step.whistleCount == 1) "Whistle" else "Whistles"
                    Text(
                        text = "Set ${step.whistleCount} $whistleLabel & Start",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun StepTimerRow(
    remainingSeconds: Int,
    isTimerRunning: Boolean,
    isTimerCompleted: Boolean,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResetTimer: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isTimerCompleted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isTimerCompleted) {
                        "${formatDurationMmSs(remainingSeconds)} • Done"
                    } else {
                        formatDurationMmSs(remainingSeconds)
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isTimerCompleted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = if (isTimerRunning) onPauseTimer else onStartTimer
                ) {
                    Icon(
                        imageVector = if (isTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isTimerRunning) "Pause timer" else "Start timer",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onResetTimer) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset timer",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CookingCompletedCard(
    onResetCooking: () -> Unit,
    onBackToList: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = "All Steps Completed!",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "Your dish is ready. Great job!",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onResetCooking,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "Cook Again", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onBackToList,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "All Recipes", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun formatDurationMmSs(totalSeconds: Int): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0)
    val minutes = safeSeconds / 60
    val seconds = safeSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

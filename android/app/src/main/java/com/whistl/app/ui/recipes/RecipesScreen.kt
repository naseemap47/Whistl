package com.whistl.app.ui.recipes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.whistl.app.recipes.Recipe
import com.whistl.app.recipes.RecipeSessionState
import com.whistl.app.recipes.RecipeStage
import com.whistl.app.recipes.ScaledRecipeResult
import com.whistl.app.recipes.ScaledStep
import com.whistl.app.recipes.ShoppingListItem
import com.whistl.app.ui.components.NativeAdCard
import java.util.Locale
import kotlin.math.roundToInt

private val WEIGHT_PRESETS = listOf(500, 800, 1000, 1200, 1400)
private const val WEIGHT_STEP_GRAMS = 50
private const val MIN_SLIDER_GRAMS = 250f
private const val MAX_SLIDER_GRAMS = 2500f

/**
 * Root composable for the Recipes tab, routing between the recipe list,
 * pre-cooking ingredient prep, and one-step wet-hand-friendly Cooking Mode.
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
    onCompleteCurrentAndNext: () -> Unit,
    onPreviousStep: () -> Unit,
    onGoToStep: (Int) -> Unit,
    onResetCooking: () -> Unit,
    onStartStepTimer: (Int, Int) -> Unit,
    onPauseStepTimer: () -> Unit,
    onResetStepTimer: (Int, Int) -> Unit,
    onStartWhistlesFromStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedRecipe = state.selectedRecipe
    val scaledRecipe = state.scaledRecipe

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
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
                    onCompleteCurrentAndNext = onCompleteCurrentAndNext,
                    onPreviousStep = onPreviousStep,
                    onGoToStep = onGoToStep,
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
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Recipes",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Scale ingredients & cook step by step",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "${recipes.size} ${if (recipes.size == 1) "dish" else "dishes"}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        if (recipes.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No recipes found.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(recipes, key = { it.id }) { recipe ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectRecipe(recipe) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RestaurantMenu,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = recipe.title,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Base: ${recipe.baseChicken.amount} ${recipe.baseChicken.unit} • ${recipe.steps.size} steps",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            if (recipe.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = recipe.description,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }
                item(key = "recipes_list_native_ad") {
                    NativeAdCard()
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recipe.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Prep ingredients before cooking",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp)
        ) {
            item {
                ChickenWeightCard(
                    chickenGrams = state.chickenGrams,
                    unit = recipe.baseChicken.unit,
                    onChickenGramsChange = onChickenGramsChange
                )
            }

            if (scaledRecipe.outOfRange) {
                item {
                    OutOfRangeWarningCard(
                        minAmount = recipe.baseChicken.minAmount,
                        maxAmount = recipe.baseChicken.maxAmount,
                        unit = recipe.baseChicken.unit
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = state.tbspToTsp,
                                role = Role.Switch,
                                onValueChange = { onToggleTbspToTsp() }
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Show tbsp as tsp",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Handy if you only have a teaspoon (1 tbsp = 3 tsp)",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.tbspToTsp,
                            onCheckedChange = null
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Ingredients Needed (tap to mark ready)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(scaledRecipe.shoppingList, key = { it.name }) { item ->
                IngredientPrepRow(
                    item = item,
                    checked = item.name in state.checkedIngredientNames,
                    onToggle = { onToggleIngredientChecked(item.name) }
                )
            }
        }

        Button(
            onClick = onStartCooking,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp)
                .height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "Start Cooking",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun ChickenWeightCard(
    chickenGrams: Int,
    unit: String,
    onChickenGramsChange: (Int) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Chicken Weight",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$chickenGrams $unit",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onChickenGramsChange(chickenGrams - WEIGHT_STEP_GRAMS) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Decrease 50g",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(text = "50g", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { onChickenGramsChange(chickenGrams + WEIGHT_STEP_GRAMS) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase 50g",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(text = "50g", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Slider(
                value = chickenGrams.toFloat().coerceIn(MIN_SLIDER_GRAMS, MAX_SLIDER_GRAMS),
                onValueChange = { value ->
                    val snapped = ((value / 10f).roundToInt() * 10)
                    if (snapped != chickenGrams) {
                        onChickenGramsChange(snapped)
                    }
                },
                valueRange = MIN_SLIDER_GRAMS..MAX_SLIDER_GRAMS,
                modifier = Modifier.padding(top = 4.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WEIGHT_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = chickenGrams == preset,
                        onClick = { onChickenGramsChange(preset) },
                        label = { Text(text = "${preset}g", fontWeight = FontWeight.SemiBold) }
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
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "Recommended range is $minAmount–$maxAmount $unit; amounts are scaled proportionally so you can still cook.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun IngredientPrepRow(
    item: ShoppingListItem,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (checked) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (checked) 0.55f else 1f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                )
                if (!item.note.isNullOrBlank()) {
                    Text(
                        text = item.note,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = item.display,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                if (checked) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Ready",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecipeCookingView(
    recipe: Recipe,
    state: RecipeSessionState,
    scaledRecipe: ScaledRecipeResult,
    onBackToPrep: () -> Unit,
    onBackToList: () -> Unit,
    onCompleteCurrentAndNext: () -> Unit,
    onPreviousStep: () -> Unit,
    onGoToStep: (Int) -> Unit,
    onResetCooking: () -> Unit,
    onStartStepTimer: (Int, Int) -> Unit,
    onPauseStepTimer: () -> Unit,
    onResetStepTimer: (Int, Int) -> Unit,
    onStartWhistlesFromStep: (Int) -> Unit
) {
    val steps = scaledRecipe.steps
    val totalSteps = steps.size
    val safeIndex = if (totalSteps > 0) state.currentStepIndex.coerceIn(0, totalSteps - 1) else 0
    val completedCount = steps.count { it.id in state.completedStepIds }
    val progress = if (state.isCompleted) {
        1f
    } else if (totalSteps > 0) {
        (safeIndex + 1).toFloat() / totalSteps.toFloat()
    } else {
        0f
    }

    var showAllStepsSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        CookingFocusHeader(
            title = recipe.title,
            chickenGrams = state.chickenGrams,
            unit = recipe.baseChicken.unit,
            currentStepNumber = safeIndex + 1,
            totalSteps = totalSteps,
            isCompleted = state.isCompleted,
            progress = progress,
            onBackToList = onBackToList,
            onBackToPrep = onBackToPrep,
            onOpenAllSteps = { showAllStepsSheet = true }
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (state.isCompleted || steps.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CookingCompletedCard(
                        onPreviousStep = onPreviousStep,
                        onCookAgain = onResetCooking,
                        onHome = onBackToList
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    NativeAdCard()
                }
                if (state.isCompleted) {
                    CelebrationConfettiOverlay(
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            val currentStep = steps[safeIndex]
            val isLastStep = safeIndex == steps.lastIndex

            FocusStepCard(
                step = currentStep,
                stepNumber = safeIndex + 1,
                totalSteps = totalSteps,
                activeTimerStepId = state.activeTimerStepId,
                remainingSeconds = state.remainingSeconds,
                isTimerRunning = state.isTimerRunning,
                onStartStepTimer = onStartStepTimer,
                onPauseStepTimer = onPauseStepTimer,
                onResetStepTimer = onResetStepTimer,
                onStartWhistlesFromStep = onStartWhistlesFromStep,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Knuckle-friendly bottom action bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPreviousStep,
                    enabled = safeIndex > 0,
                    modifier = Modifier
                        .height(48.dp)
                        .width(64.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Previous step",
                        modifier = Modifier.size(22.dp)
                    )
                }

                Button(
                    onClick = onCompleteCurrentAndNext,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLastStep) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                ) {
                    Text(
                        text = if (isLastStep) "FINISH RECIPE" else "DONE • NEXT",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (isLastStep) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }

    if (showAllStepsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAllStepsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "All Steps ($completedCount/$totalSteps done)",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = {
                            onResetCooking()
                            showAllStepsSheet = false
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(steps, key = { _, step -> step.id }) { index, step ->
                        val isCurrent = !state.isCompleted && index == safeIndex
                        val isDone = step.id in state.completedStepIds
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onGoToStep(index)
                                    showAllStepsSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "${index + 1}.",
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Text(
                                    text = step.title,
                                    fontSize = 15.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isDone) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Done",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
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
private fun CookingFocusHeader(
    title: String,
    chickenGrams: Int,
    unit: String,
    currentStepNumber: Int,
    totalSteps: Int,
    isCompleted: Boolean,
    progress: Float,
    onBackToList: () -> Unit,
    onBackToPrep: () -> Unit,
    onOpenAllSteps: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onBackToList)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = "Recipes Home",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Home",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onBackToPrep)
                ) {
                    Text(
                        text = "Prep",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenAllSteps)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Steps",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val statusLabel = if (isCompleted) {
                "$chickenGrams $unit • All $totalSteps steps done"
            } else {
                "$chickenGrams $unit • Step $currentStepNumber of $totalSteps"
            }
            Text(
                text = statusLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${(progress * 100).roundToInt()}%",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusStepCard(
    step: ScaledStep,
    stepNumber: Int,
    totalSteps: Int,
    activeTimerStepId: Int?,
    remainingSeconds: Int,
    isTimerRunning: Boolean,
    onStartStepTimer: (Int, Int) -> Unit,
    onPauseStepTimer: () -> Unit,
    onResetStepTimer: (Int, Int) -> Unit,
    onStartWhistlesFromStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val contentWeight = (step.ingredients.size * 2) +
                (step.text.length / 45) +
                (if (!step.tip.isNullOrBlank()) 3 else 0) +
                (if (step.timerSeconds != null) 2 else 0) +
                (if (step.whistleCount != null) 2 else 0)

            val isCompact = maxHeight < 440.dp || (maxHeight < 540.dp && contentWeight >= 10) || contentWeight >= 14
            val isSpacious = !isCompact && maxHeight >= 520.dp && contentWeight <= 7

            val cardPadding = when {
                isCompact -> 12.dp
                isSpacious -> 20.dp
                else -> 16.dp
            }
            val sectionGap = when {
                isCompact -> 6.dp
                isSpacious -> 14.dp
                else -> 10.dp
            }
            val titleSize = when {
                isCompact -> 18.sp
                isSpacious -> 23.sp
                else -> 20.sp
            }
            val titleLineHeight = when {
                isCompact -> 22.sp
                isSpacious -> 28.sp
                else -> 25.sp
            }
            val bodySize = when {
                isCompact -> 14.sp
                isSpacious -> 18.sp
                else -> 16.sp
            }
            val bodyLineHeight = when {
                isCompact -> 19.sp
                isSpacious -> 25.sp
                else -> 22.sp
            }
            val chipFontSize = when {
                isCompact -> 12.sp
                isSpacious -> 14.sp
                else -> 13.sp
            }
            val tipFontSize = if (isCompact) 12.sp else 13.sp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(cardPadding)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "STEP $stepNumber OF $totalSteps",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Screen awake",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(sectionGap))

                Text(
                    text = step.title,
                    fontSize = titleSize,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = titleLineHeight
                )

                Spacer(modifier = Modifier.height(sectionGap))

                if (step.ingredients.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(if (isCompact) 8.dp else 10.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
                        ) {
                            Text(
                                text = "ADD IN THIS STEP",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                step.ingredients.forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(
                                                horizontal = if (isCompact) 7.dp else 9.dp,
                                                vertical = if (isCompact) 4.dp else 5.dp
                                            )
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                            Text(
                                                text = item.display,
                                                fontSize = chipFontSize,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = item.name,
                                                fontSize = chipFontSize,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(sectionGap))
                }

                val instructionLines = remember(step.text) {
                    step.text
                        .split(Regex("(?<=[.;])\\s+"))
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                }
                val highlightColor = MaterialTheme.colorScheme.primary
                Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 8.dp)) {
                    instructionLines.forEach { line ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "•",
                                fontSize = bodySize,
                                fontWeight = FontWeight.Bold,
                                color = highlightColor
                            )
                            Text(
                                text = highlightMeasurements(
                                    text = line,
                                    measurements = step.highlightedMeasurements,
                                    highlightColor = highlightColor
                                ),
                                fontSize = bodySize,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = bodyLineHeight,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (!step.tip.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(sectionGap))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(if (isCompact) 8.dp else 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = step.tip,
                                fontSize = tipFontSize,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                lineHeight = if (isCompact) 16.sp else 18.sp
                            )
                        }
                    }
                }

                if (step.timerSeconds != null || step.whistleCount != null) {
                    Spacer(modifier = Modifier.weight(1f, fill = true))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = sectionGap),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (step.timerSeconds != null) {
                            val isThisStepActive = activeTimerStepId == step.id
                            val displaySeconds = if (isThisStepActive) remainingSeconds else step.timerSeconds
                            val isTimerCompleted = isThisStepActive && !isTimerRunning && remainingSeconds == 0
                            FocusTimerBlock(
                                displaySeconds = displaySeconds,
                                isRunning = isThisStepActive && isTimerRunning,
                                isCompleted = isTimerCompleted,
                                onStart = { onStartStepTimer(step.id, step.timerSeconds) },
                                onPause = onPauseStepTimer,
                                onReset = { onResetStepTimer(step.id, step.timerSeconds) }
                            )
                        }

                        if (step.whistleCount != null) {
                            val whistleLabel = if (step.whistleCount == 1) "Whistle" else "Whistles"
                            Button(
                                onClick = { onStartWhistlesFromStep(step.whistleCount) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isCompact) 48.dp else 54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Set ${step.whistleCount} $whistleLabel & Start",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusTimerBlock(
    displaySeconds: Int,
    isRunning: Boolean,
    isCompleted: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isCompleted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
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
                Column {
                    Text(
                        text = formatCountdown(displaySeconds),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isCompleted) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (isCompleted) {
                        Text(
                            text = "Time's up!",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = if (isRunning) onPause else onStart,
                    modifier = Modifier.height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isRunning) "Pause" else "Start",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset timer",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CookingCompletedCard(
    onPreviousStep: () -> Unit,
    onCookAgain: () -> Unit,
    onHome: () -> Unit
) {
    val iconScale = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) {
        iconScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(64.dp)
                    .scale(iconScale.value)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Dish Ready!",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "All cooking steps are completed. Enjoy your meal!",
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(top = 6.dp, bottom = 20.dp)
            )
            Button(
                onClick = onHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Home", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onCookAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Cook Again", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(6.dp))
            TextButton(onClick = onPreviousStep) {
                Text("Review Last Step", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CelebrationConfettiOverlay(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1800)
        )
    }

    val particles = remember {
        val colors = listOf(
            Color(0xFFFF6D00),
            Color(0xFF00E676),
            Color(0xFF00B4D8),
            Color(0xFFFFD600),
            Color(0xFFFF4081)
        )
        List(28) { i ->
            val angle = (i * 137.5) % 360.0
            val rad = Math.toRadians(angle)
            val speed = 0.25f + (i % 5) * 0.14f
            ConfettiParticle(
                vx = kotlin.math.cos(rad).toFloat() * speed,
                vy = kotlin.math.sin(rad).toFloat() * speed - 0.35f,
                color = colors[i % colors.size],
                sizeDp = (7 + (i % 4) * 2).toFloat(),
                spin = if (i % 2 == 0) 360f else -360f
            )
        }
    }

    if (progress.value < 1f) {
        Canvas(modifier = modifier) {
            val t = progress.value
            val alpha = (1f - t).coerceIn(0f, 1f)
            val originX = size.width * 0.5f
            val originY = size.height * 0.28f
            val gravity = size.height * 0.55f

            particles.forEach { p ->
                val x = originX + p.vx * size.width * t
                val y = originY + p.vy * size.height * t + 0.5f * gravity * t * t
                rotate(degrees = p.spin * t, pivot = Offset(x, y)) {
                    drawRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(x - p.sizeDp, y - p.sizeDp * 0.5f),
                        size = androidx.compose.ui.geometry.Size(p.sizeDp * 2f, p.sizeDp)
                    )
                }
            }
        }
    }
}

private data class ConfettiParticle(
    val vx: Float,
    val vy: Float,
    val color: Color,
    val sizeDp: Float,
    val spin: Float
)

private fun highlightMeasurements(
    text: String,
    measurements: List<String>,
    highlightColor: androidx.compose.ui.graphics.Color
): AnnotatedString = buildAnnotatedString {
    if (measurements.isEmpty()) {
        append(text)
        return@buildAnnotatedString
    }
    var index = 0
    while (index < text.length) {
        val match = measurements
            .firstOrNull { m -> m.isNotEmpty() && text.startsWith(m, startIndex = index) }
        if (match != null) {
            withStyle(
                SpanStyle(
                    color = highlightColor,
                    fontWeight = FontWeight.ExtraBold
                )
            ) {
                append(match)
            }
            index += match.length
        } else {
            append(text[index])
            index++
        }
    }
}

private fun formatCountdown(totalSeconds: Int): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0)
    val minutes = safeSeconds / 60
    val seconds = safeSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

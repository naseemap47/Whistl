package com.whistl.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.google.android.gms.ads.MobileAds
import com.whistl.app.data.AppPreferences
import com.whistl.app.recipes.RecipeRepository
import com.whistl.app.recipes.RecipeSessionRepository
import com.whistl.app.service.AppSessionRepository
import com.whistl.app.service.WhistleDetectionService
import com.whistl.app.ui.components.BannerAdView
import com.whistl.app.ui.components.InternetNoticeDialog
import com.whistl.app.ui.recipes.RecipesScreen
import com.whistl.app.ui.theme.WhistlTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class WhistlTab {
    COUNTER,
    RECIPES
}

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val recordAudioGranted = permissions[Manifest.permission.RECORD_AUDIO] ?: false
        if (recordAudioGranted) {
            startDetectionService()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Google AdMob SDK on background thread
        CoroutineScope(Dispatchers.IO).launch {
            MobileAds.initialize(this@MainActivity) {}
        }

        setContent {
            WhistlTheme {
                val state by AppSessionRepository.sessionState.collectAsState()
                val appPreferences = remember { AppPreferences(this@MainActivity) }
                var showInternetNotice by rememberSaveable {
                    mutableStateOf(!appPreferences.hideInternetNotice)
                }
                val recipes = remember { RecipeRepository(assets).loadRecipes() }
                val recipeRepo = remember { RecipeSessionRepository() }
                val recipeState by recipeRepo.state.collectAsState()
                var selectedTab by rememberSaveable { mutableStateOf(WhistlTab.COUNTER) }
                var pendingWhistleTarget by rememberSaveable { mutableStateOf<Int?>(null) }

                LaunchedEffect(recipeState.isTimerRunning) {
                    while (recipeState.isTimerRunning) {
                        delay(1000L)
                        recipeRepo.tickTimer()
                    }
                }

                fun launchWhistlesFromRecipe(count: Int) {
                    val current = AppSessionRepository.sessionState.value
                    if (current.isTargetReached) {
                        stopAlarmService()
                    }
                    if (current.isListening) {
                        stopDetectionService()
                    }
                    AppSessionRepository.resetSession()
                    AppSessionRepository.updateState { it.copy(targetCount = count) }
                    checkAndRequestPermissions()
                    selectedTab = WhistlTab.COUNTER
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        Column(modifier = Modifier.navigationBarsPadding()) {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = selectedTab == WhistlTab.COUNTER,
                                    onClick = { selectedTab = WhistlTab.COUNTER },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Default.Timer,
                                            contentDescription = "Counter"
                                        )
                                    },
                                    label = { Text("Counter") }
                                )
                                NavigationBarItem(
                                    selected = selectedTab == WhistlTab.RECIPES,
                                    onClick = { selectedTab = WhistlTab.RECIPES },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Default.RestaurantMenu,
                                            contentDescription = "Recipes"
                                        )
                                    },
                                    label = { Text("Recipes") }
                                )
                            }
                            BannerAdView()
                        }
                    }
                ) { padding ->
                    when (selectedTab) {
                        WhistlTab.COUNTER -> WhistleCounterScreen(
                            state = state,
                            onStartListening = { checkAndRequestPermissions() },
                            onStopListening = { stopDetectionService() },
                            onSetTarget = { newTarget ->
                                AppSessionRepository.updateState { it.copy(targetCount = newTarget) }
                            },
                            onReset = {
                                AppSessionRepository.resetSession()
                            },
                            onDismissAlarm = {
                                stopAlarmService()
                                AppSessionRepository.updateState { it.copy(isTargetReached = false) }
                            },
                            onAddMoreWhistles = {
                                val addWhistleIntent = Intent(this, WhistleDetectionService::class.java).apply {
                                    action = WhistleDetectionService.ACTION_ADD_WHISTLE
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    startForegroundService(addWhistleIntent)
                                } else {
                                    startService(addWhistleIntent)
                                }
                            },
                            modifier = Modifier.padding(padding)
                        )

                        WhistlTab.RECIPES -> RecipesScreen(
                            recipes = recipes,
                            state = recipeState,
                            onSelectRecipe = { recipe -> recipeRepo.selectRecipe(recipe) },
                            onBackToList = { recipeRepo.backToList() },
                            onChickenGramsChange = { grams -> recipeRepo.setChickenGrams(grams) },
                            onToggleTbspToTsp = { recipeRepo.toggleTbspToTsp() },
                            onToggleIngredientChecked = { name -> recipeRepo.toggleIngredientChecked(name) },
                            onStartCooking = { recipeRepo.startCooking() },
                            onBackToPrep = { recipeRepo.backToPrep() },
                            onToggleStepCompleted = { stepId -> recipeRepo.toggleStepCompleted(stepId) },
                            onResetCooking = { recipeRepo.resetCooking() },
                            onStartStepTimer = { stepId, durationSeconds ->
                                recipeRepo.startStepTimer(stepId, durationSeconds)
                            },
                            onPauseStepTimer = { recipeRepo.pauseStepTimer() },
                            onResetStepTimer = { stepId, durationSeconds ->
                                recipeRepo.resetStepTimer(stepId, durationSeconds)
                            },
                            onStartWhistlesFromStep = { count ->
                                if (state.isListening || state.currentCount > 0) {
                                    pendingWhistleTarget = count
                                } else {
                                    launchWhistlesFromRecipe(count)
                                }
                            },
                            modifier = Modifier.padding(padding)
                        )
                    }
                }

                pendingWhistleTarget?.let { targetCount ->
                    AlertDialog(
                        onDismissRequest = { pendingWhistleTarget = null },
                        title = { Text("Replace active whistle count?") },
                        text = {
                            Text(
                                "You already have an active whistle session (${state.currentCount}/${state.targetCount}). Replace it and start counting $targetCount whistles for this recipe?"
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    pendingWhistleTarget = null
                                    launchWhistlesFromRecipe(targetCount)
                                }
                            ) {
                                Text("Replace & Start")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingWhistleTarget = null }) {
                                Text("Cancel")
                            }
                        }
                    )
                }

                if (showInternetNotice && !state.isTargetReached) {
                    InternetNoticeDialog(
                        onDismiss = { dontShowAgain ->
                            if (dontShowAgain) {
                                appPreferences.hideInternetNotice = true
                            }
                            showInternetNotice = false
                        }
                    )
                }
            }
        }
    }

    private fun checkAndRequestPermissions() {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val allGranted = permissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }

        if (allGranted) {
            startDetectionService()
        } else {
            permissionLauncher.launch(permissions.toTypedArray())
        }
    }

    private fun startDetectionService() {
        val intent = Intent(this, WhistleDetectionService::class.java).apply {
            action = WhistleDetectionService.ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun stopDetectionService() {
        val intent = Intent(this, WhistleDetectionService::class.java).apply {
            action = WhistleDetectionService.ACTION_STOP
        }
        startService(intent)
    }

    private fun stopAlarmService() {
        val intent = Intent(this, WhistleDetectionService::class.java).apply {
            action = WhistleDetectionService.ACTION_STOP_ALARM
        }
        startService(intent)
    }
}

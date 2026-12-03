package com.whistl.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.lifecycle.lifecycleScope
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.ads.MobileAds
import com.whistl.app.data.AppPreferences
import com.whistl.app.recipes.RecipeRepository
import com.whistl.app.recipes.RecipeSessionHolder
import com.whistl.app.recipes.RecipeStage
import com.whistl.app.service.AppSessionRepository
import com.whistl.app.service.WhistleDetectionService
import com.whistl.app.ui.components.BannerAdView
import com.whistl.app.ui.components.InternetNoticeDialog
import com.whistl.app.ui.components.InterstitialAdManager
import com.whistl.app.ui.recipes.RecipesScreen
import com.whistl.app.ui.theme.WhistlTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private enum class WhistlTab {
    COUNTER,
    RECIPES
}

@androidx.compose.runtime.Composable
private fun CompactNavTab(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = contentColor,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

class MainActivity : ComponentActivity() {

    private var pendingServiceStartTarget: Int? = null
    private lateinit var interstitialAdManager: InterstitialAdManager

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val recordAudioGranted = permissions[Manifest.permission.RECORD_AUDIO] ?: false
        val target = pendingServiceStartTarget
        pendingServiceStartTarget = null
        if (recordAudioGranted) {
            if (target != null) {
                startDetectionServiceWithTarget(target)
            } else {
                startDetectionService()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        interstitialAdManager = InterstitialAdManager(this)

        // Initialize Google AdMob SDK on background thread
        CoroutineScope(Dispatchers.IO).launch {
            MobileAds.initialize(this@MainActivity) {
                runOnUiThread {
                    interstitialAdManager.loadAd()
                }
            }
        }

        setContent {
            WhistlTheme {
                val state by AppSessionRepository.sessionState.collectAsState()
                val appPreferences = remember { AppPreferences(this@MainActivity) }
                var showInternetNotice by rememberSaveable {
                    mutableStateOf(!appPreferences.hideInternetNotice)
                }
                val recipes = remember { RecipeRepository(assets).loadRecipes() }
                val recipeRepo = remember { RecipeSessionHolder.repository }
                val recipeState by recipeRepo.state.collectAsState()
                var selectedTab by rememberSaveable { mutableStateOf(WhistlTab.COUNTER) }
                var pendingWhistleTarget by rememberSaveable { mutableStateOf<Int?>(null) }
                var isCounterFromRecipe by rememberSaveable { mutableStateOf(false) }
                val haptic = LocalHapticFeedback.current

                val keepScreenOn = selectedTab == WhistlTab.RECIPES &&
                    recipeState.stage == RecipeStage.COOKING &&
                    !recipeState.isCompleted

                DisposableEffect(keepScreenOn) {
                    if (keepScreenOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    onDispose {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                BackHandler(enabled = selectedTab == WhistlTab.RECIPES && recipeState.stage != RecipeStage.LIST) {
                    when (recipeState.stage) {
                        RecipeStage.COOKING -> recipeRepo.backToPrep()
                        RecipeStage.PREP -> recipeRepo.backToList()
                        RecipeStage.LIST -> Unit
                    }
                }

                LaunchedEffect(state.isTargetReached, isCounterFromRecipe) {
                    if (state.isTargetReached && !isCounterFromRecipe) {
                        interstitialAdManager.loadAd()
                    }
                }

                LaunchedEffect(recipeState.isCompleted) {
                    if (recipeState.isCompleted) {
                        interstitialAdManager.loadAd()
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        lifecycleScope.launch(Dispatchers.IO) {
                            playCelebrationChime()
                        }
                    }
                }

                LaunchedEffect(recipeState.isTimerRunning, recipeState.activeTimerStepId) {
                    while (isActive && recipeState.isTimerRunning) {
                        delay(1000L)
                        recipeRepo.tickTimer()
                        val updated = recipeRepo.state.value
                        if (!updated.isTimerRunning && updated.activeTimerStepId != null && updated.remainingSeconds == 0) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            lifecycleScope.launch(Dispatchers.IO) {
                                playTimerCompletionChime()
                            }
                            break
                        }
                    }
                }

                fun launchWhistlesFromRecipe(count: Int) {
                    val safeTarget = count.coerceAtLeast(1)
                    isCounterFromRecipe = true
                    AppSessionRepository.resetSession()
                    AppSessionRepository.updateState {
                        it.copy(targetCount = safeTarget, isTargetReached = false)
                    }
                    checkAndRequestPermissions(targetCount = safeTarget)
                    selectedTab = WhistlTab.COUNTER
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        Column(modifier = Modifier.navigationBarsPadding()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 3.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CompactNavTab(
                                            selected = selectedTab == WhistlTab.COUNTER,
                                            icon = Icons.Default.Timer,
                                            label = "Counter",
                                            onClick = { selectedTab = WhistlTab.COUNTER },
                                            modifier = Modifier.weight(1f)
                                        )
                                        CompactNavTab(
                                            selected = selectedTab == WhistlTab.RECIPES,
                                            icon = Icons.Default.RestaurantMenu,
                                            label = "Recipes",
                                            onClick = { selectedTab = WhistlTab.RECIPES },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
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
                                isCounterFromRecipe = false
                                AppSessionRepository.resetSession()
                            },
                            onDismissAlarm = {
                                val shouldShowAd = !isCounterFromRecipe
                                isCounterFromRecipe = false
                                stopAlarmService()
                                AppSessionRepository.updateState { it.copy(isTargetReached = false) }
                                if (shouldShowAd) {
                                    interstitialAdManager.showIfReady(this@MainActivity) {}
                                }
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
                            onBackToList = {
                                val currentRecipeState = recipeRepo.state.value
                                if (currentRecipeState.stage == RecipeStage.COOKING && currentRecipeState.isCompleted) {
                                    interstitialAdManager.showIfReady(this@MainActivity) {
                                        recipeRepo.backToList()
                                    }
                                } else {
                                    recipeRepo.backToList()
                                }
                            },
                            onChickenGramsChange = { grams -> recipeRepo.setChickenGrams(grams) },
                            onToggleTbspToTsp = { recipeRepo.toggleTbspToTsp() },
                            onToggleIngredientChecked = { name -> recipeRepo.toggleIngredientChecked(name) },
                            onStartCooking = { recipeRepo.startCooking() },
                            onBackToPrep = { recipeRepo.backToPrep() },
                            onCompleteCurrentAndNext = { recipeRepo.completeCurrentAndNext() },
                            onPreviousStep = { recipeRepo.previousStep() },
                            onGoToStep = { index -> recipeRepo.goToStep(index) },
                            onResetCooking = { recipeRepo.resetCooking() },
                            onStartStepTimer = { stepId, durationSeconds ->
                                recipeRepo.startStepTimer(stepId, durationSeconds)
                            },
                            onPauseStepTimer = { recipeRepo.pauseStepTimer() },
                            onResetStepTimer = { stepId, durationSeconds ->
                                recipeRepo.resetStepTimer(stepId, durationSeconds)
                            },
                            onStartWhistlesFromStep = { count ->
                                val safeCount = count.coerceAtLeast(1)
                                if (state.isListening || state.currentCount > 0) {
                                    pendingWhistleTarget = safeCount
                                } else {
                                    launchWhistlesFromRecipe(safeCount)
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

    private fun checkAndRequestPermissions(targetCount: Int? = null) {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val allGranted = permissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }

        if (allGranted) {
            if (targetCount != null) {
                startDetectionServiceWithTarget(targetCount)
            } else {
                startDetectionService()
            }
        } else {
            pendingServiceStartTarget = targetCount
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

    private fun startDetectionServiceWithTarget(targetCount: Int) {
        val intent = Intent(this, WhistleDetectionService::class.java).apply {
            action = WhistleDetectionService.ACTION_START_WITH_TARGET
            putExtra(WhistleDetectionService.EXTRA_TARGET_COUNT, targetCount.coerceAtLeast(1))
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

    private suspend fun playTimerCompletionChime() {
        playToneSequence(
            frequencies = doubleArrayOf(880.0, 1046.5, 880.0, 1046.5),
            noteDurationSec = 0.75,
            decayRate = 5.0
        )
    }

    private suspend fun playCelebrationChime() {
        playToneSequence(
            frequencies = doubleArrayOf(523.25, 659.25, 783.99, 1046.5),
            noteDurationSec = 0.28,
            decayRate = 6.5
        )
    }

    private suspend fun playToneSequence(
        frequencies: DoubleArray,
        noteDurationSec: Double,
        decayRate: Double
    ) {
        var track: AudioTrack? = null
        try {
            val sampleRate = 44100
            val noteSamples = (sampleRate * noteDurationSec).toInt()
            val pcm = ShortArray(noteSamples * frequencies.size)

            for (n in frequencies.indices) {
                val freq = frequencies[n]
                val offset = n * noteSamples
                for (i in 0 until noteSamples) {
                    val t = i.toDouble() / sampleRate
                    val envelope = exp(-decayRate * t)
                    val sample = sin(2.0 * PI * freq * t) * envelope * 0.65
                    pcm[offset + i] = (sample * Short.MAX_VALUE).toInt().toShort()
                }
            }

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            delay((noteDurationSec * frequencies.size * 1000).toLong() + 150L)
        } catch (_: Exception) {
            // Ignore audio device errors if audio playback is unavailable.
        } finally {
            try {
                track?.stop()
            } catch (_: Exception) {}
            try {
                track?.release()
            } catch (_: Exception) {}
        }
    }

    private fun stopAlarmService() {
        val intent = Intent(this, WhistleDetectionService::class.java).apply {
            action = WhistleDetectionService.ACTION_STOP_ALARM
        }
        startService(intent)
    }
}

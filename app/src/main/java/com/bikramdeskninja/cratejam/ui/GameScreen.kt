package com.bikramdeskninja.cratejam.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bikramdeskninja.cratejam.AmmoUnit
import com.bikramdeskninja.cratejam.AppTab
import com.bikramdeskninja.cratejam.BossMegaCrate
import com.bikramdeskninja.cratejam.CrateColor
import com.bikramdeskninja.cratejam.CrateItem
import com.bikramdeskninja.cratejam.DockSlotState
import com.bikramdeskninja.cratejam.GamePhase
import com.bikramdeskninja.cratejam.GameUiState
import com.bikramdeskninja.cratejam.GameViewModel
import com.bikramdeskninja.cratejam.HapticSignal
import com.bikramdeskninja.cratejam.SupplyChestReward
import com.bikramdeskninja.cratejam.UnityAdsManager
import com.bikramdeskninja.cratejam.VaultItemType
import com.example.R
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun CrateJamApp(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val activity = context as? Activity

    LaunchedEffect(viewModel) {
        viewModel.haptics.collect { signal ->
            when (signal) {
                HapticSignal.LIGHT -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                HapticSignal.EXPLOSION -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                HapticSignal.SUCCESS -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                HapticSignal.ERROR -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    if (state.currentTab != AppTab.PLAY) {
        BackHandler { viewModel.selectTab(AppTab.PLAY) }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = TacticalColors.BgBottom,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            CrateJamBottomBar(
                currentTab = state.currentTab,
                onSelect = viewModel::selectTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            TacticalColors.BgTop,
                            TacticalColors.BgCharcoal,
                            TacticalColors.BgBottom
                        )
                    )
                )
        ) {
            VibrantArcadeBackground(modifier = Modifier.fillMaxSize())

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .align(Alignment.TopCenter)
            ) {
                when (state.currentTab) {
                    AppTab.PLAY -> PlayBoardScreen(
                        state = state,
                        onTapLane = viewModel::onTapAmmoLane,
                        onRestart = viewModel::restartLevel,
                        onOpenTutorial = viewModel::openTutorial,
                        onWatchExtraSlotAd = {
                            UnityAdsManager.showRewardedAd(
                                activity = activity,
                                onRewarded = { viewModel.grantExtraDockSlotReward() }
                            )
                        },
                        onWatchMagnetAd = {
                            UnityAdsManager.showRewardedAd(
                                activity = activity,
                                onRewarded = { viewModel.grantMagnetBombReward() }
                            )
                        },
                        onUseFreeMagnetBomb = viewModel::useFreeMagnetBomb,
                        onWatchReviveAd = {
                            UnityAdsManager.showRewardedAd(
                                activity = activity,
                                onRewarded = { viewModel.grantReviveClearDockReward() }
                            )
                        },
                        onClaimWin = { doubled ->
                            if (doubled) {
                                UnityAdsManager.showRewardedAd(
                                    activity = activity,
                                    onRewarded = {
                                        viewModel.claimWinCoins(
                                            doubled = true,
                                            onShowInterstitialIfDue = {}
                                        )
                                    }
                                )
                            } else {
                                viewModel.claimWinCoins(
                                    doubled = false,
                                    onShowInterstitialIfDue = {}
                                )
                            }
                        },
                        onClaimSupplyChest = { doubled ->
                            if (doubled) {
                                UnityAdsManager.showRewardedAd(
                                    activity = activity,
                                    onRewarded = {
                                        viewModel.claimSupplyChest(
                                            doubled = true,
                                            onShowInterstitialIfDue = {}
                                        )
                                    }
                                )
                            } else {
                                viewModel.claimSupplyChest(
                                    doubled = false,
                                    onShowInterstitialIfDue = {}
                                )
                            }
                        }
                    )

                    AppTab.VAULT -> VaultScreen(
                        state = state,
                        onUpgrade = viewModel::upgradeVaultItem
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        state = state,
                        onToggleSound = viewModel::toggleSound,
                        onToggleMusic = viewModel::toggleMusic,
                        onToggleHaptics = viewModel::toggleHaptics,
                        onReplayTutorial = {
                            viewModel.selectTab(AppTab.PLAY)
                            viewModel.openTutorial()
                        },
                        onResetProgress = viewModel::resetAllProgress
                    )
                }

                // Floating glossy toast banner
                AnimatedVisibility(
                    visible = state.statusBanner != null,
                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.90f),
                    exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.90f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 66.dp, start = 16.dp, end = 16.dp)
                ) {
                    Surface(
                        color = TacticalColors.BgPanelHighlight.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.5.dp,
                            TacticalColors.HazardGold
                        ),
                        shadowElevation = 8.dp
                    ) {
                        Text(
                            text = state.statusBanner.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = TacticalColors.CrispWhite,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    if (state.showTutorial) {
        HowToPlayTutorialOverlay(onComplete = viewModel::completeTutorial)
    }
}

/**
 * Warm "Sunset Foundry" industrial workshop backdrop with sunlit amber skylight pools,
 * subtle brass blueprint grid, and drifting warm forge embers matching the A-minor groove.
 */
@Composable
private fun VibrantArcadeBackground(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "bg_embers")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ember_drift"
    )

    Canvas(modifier = modifier) {
        // Warm overhead foundry skylight & furnace light pools
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(TacticalColors.HazardGold.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.22f, size.height * 0.08f),
                radius = size.width * 0.72f
            ),
            radius = size.width * 0.72f,
            center = Offset(size.width * 0.22f, size.height * 0.08f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(TacticalColors.HazardAmber.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.30f),
                radius = size.width * 0.62f
            ),
            radius = size.width * 0.62f,
            center = Offset(size.width * 0.88f, size.height * 0.30f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(TacticalColors.CrimsonRed.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(size.width * 0.45f, size.height * 0.82f),
                radius = size.width * 0.60f
            ),
            radius = size.width * 0.60f,
            center = Offset(size.width * 0.45f, size.height * 0.82f)
        )

        // Subtle brass-tinted industrial floor grid
        val gridTint = TacticalColors.BrassBorder.copy(alpha = 0.06f)
        val step = 48.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawLine(gridTint, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(gridTint, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += step
        }

        // Warm drifting foundry embers & dust motes
        val moteSpecs = listOf(
            Triple(0.12f, 0.14f, TacticalColors.HazardGold),
            Triple(0.28f, 0.56f, TacticalColors.HazardAmber),
            Triple(0.45f, 0.32f, TacticalColors.CrispWhite),
            Triple(0.68f, 0.70f, TacticalColors.HazardGold),
            Triple(0.84f, 0.22f, TacticalColors.HazardAmber),
            Triple(0.91f, 0.64f, TacticalColors.CrispWhite),
            Triple(0.18f, 0.82f, TacticalColors.HazardGold),
            Triple(0.56f, 0.88f, TacticalColors.HazardAmber)
        )
        moteSpecs.forEachIndexed { idx, (xf, yf, tint) ->
            val py = ((yf - drift + 1f) % 1f) * size.height
            val px = xf * size.width
            val r = (2.0f + (idx % 3) * 1.2f).dp.toPx()
            drawCircle(tint.copy(alpha = 0.24f), radius = r * 2.1f, center = Offset(px, py))
            drawCircle(TacticalColors.CrispWhite.copy(alpha = 0.38f), radius = r * 0.65f, center = Offset(px, py))
        }
    }
}

/**
 * Chunky, tactile 3D glossy arcade button with darker bottom bevel lip & crisp top shine!
 */
@Composable
private fun Arcade3DButton(
    onClick: () -> Unit,
    topColor: Color,
    bottomColor: Color,
    lipColor: Color,
    enabled: Boolean = true,
    heightDp: Int = 52,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val activeTop = if (enabled) topColor else TacticalColors.GunmetalLight
    val activeBot = if (enabled) bottomColor else TacticalColors.Gunmetal
    val activeLip = if (enabled) lipColor else Color(0xFF19131C)

    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(activeLip)
            .clickable(enabled = enabled) { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 5.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Brush.verticalGradient(listOf(activeTop, activeBot)))
                .border(1.5.dp, TacticalColors.CrispWhite.copy(alpha = if (enabled) 0.40f else 0.12f), RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center
        ) {
            // Subtle warm top enamel shine bar
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.92f)
                    .height(10.dp)
                    .padding(top = 3.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(TacticalColors.CrispWhite.copy(alpha = if (enabled) 0.25f else 0.05f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

@Composable
private fun CrateJamBottomBar(
    currentTab: AppTab,
    onSelect: (AppTab) -> Unit
) {
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1A151C))
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NavigationBar(
            containerColor = Color(0xFF1A151C),
            contentColor = TacticalColors.CrispWhite,
            windowInsets = WindowInsets(0, 0, 0, 0),
            tonalElevation = 0.dp
        ) {
            val items = listOf(
                Triple(AppTab.PLAY, R.string.nav_play, Icons.Filled.PlayArrow to Icons.Outlined.PlayArrow),
                Triple(AppTab.VAULT, R.string.nav_vault, Icons.Filled.Security to Icons.Outlined.Security),
                Triple(AppTab.SETTINGS, R.string.nav_settings, Icons.Filled.Settings to Icons.Outlined.Settings)
            )
            items.forEach { (tab, labelRes, icons) ->
                val selected = currentTab == tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(tab) },
                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                    icon = {
                        Icon(
                            imageVector = if (selected) icons.first else icons.second,
                            contentDescription = stringResource(labelRes)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(labelRes).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF261700),
                        selectedTextColor = TacticalColors.HazardGold,
                        indicatorColor = TacticalColors.HazardGold,
                        unselectedIconColor = TacticalColors.MutedSteel,
                        unselectedTextColor = TacticalColors.MutedSteel
                    )
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    runCatching { uriHandler.openUri("https://bikram-deskninja.itch.io") }
                }
                .padding(horizontal = 16.dp, vertical = 5.dp)
                .testTag("footer_more_games_link"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.footer_more_games),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.3.sp,
                    textDecoration = TextDecoration.Underline
                ),
                color = TacticalColors.MutedSteel.copy(alpha = 0.62f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlayBoardScreen(
    state: GameUiState,
    onTapLane: (Int) -> Unit,
    onRestart: () -> Unit,
    onOpenTutorial: () -> Unit,
    onWatchExtraSlotAd: () -> Unit,
    onWatchMagnetAd: () -> Unit,
    onUseFreeMagnetBomb: () -> Unit,
    onWatchReviveAd: () -> Unit,
    onClaimWin: (Boolean) -> Unit,
    onClaimSupplyChest: (Boolean) -> Unit
) {
    val shakeX = remember { Animatable(0f) }
    val shakeY = remember { Animatable(0f) }
    LaunchedEffect(state.screenShakeTrigger) {
        if (state.screenShakeTrigger > 0L) {
            val mag = state.screenShakeIntensityDp.coerceIn(1.5f, 10.5f)
            shakeX.snapTo(state.screenShakeDirX * mag)
            shakeY.snapTo(state.screenShakeDirY * mag)
            shakeX.animateTo(0f, spring(dampingRatio = 0.28f, stiffness = Spring.StiffnessHigh))
            shakeY.animateTo(0f, spring(dampingRatio = 0.30f, stiffness = Spring.StiffnessHigh))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .offset {
                IntOffset(
                    x = shakeX.value.dp.toPx().roundToInt(),
                    y = shakeY.value.dp.toPx().roundToInt()
                )
            }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TopHudBar(
            levelNumber = state.levelNumber,
            isBossLevel = state.isBossLevel,
            cleared = state.clearedCrates,
            total = state.totalCrates,
            streak = state.progress.streak,
            coins = state.progress.coins,
            onOpenTutorial = onOpenTutorial,
            onRestart = onRestart
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.42f)
        ) {
            val fieldWidth = maxWidth
            val fieldHeight = maxHeight
            val conveyorHeight = fieldHeight * 0.70f
            val dockGap = 6.dp
            val dockHeight = (fieldHeight - conveyorHeight - dockGap).coerceAtLeast(80.dp)

            Column(modifier = Modifier.fillMaxSize()) {
                ConveyorTargetGrid(
                    columns = state.conveyorColumns,
                    columnCount = state.columnCount,
                    bossMegaCrate = state.bossMegaCrate,
                    hitFlashColumnIndices = state.hitFlashColumnIndices,
                    comboCount = state.comboCount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(conveyorHeight)
                )
                Spacer(modifier = Modifier.height(dockGap))
                DockTrackRow(
                    dockSlots = state.dockSlots,
                    extraSlotLevelsRemaining = state.progress.extraSlotLevelsRemaining,
                    onTapLockedSlot = onWatchExtraSlotAd,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dockHeight)
                )
            }

            CombatVfxCanvas(
                muzzleFlashes = state.muzzleFlashes,
                projectiles = state.projectiles,
                explosions = state.explosions,
                steamPuffs = state.steamPuffs,
                floatingTexts = state.floatingTexts,
                dockSlotCount = state.dockSlots.size.coerceAtLeast(5),
                fieldWidth = fieldWidth,
                conveyorHeight = conveyorHeight,
                dockStartY = conveyorHeight + dockGap,
                dockHeight = dockHeight
            )
        }

        CannonQueueSection(
            lanes = state.ammoLanes,
            dockSlots = state.dockSlots,
            exposedColors = state.conveyorColumns.mapNotNull { it.firstOrNull()?.color }.toSet(),
            bossExposed = state.bossMegaCrate?.isExposed == true && state.bossMegaCrate.isAlive,
            onTapLane = onTapLane,
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.78f)
        )

        MagnetBoosterButton(
            remainingCrates = state.remainingCrates,
            freeBombCount = state.progress.freeBombBoosters,
            onClick = {
                if (state.progress.freeBombBoosters > 0) onUseFreeMagnetBomb() else onWatchMagnetAd()
            }
        )
    }

    if (state.phase == GamePhase.WON && !state.showSupplyChestDialog) {
        LevelWinDialog(
            levelNumber = state.levelNumber,
            isBossLevel = state.isBossLevel,
            earnedCoins = state.pendingWinCoins,
            streak = state.progress.streak,
            hasSupplyChest = state.pendingSupplyChest != null,
            onClaim = { onClaimWin(false) },
            onClaimDouble = { onClaimWin(true) }
        )
    }

    val chestReward = state.pendingSupplyChest
    if (state.showSupplyChestDialog && chestReward != null) {
        SupplyChestDialog(
            reward = chestReward,
            streak = state.progress.streak,
            onClaim = { onClaimSupplyChest(false) },
            onClaimDouble = { onClaimSupplyChest(true) }
        )
    }

    if (state.phase == GamePhase.JAMMED) {
        JamReviveDialog(
            remainingCrates = state.remainingCrates,
            winStreak = state.progress.streak,
            onWatchRevive = onWatchReviveAd,
            onRestart = onRestart
        )
    }
}

@Composable
private fun TopHudBar(
    levelNumber: Int,
    isBossLevel: Boolean,
    cleared: Int,
    total: Int,
    streak: Int,
    coins: Int,
    onOpenTutorial: () -> Unit,
    onRestart: () -> Unit
) {
    val progressFraction = if (total > 0) cleared.toFloat() / total.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sector_progress"
    )
    val bossPulse = rememberInfiniteTransition(label = "boss_badge_pulse")
    val bossAlpha by bossPulse.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "boss_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF342D39), Color(0xFF29232E))
                )
            )
            .border(
                1.5.dp,
                if (isBossLevel) TacticalColors.CrimsonRed else TacticalColors.BrassBorder,
                RoundedCornerShape(16.dp)
            )
            .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "SECTOR $levelNumber",
                        style = MaterialTheme.typography.titleSmall,
                        color = TacticalColors.CrispWhite,
                        maxLines = 1
                    )
                    if (isBossLevel) {
                        Surface(
                            color = TacticalColors.CrimsonRed.copy(alpha = bossAlpha),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("boss_level_badge")
                        ) {
                            Text(
                                text = "BOSS LEVEL",
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalColors.CrispWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "$cleared/$total",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalColors.HazardGold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(TacticalColors.BgBottom)
                        .border(1.dp, Color(0xFF5A4E43), RoundedCornerShape(99.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                Brush.horizontalGradient(
                                    if (isBossLevel) listOf(TacticalColors.CrimsonRed, TacticalColors.HazardGold)
                                    else listOf(TacticalColors.HazardAmber, TacticalColors.HazardGold)
                                )
                            )
                    )
                }
            }

            // Brushed gold coin pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(0xFF332508))
                    .border(1.5.dp, TacticalColors.HazardGold, RoundedCornerShape(11.dp))
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.MonetizationOn,
                    contentDescription = "Coins",
                    tint = TacticalColors.HazardGold,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = coins.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    color = TacticalColors.HazardGold
                )
            }

            IconButton(
                onClick = onOpenTutorial,
                modifier = Modifier.testTag("hud_help_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                    contentDescription = "How to play",
                    tint = TacticalColors.HazardGold,
                    modifier = Modifier.size(21.dp)
                )
            }

            IconButton(
                onClick = onRestart,
                modifier = Modifier.testTag("hud_restart_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Restart sector",
                    tint = TacticalColors.CrispWhite,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // Compact 3-slot Win-Streak Supply Chest Meter: [●] [●] [🎁]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Win streak",
                    tint = TacticalColors.HazardAmber,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "STREAK $streak",
                    style = MaterialTheme.typography.labelSmall,
                    color = TacticalColors.MutedSteel,
                    fontSize = 10.sp
                )
            }
            StreakChestMeter(streak = streak, compact = true)
        }
    }
}

@Composable
private fun StreakChestMeter(
    streak: Int,
    compact: Boolean = false
) {
    val cyclePos = when {
        streak <= 0 -> 0
        streak % 3 == 0 -> 3
        else -> streak % 3
    }
    val dotSize = if (compact) 11.dp else 16.dp
    val iconSize = if (compact) 15.dp else 20.dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(Color(0xFF1F1922))
            .border(1.dp, TacticalColors.BrassBorder.copy(alpha = 0.65f), RoundedCornerShape(99.dp))
            .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = if (compact) 3.dp else 5.dp)
            .testTag("streak_chest_meter")
    ) {
        for (slot in 1..2) {
            val filled = cyclePos >= slot
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(if (filled) TacticalColors.HazardGold else Color(0xFF3A323F))
                    .border(
                        1.dp,
                        if (filled) Color(0xFFFFF8EC) else TacticalColors.SteelBorder,
                        CircleShape
                    )
            )
        }
        val chestReady = cyclePos == 3
        Icon(
            imageVector = Icons.Filled.CardGiftcard,
            contentDescription = "Supply Chest reward slot",
            tint = if (chestReady) TacticalColors.HazardGold else TacticalColors.MutedSteel.copy(alpha = 0.65f),
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun ConveyorTargetGrid(
    columns: List<List<CrateItem>>,
    columnCount: Int,
    bossMegaCrate: BossMegaCrate?,
    hitFlashColumnIndices: Set<Int>,
    comboCount: Int,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "conveyor_belt")
    val beltOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "belt_phase"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF23262A), TacticalColors.ConveyorDark)
                )
            )
            .border(
                width = 2.dp,
                brush = Brush.verticalGradient(
                    listOf(TacticalColors.BrassBorder, Color(0xFF695023))
                ),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        // Cast-iron Sunset Foundry conveyor track with yellow/black industrial hazard rails
        Canvas(modifier = Modifier.fillMaxSize()) {
            val railW = 9.dp.toPx()
            val stripeH = 14.dp.toPx()
            val scrollY = beltOffset * stripeH * 2f

            // Dark rail backing
            drawRect(Color(0xFF15171A), topLeft = Offset.Zero, size = Size(railW, size.height))
            drawRect(Color(0xFF15171A), topLeft = Offset(size.width - railW, 0f), size = Size(railW, size.height))

            var y = -stripeH * 2f + scrollY
            while (y < size.height + stripeH * 2f) {
                // Cast-iron conveyor roller slat
                drawRect(
                    color = TacticalColors.ConveyorStripe,
                    topLeft = Offset(railW, y),
                    size = Size(size.width - railW * 2f, 6.dp.toPx())
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.05f),
                    start = Offset(railW, y + 1f),
                    end = Offset(size.width - railW, y + 1f),
                    strokeWidth = 1f
                )
                // Chunky yellow-and-black industrial caution stripes
                val leftPath = Path().apply {
                    moveTo(0f, y)
                    lineTo(railW, y + 7.dp.toPx())
                    lineTo(railW, y + 15.dp.toPx())
                    lineTo(0f, y + 8.dp.toPx())
                    close()
                }
                val rightPath = Path().apply {
                    moveTo(size.width - railW, y + 7.dp.toPx())
                    lineTo(size.width, y)
                    lineTo(size.width, y + 8.dp.toPx())
                    lineTo(size.width - railW, y + 15.dp.toPx())
                    close()
                }
                drawPath(leftPath, TacticalColors.HazardGold.copy(alpha = 0.88f))
                drawPath(rightPath, TacticalColors.HazardGold.copy(alpha = 0.88f))
                y += stripeH * 2f
            }

            // Lane divider tracks with warm amber directional chevron arrows
            val usableW = size.width - railW * 2f
            val colW = usableW / columnCount.coerceAtLeast(1)
            for (i in 0 until columnCount) {
                val cx = railW + colW * (i + 0.5f)
                val cy = beltOffset * size.height
                val chev = Path().apply {
                    moveTo(cx - 8.dp.toPx(), cy - 5.dp.toPx())
                    lineTo(cx, cy + 3.dp.toPx())
                    lineTo(cx + 8.dp.toPx(), cy - 5.dp.toPx())
                }
                drawPath(
                    chev,
                    TacticalColors.HazardAmber.copy(alpha = 0.24f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(2.5.dp.toPx(), cap = StrokeCap.Round)
                )

                if (i > 0) {
                    val lx = railW + colW * i
                    drawLine(
                        TacticalColors.BrassBorder.copy(alpha = 0.26f),
                        Offset(lx, 0f),
                        Offset(lx, size.height),
                        strokeWidth = 2f
                    )
                }
            }

            // Warm amber-gold industrial firing line rail
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        TacticalColors.HazardAmber,
                        TacticalColors.HazardGold,
                        TacticalColors.HazardAmber,
                        Color.Transparent
                    )
                ),
                topLeft = Offset(0f, size.height - 4.dp.toPx()),
                size = Size(size.width, 4.dp.toPx())
            )
        }

        // Boss Mega-Crate spanning 2-3 center columns at the top/back of the conveyor!
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (bossMegaCrate != null && bossMegaCrate.isAlive) {
                val bossShake = remember { Animatable(0f) }
                LaunchedEffect(bossMegaCrate.recoilTick) {
                    if (bossMegaCrate.recoilTick > 0L) {
                        bossShake.snapTo(-4.5f)
                        bossShake.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessHigh))
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .offset { IntOffset(0, bossShake.value.dp.toPx().roundToInt()) },
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val leftSpacerCols = bossMegaCrate.startCol
                    val rightSpacerCols = (columnCount - bossMegaCrate.startCol - bossMegaCrate.spanCols).coerceAtLeast(0)
                    if (leftSpacerCols > 0) Spacer(modifier = Modifier.weight(leftSpacerCols.toFloat()))
                    BossMegaCrateCanvas(
                        hp = bossMegaCrate.hp,
                        maxHp = bossMegaCrate.maxHp,
                        isExposed = bossMegaCrate.isExposed,
                        isHitFlashing = bossMegaCrate.isHitFlashing,
                        modifier = Modifier
                            .weight(bossMegaCrate.spanCols.toFloat())
                            .fillMaxHeight()
                            .testTag("boss_mega_crate")
                    )
                    if (rightSpacerCols > 0) Spacer(modifier = Modifier.weight(rightSpacerCols.toFloat()))
                }
            }

            // Tactile matte-enamel supply crates (NORMAL, ARMORED, TNT)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (c in 0 until columnCount) {
                    val colCrates = columns.getOrNull(c).orEmpty()
                    val maxVisible = if (bossMegaCrate != null && bossMegaCrate.isAlive) 4 else 5
                    val visible = colCrates.take(maxVisible)
                    val overflowCount = (colCrates.size - maxVisible).coerceAtLeast(0)
                    val columnHitFlash = c in hitFlashColumnIndices

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.Bottom),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (overflowCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFF3A2E38))
                                        .border(1.dp, TacticalColors.BrassBorder.copy(alpha = 0.85f), RoundedCornerShape(7.dp))
                                        .padding(horizontal = 7.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "+$overflowCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TacticalColors.CrispWhite,
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            visible.asReversed().forEachIndexed { revIdx, crate ->
                                val isFront = revIdx == visible.lastIndex
                                MilitaryCrateCanvas(
                                    color = crate.color,
                                    isExposedFront = isFront,
                                    isHitFlashing = isFront && columnHitFlash,
                                    type = crate.type,
                                    hp = crate.hp,
                                    maxHp = crate.maxHp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f, fill = false)
                                        .height(50.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = comboCount >= 3,
            enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
            exit = fadeOut(tween(220)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
        ) {
            Surface(
                color = TacticalColors.HazardGold,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(2.dp, Color.White),
                shadowElevation = 8.dp
            ) {
                Text(
                    text = "COMBO x$comboCount!",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFF241500),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun DockTrackRow(
    dockSlots: List<DockSlotState>,
    extraSlotLevelsRemaining: Int,
    onTapLockedSlot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "dock_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.50f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF352E3B), Color(0xFF231E27)))
            )
            .border(1.8.dp, TacticalColors.BrassBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        dockSlots.forEach { slot ->
            if (slot.isLocked) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTapLockedSlot() }
                        .testTag("dock_locked_ad_slot")
                        .semantics { contentDescription = "Unlock extra firing pad by watching an ad" },
                    contentAlignment = Alignment.Center
                ) {
                    PadlockedGrateCanvas(
                        pulseAlpha = pulseAlpha,
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = TacticalColors.HazardGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "+1 SLOT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TacticalColors.HazardGold,
                            fontSize = 10.sp
                        )
                        Surface(
                            color = TacticalColors.HazardGold,
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = "AD",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF241600),
                                fontSize = 9.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            } else {
                val unit = slot.unit
                val recoilAnim = remember { Animatable(0f) }
                LaunchedEffect(slot.recoilTick) {
                    if (slot.recoilTick > 0L) {
                        recoilAnim.snapTo(1f)
                        recoilAnim.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessHigh
                            )
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    SteelFiringPadCanvas(
                        accentColor = unit?.color?.primary ?: TacticalColors.HazardGold,
                        isTargetLocked = slot.isFiringTarget,
                        pulseAlpha = pulseAlpha,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (slot.index == GameViewModel.EXTRA_SLOT_INDEX && extraSlotLevelsRemaining > 0 && unit == null) {
                        Text(
                            text = "OPEN",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalColors.TacticalGreen,
                            fontSize = 9.sp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                        )
                    }

                    if (unit != null) {
                        CannonTurretCanvas(
                            color = unit.color,
                            ammoCount = unit.remainingAmmo,
                            barrelRecoilFraction = recoilAnim.value,
                            barrelHeat = slot.heatLevel,
                            isActive = true,
                            showBadge = true,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(1.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CannonQueueSection(
    lanes: List<List<AmmoUnit>>,
    dockSlots: List<DockSlotState>,
    exposedColors: Set<CrateColor>,
    bossExposed: Boolean,
    onTapLane: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val hasFreeSlot = dockSlots.any { !it.isLocked && it.unit == null }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF352E3B), Color(0xFF231E27)))
            )
            .border(1.5.dp, TacticalColors.SteelBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CANNON BAY — TAP TO DEPLOY",
                style = MaterialTheme.typography.labelSmall,
                color = TacticalColors.MutedSteel
            )
            Surface(
                color = if (hasFreeSlot) TacticalColors.TacticalGreen.copy(alpha = 0.2f) else TacticalColors.CrimsonRed.copy(alpha = 0.22f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = if (hasFreeSlot) "READY" else "PADS FULL",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasFreeSlot) TacticalColors.TacticalGreen else TacticalColors.CrimsonRed,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            lanes.forEachIndexed { laneIdx, lane ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val frontUnit = lane.firstOrNull()
                    val nextUnit = lane.getOrNull(1)
                    val remainingAfterNext = (lane.size - 2).coerceAtLeast(0)

                    if (frontUnit != null) {
                        val isMatch = frontUnit.color in exposedColors || bossExposed
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.25f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isMatch) {
                                        Brush.verticalGradient(
                                            listOf(frontUnit.color.primary.copy(alpha = 0.34f), Color(0xFF2B2430))
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF3B3342), Color(0xFF26202B))
                                        )
                                    }
                                )
                                .border(
                                    width = if (isMatch) 2.2.dp else 1.2.dp,
                                    color = if (isMatch) TacticalColors.HazardGold else TacticalColors.SteelBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onTapLane(laneIdx) }
                                .testTag("ammo_lane_$laneIdx")
                                .semantics {
                                    contentDescription = "Deploy ${frontUnit.color.displayName} cannon with ${frontUnit.remainingAmmo} ammo"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            CannonTurretCanvas(
                                color = frontUnit.color,
                                ammoCount = frontUnit.remainingAmmo,
                                isActive = true,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                            )
                            if (isMatch) {
                                Surface(
                                    color = TacticalColors.HazardGold,
                                    shape = RoundedCornerShape(5.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                ) {
                                    Text(
                                        text = "HIT!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF241500),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 8.sp,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.25f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1F1A24).copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "EMPTY",
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalColors.MutedSteel.copy(alpha = 0.35f),
                                fontSize = 10.sp
                            )
                        }
                    }

                    if (nextUnit != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.72f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFF26202C).copy(alpha = 0.65f))
                                .alpha(0.68f),
                            contentAlignment = Alignment.Center
                        ) {
                            CannonTurretCanvas(
                                color = nextUnit.color,
                                ammoCount = nextUnit.remainingAmmo,
                                isActive = false,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                            )
                            if (remainingAfterNext > 0) {
                                Surface(
                                    color = Color(0xFF141016).copy(alpha = 0.88f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(2.dp)
                                ) {
                                    Text(
                                        text = "+$remainingAfterNext",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TacticalColors.CrispWhite,
                                        fontSize = 9.sp,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(0.72f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MagnetBoosterButton(
    remainingCrates: Int,
    freeBombCount: Int,
    onClick: () -> Unit
) {
    val isFree = freeBombCount > 0
    Arcade3DButton(
        onClick = onClick,
        enabled = remainingCrates > 0,
        topColor = if (isFree) Color(0xFF4ADE80) else Color(0xFFFFE45C),
        bottomColor = if (isFree) TacticalColors.TacticalGreen else Color(0xFFFFB700),
        lipColor = if (isFree) TacticalColors.TacticalGreenDeep else Color(0xFFA66B00),
        heightDp = 54,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("magnet_bomb_booster_button")
    ) {
        Icon(
            Icons.Filled.Bolt,
            contentDescription = null,
            tint = if (isFree) Color(0xFF042612) else Color(0xFF261600),
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.booster_magnet_short),
            style = MaterialTheme.typography.titleMedium,
            color = if (isFree) Color(0xFF042612) else Color(0xFF261600),
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "BLAST TOP COLOR",
            style = MaterialTheme.typography.labelSmall,
            color = if (isFree) Color(0xFF083D1E) else Color(0xFF4F3000),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.weight(1f))
        Surface(
            color = if (isFree) Color(0xFF042612) else Color(0xFF261600),
            shape = RoundedCornerShape(7.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (isFree) {
                    Text(
                        text = "FREE x$freeBombCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF4ADE80),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                } else {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = TacticalColors.HazardGold, modifier = Modifier.size(12.dp))
                    Text(
                        text = "AD",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalColors.HazardGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun HowToPlayTutorialOverlay(onComplete: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = onComplete,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xCC120E14))
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                shape = RoundedCornerShape(26.dp),
                color = TacticalColors.BgDeepPanel,
                border = androidx.compose.foundation.BorderStroke(2.5.dp, TacticalColors.HazardGold)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "HOW TO PLAY",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TacticalColors.HazardGold
                        )
                        TextButton(
                            onClick = onComplete,
                            modifier = Modifier.testTag("tutorial_skip_button")
                        ) {
                            Text("SKIP", color = TacticalColors.MutedSteel)
                        }
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(295.dp)
                    ) { page ->
                        when (page) {
                            0 -> TutorialCardContent(
                                title = "1. Match the Colors!",
                                body = "Look at the front row of crates sliding down. Tap a matching-color Cannon at the bottom to jump into the firing pad!",
                                illustration = {
                                    Box(modifier = Modifier.fillMaxWidth().height(155.dp)) {
                                        TutorialIllustrationCard1(modifier = Modifier.fillMaxSize())
                                        MilitaryCrateCanvas(
                                            color = CrateColor.CRIMSON,
                                            isExposedFront = true,
                                            modifier = Modifier
                                                .size(68.dp, 48.dp)
                                                .align(Alignment.TopCenter)
                                                .padding(top = 12.dp)
                                        )
                                        CannonTurretCanvas(
                                            color = CrateColor.CRIMSON,
                                            ammoCount = 6,
                                            modifier = Modifier
                                                .size(76.dp)
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = 8.dp)
                                        )
                                    }
                                }
                            )

                            1 -> TutorialCardContent(
                                title = "2. Watch It Blast!",
                                body = "Your Cannon fires automatically at matching crates! When its ammo counts down (6 → 0), it pops off and frees up the pad.",
                                illustration = {
                                    Box(modifier = Modifier.fillMaxWidth().height(155.dp)) {
                                        TutorialIllustrationCard2(modifier = Modifier.fillMaxSize())
                                        MilitaryCrateCanvas(
                                            color = CrateColor.ELECTRIC,
                                            isExposedFront = true,
                                            isHitFlashing = true,
                                            modifier = Modifier
                                                .size(68.dp, 48.dp)
                                                .align(Alignment.TopCenter)
                                                .padding(top = 12.dp)
                                        )
                                        CannonTurretCanvas(
                                            color = CrateColor.ELECTRIC,
                                            ammoCount = 3,
                                            barrelRecoilFraction = 0.5f,
                                            barrelHeat = 0.7f,
                                            modifier = Modifier
                                                .size(76.dp)
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = 8.dp)
                                        )
                                    }
                                }
                            )

                            else -> TutorialCardContent(
                                title = "3. Don't Cause a Crate Jam!",
                                body = "Only pick Cannons that can shoot the FRONT row right now! If all 4 pads fill up with Cannons that have no matching crates to shoot, you get JAMMED and lose. Plan ahead, or unlock the 5th pad!",
                                illustration = {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(155.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Brush.verticalGradient(listOf(Color(0xFF381C22), Color(0xFF1E1820))))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.SpaceBetween,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Warning, contentDescription = null, tint = TacticalColors.CrimsonRed, modifier = Modifier.size(22.dp))
                                            Text("4/4 PADS JAMMED!", style = MaterialTheme.typography.titleSmall, color = TacticalColors.CrimsonRed)
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(CrateColor.CRIMSON, CrateColor.ELECTRIC, CrateColor.TACTICAL, CrateColor.HAZARD).forEach { c ->
                                                Box(modifier = Modifier.weight(1f).height(68.dp), contentAlignment = Alignment.Center) {
                                                    SteelFiringPadCanvas(TacticalColors.CrimsonRed, false, 1f, Modifier.fillMaxSize())
                                                    CannonTurretCanvas(c, 4, modifier = Modifier.fillMaxSize().padding(3.dp))
                                                }
                                            }
                                        }
                                        Text("Keep pads open or unlock +1 SLOT (AD)!", style = MaterialTheme.typography.labelSmall, color = TacticalColors.HazardGold)
                                    }
                                }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(3) { index ->
                            val selected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 26.dp else 8.dp, 8.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) TacticalColors.HazardGold else TacticalColors.SteelBorder)
                            )
                        }
                    }

                    if (pagerState.currentPage < 2) {
                        Arcade3DButton(
                            onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                            topColor = Color(0xFFFFE45C),
                            bottomColor = Color(0xFFFFB700),
                            lipColor = Color(0xFFA66B00),
                            heightDp = 52,
                            modifier = Modifier.fillMaxWidth().testTag("tutorial_next_button")
                        ) {
                            Text("NEXT", style = MaterialTheme.typography.titleMedium, color = Color(0xFF261600), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Arcade3DButton(
                            onClick = onComplete,
                            topColor = Color(0xFF4ADE80),
                            bottomColor = TacticalColors.TacticalGreen,
                            lipColor = TacticalColors.TacticalGreenDeep,
                            heightDp = 54,
                            modifier = Modifier.fillMaxWidth().testTag("tutorial_lets_blast_button")
                        ) {
                            Text(
                                text = stringResource(R.string.tutorial_lets_blast),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF042612),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialCardContent(
    title: String,
    body: String,
    illustration: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        illustration()
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = TacticalColors.CrispWhite, textAlign = TextAlign.Center)
        Text(text = body, style = MaterialTheme.typography.bodyMedium, color = TacticalColors.MutedSteel, textAlign = TextAlign.Center, lineHeight = 19.sp)
    }
}

@Composable
private fun LevelWinDialog(
    levelNumber: Int,
    isBossLevel: Boolean,
    earnedCoins: Int,
    streak: Int,
    hasSupplyChest: Boolean,
    onClaim: () -> Unit,
    onClaimDouble: () -> Unit
) {
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = TacticalColors.BgDeepPanel,
            border = androidx.compose.foundation.BorderStroke(2.5.dp, TacticalColors.HazardGold)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(68.dp).clip(CircleShape).background(TacticalColors.HazardGold.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = TacticalColors.HazardGold, modifier = Modifier.size(42.dp))
                }

                if (isBossLevel) {
                    Surface(
                        color = TacticalColors.CrimsonRed,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "BOSS 3X PAYOUT!",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalColors.CrispWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Text("SECTOR $levelNumber CLEARED!", style = MaterialTheme.typography.headlineSmall, color = TacticalColors.CrispWhite, textAlign = TextAlign.Center)

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatBadge(Icons.Filled.MonetizationOn, "+$earnedCoins", TacticalColors.HazardGold)
                    StatBadge(Icons.Filled.LocalFireDepartment, "STREAK $streak", TacticalColors.HazardAmber)
                }

                // 3-slot Win-Streak Supply Chest Meter inside Level Complete dialog
                StreakChestMeter(streak = streak, compact = false)

                Spacer(modifier = Modifier.height(2.dp))

                Arcade3DButton(
                    onClick = onClaimDouble,
                    topColor = Color(0xFFFFE45C),
                    bottomColor = Color(0xFFFFB700),
                    lipColor = Color(0xFFA66B00),
                    heightDp = 54,
                    modifier = Modifier.fillMaxWidth().testTag("win_claim_2x_button")
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = Color(0xFF261600), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("CLAIM 2X (+${earnedCoins * 2})", style = MaterialTheme.typography.titleSmall, color = Color(0xFF261600), fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onClaim,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("win_claim_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, TacticalColors.SteelBorder)
                ) {
                    Text(
                        text = if (hasSupplyChest) "CLAIM +$earnedCoins & OPEN CHEST" else "CLAIM +$earnedCoins",
                        style = MaterialTheme.typography.titleSmall,
                        color = TacticalColors.CrispWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun SupplyChestDialog(
    reward: SupplyChestReward,
    streak: Int,
    onClaim: () -> Unit,
    onClaimDouble: () -> Unit
) {
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF33262E),
            border = androidx.compose.foundation.BorderStroke(3.dp, TacticalColors.HazardGold)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(TacticalColors.HazardGold.copy(alpha = 0.26f))
                        .border(2.dp, TacticalColors.HazardGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.CardGiftcard,
                        contentDescription = "Supply Chest",
                        tint = TacticalColors.HazardGold,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Text(
                    text = "SUPPLY CHEST!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TacticalColors.HazardGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "$streak Wins in a Row! You unlocked Foundry Supply Loot:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TacticalColors.MutedSteel,
                    textAlign = TextAlign.Center
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatBadge(Icons.Filled.MonetizationOn, "+${reward.coins}", TacticalColors.HazardGold)
                    StatBadge(Icons.Filled.Bolt, "+${reward.bombBoosters} BOMB", TacticalColors.TacticalGreen)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Arcade3DButton(
                    onClick = onClaimDouble,
                    topColor = Color(0xFFFFE45C),
                    bottomColor = Color(0xFFFFB700),
                    lipColor = Color(0xFFA66B00),
                    heightDp = 54,
                    modifier = Modifier.fillMaxWidth().testTag("chest_claim_2x_ad_button")
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = Color(0xFF261600), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "WATCH AD: 2X CHEST LOOT",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color(0xFF261600),
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onClaim,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("chest_claim_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, TacticalColors.BrassBorder)
                ) {
                    Text(
                        text = "CLAIM +${reward.coins} & +${reward.bombBoosters} BOMB",
                        style = MaterialTheme.typography.titleSmall,
                        color = TacticalColors.CrispWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun JamReviveDialog(
    remainingCrates: Int,
    winStreak: Int,
    onWatchRevive: () -> Unit,
    onRestart: () -> Unit
) {
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = TacticalColors.BgDeepPanel,
            border = androidx.compose.foundation.BorderStroke(2.5.dp, TacticalColors.CrimsonRed)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(68.dp).clip(CircleShape).background(TacticalColors.CrimsonRed.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = TacticalColors.CrimsonRed, modifier = Modifier.size(42.dp))
                }

                Text(stringResource(R.string.dialog_jam_title), style = MaterialTheme.typography.headlineSmall, color = TacticalColors.CrispWhite)
                Text(
                    text = "Only $remainingCrates crates left! Clear the jammed pads and keep blasting.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TacticalColors.MutedSteel,
                    textAlign = TextAlign.Center
                )

                if (winStreak > 0) {
                    Surface(
                        color = Color(0xFF3A2408),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, TacticalColors.HazardAmber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Don't lose your $winStreak-win streak & Supply Chest progress!",
                            style = MaterialTheme.typography.labelLarge,
                            color = TacticalColors.HazardAmber,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Arcade3DButton(
                    onClick = onWatchRevive,
                    topColor = Color(0xFF4ADE80),
                    bottomColor = TacticalColors.TacticalGreen,
                    lipColor = TacticalColors.TacticalGreenDeep,
                    heightDp = 54,
                    modifier = Modifier.fillMaxWidth().testTag("jam_revive_ad_button")
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = Color(0xFF042612), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.dialog_revive_ad), style = MaterialTheme.typography.labelLarge, color = Color(0xFF042612), fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("jam_restart_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, TacticalColors.SteelBorder)
                ) {
                    Text(stringResource(R.string.dialog_restart), style = MaterialTheme.typography.titleSmall, color = TacticalColors.MutedSteel)
                }
            }
        }
    }
}

@Composable
private fun StatBadge(icon: ImageVector, label: String, tint: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(11.dp))
            .background(Color(0xFF1A151D))
            .border(1.5.dp, tint, RoundedCornerShape(11.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(text = label, style = MaterialTheme.typography.titleSmall, color = tint)
    }
}

@Composable
private fun VaultScreen(state: GameUiState, onUpgrade: (VaultItemType) -> Unit) {
    val progress = state.progress
    val totalBaseLevel = progress.ammoRackLevel + progress.commandDeskLevel + progress.reinforcedVaultLevel

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF352C38)),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(2.dp, TacticalColors.BrassBorder)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.vault_title), style = MaterialTheme.typography.headlineSmall, color = TacticalColors.CrispWhite)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Base Power Lv $totalBaseLevel / 30", style = MaterialTheme.typography.bodyMedium, color = TacticalColors.HazardGold)
                }
                StatBadge(Icons.Filled.MonetizationOn, "${progress.coins}", TacticalColors.HazardGold)
            }
        }

        val items = listOf(
            Triple(VaultItemType.AMMO_RACK, Icons.Filled.Speed, TacticalColors.ElectricBlue),
            Triple(VaultItemType.COMMAND_DESK, Icons.Filled.EmojiEvents, TacticalColors.HazardGold),
            Triple(VaultItemType.REINFORCED_VAULT, Icons.Filled.Shield, TacticalColors.TacticalGreen)
        )

        items.forEach { (type, icon, accent) ->
            val currentLvl = progress.levelOf(type)
            val isMax = currentLvl >= type.maxLevel
            val cost = type.upgradeCost(currentLvl)
            val canAfford = progress.coins >= cost && !isMax

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2E2733)),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.5.dp,
                    if (canAfford) accent else TacticalColors.SteelBorder
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.2f))
                                .border(1.5.dp, accent, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = icon, contentDescription = type.title, tint = accent, modifier = Modifier.size(28.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(type.title.uppercase(), style = MaterialTheme.typography.titleMedium, color = TacticalColors.CrispWhite)
                            Text(type.subtitle, style = MaterialTheme.typography.bodyMedium, color = TacticalColors.MutedSteel)
                        }

                        Surface(color = accent.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "LV $currentLvl",
                                style = MaterialTheme.typography.titleSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(TacticalColors.BgBottom)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(currentLvl.toFloat() / type.maxLevel.toFloat())
                                .clip(RoundedCornerShape(99.dp))
                                .background(accent)
                        )
                    }

                    Arcade3DButton(
                        onClick = { onUpgrade(type) },
                        enabled = !isMax,
                        topColor = if (canAfford) Color(0xFFFFD15C) else Color(0xFF473F4D),
                        bottomColor = if (canAfford) TacticalColors.HazardGold else Color(0xFF322C36),
                        lipColor = if (canAfford) TacticalColors.HazardGoldDeep else Color(0xFF1C171F),
                        heightDp = 48,
                        modifier = Modifier.fillMaxWidth().testTag("vault_upgrade_${type.name.lowercase()}")
                    ) {
                        if (isMax) {
                            Text("MAXED OUT", style = MaterialTheme.typography.titleSmall, color = TacticalColors.CrispWhite)
                        } else {
                            Icon(
                                Icons.Filled.MonetizationOn,
                                contentDescription = null,
                                tint = if (canAfford) Color(0xFF261600) else TacticalColors.MutedSteel,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "UPGRADE — $cost COINS",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (canAfford) Color(0xFF261600) else TacticalColors.MutedSteel,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    state: GameUiState,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onReplayTutorial: () -> Unit,
    onResetProgress: () -> Unit
) {
    var showResetDialog by remember { mutableStateOf(false) }
    val progress = state.progress
    val gameIdConfigured = UnityAdsManager.GAME_ID.isNotBlank() &&
        UnityAdsManager.GAME_ID != "YOUR_ANDROID_GAME_ID" &&
        UnityAdsManager.GAME_ID != "YOUR_UNITY_GAME_ID"

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall, color = TacticalColors.CrispWhite)

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2E2733)),
            shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, TacticalColors.SteelBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsToggleRow(
                    icon = Icons.Filled.MusicNote,
                    title = "Background Music",
                    subtitle = "112 BPM A-minor tactical factory groove",
                    checked = progress.musicEnabled,
                    onCheckedChange = onToggleMusic,
                    testTag = "settings_music_switch"
                )
                SettingsToggleRow(
                    icon = Icons.Filled.VolumeUp,
                    title = stringResource(R.string.settings_sound),
                    subtitle = "Cannon thump, crate crunch & harmonic chimes",
                    checked = progress.soundEnabled,
                    onCheckedChange = onToggleSound,
                    testTag = "settings_sound_switch"
                )
                SettingsToggleRow(
                    icon = Icons.Filled.Vibration,
                    title = stringResource(R.string.settings_haptics),
                    subtitle = "Crisp tactile pulses on tap & blast",
                    checked = progress.hapticsEnabled,
                    onCheckedChange = onToggleHaptics,
                    testTag = "settings_haptics_switch"
                )
            }
        }

        Arcade3DButton(
            onClick = onReplayTutorial,
            topColor = Color(0xFF4FB3FF),
            bottomColor = TacticalColors.ElectricBlue,
            lipColor = TacticalColors.ElectricBlueDeep,
            heightDp = 50,
            modifier = Modifier.fillMaxWidth().testTag("settings_replay_tutorial_button")
        ) {
            Icon(Icons.Filled.School, contentDescription = null, tint = Color(0xFF001C33))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.settings_replay_tutorial).uppercase(), style = MaterialTheme.typography.titleSmall, color = Color(0xFF001C33), fontWeight = FontWeight.Bold)
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2E2733)),
            shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, TacticalColors.SteelBorder)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${progress.currentLevel}", style = MaterialTheme.typography.headlineSmall, color = TacticalColors.HazardGold)
                    Text("SECTOR", style = MaterialTheme.typography.labelSmall, color = TacticalColors.MutedSteel)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${progress.bestStreak}", style = MaterialTheme.typography.headlineSmall, color = TacticalColors.TacticalGreen)
                    Text("BEST STREAK", style = MaterialTheme.typography.labelSmall, color = TacticalColors.MutedSteel)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${progress.coins}", style = MaterialTheme.typography.headlineSmall, color = TacticalColors.ElectricBlue)
                    Text("COINS", style = MaterialTheme.typography.labelSmall, color = TacticalColors.MutedSteel)
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2E2733)),
            shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, TacticalColors.SteelBorder)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Filled.Tv, contentDescription = null, tint = if (gameIdConfigured) TacticalColors.TacticalGreen else TacticalColors.HazardGold)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (gameIdConfigured) "Unity Ads Live Mode Active" else "Unity Ads Ready to Configure",
                        style = MaterialTheme.typography.titleSmall,
                        color = TacticalColors.CrispWhite
                    )
                    Text(
                        text = if (gameIdConfigured) "Rewarded placement (Rewarded_Android) active." else "Replace GAME_ID in UnityAdsManager.kt with your live Unity Game ID.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TacticalColors.MutedSteel
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        OutlinedButton(
            onClick = { showResetDialog = true },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_reset_button"),
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, TacticalColors.CrimsonRed.copy(alpha = 0.75f))
        ) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = TacticalColors.CrimsonRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.settings_reset), style = MaterialTheme.typography.titleSmall, color = TacticalColors.CrimsonRed)
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = TacticalColors.BgDeepPanel,
            title = { Text(stringResource(R.string.settings_reset_confirm_title), style = MaterialTheme.typography.titleMedium, color = TacticalColors.CrispWhite) },
            text = { Text(stringResource(R.string.settings_reset_confirm_body), style = MaterialTheme.typography.bodyMedium, color = TacticalColors.MutedSteel) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalColors.CrimsonRed)
                ) { Text("RESET", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("CANCEL", color = TacticalColors.MutedSteel) }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, contentDescription = title, tint = TacticalColors.HazardGold, modifier = Modifier.size(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = TacticalColors.CrispWhite)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = TacticalColors.MutedSteel)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF261600),
                checkedTrackColor = TacticalColors.HazardGold,
                uncheckedThumbColor = TacticalColors.MutedSteel,
                uncheckedTrackColor = TacticalColors.GunmetalLight
            )
        )
    }
}

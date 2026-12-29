package com.bikramdeskninja.cratejam

import android.app.Application
import android.os.SystemClock
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

enum class HapticSignal {
    LIGHT,
    EXPLOSION,
    SUCCESS,
    ERROR
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = PreferencesRepository(application)
    val soundEngine = SoundEngine()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _haptics = MutableSharedFlow<HapticSignal>(extraBufferCapacity = 24)
    val haptics: SharedFlow<HapticSignal> = _haptics.asSharedFlow()

    private var nextEffectId = 1L
    private var gameLoopJob: Job? = null
    private var jamTimerJob: Job? = null
    private var statusClearJob: Job? = null
    private val vfxRandom = Random(4242L)

    init {
        val saved = repo.load()
        soundEngine.soundEnabled = saved.soundEnabled
        soundEngine.musicEnabled = saved.musicEnabled
        loadLevel(saved.currentLevel, saved, forceShowTutorial = !saved.hasSeenTutorial)
        startAutoFireLoop()
    }

    fun onAppResumed() {
        soundEngine.onResume()
    }

    fun onAppPaused() {
        soundEngine.onPause()
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun openTutorial() {
        _uiState.update { it.copy(showTutorial = true) }
    }

    fun completeTutorial() {
        val updated = _uiState.value.progress.copy(hasSeenTutorial = true)
        repo.save(updated)
        soundEngine.playCannonLock()
        _uiState.update { it.copy(progress = updated, showTutorial = false) }
    }

    private fun loadLevel(
        levelNumber: Int,
        progress: PlayerProgress,
        forceShowTutorial: Boolean = false
    ) {
        jamTimerJob?.cancel()
        val generated = LevelGenerator.generate(levelNumber)
        val extraUnlocked = progress.extraSlotLevelsRemaining > 0
        val boss = generated.bossMegaCrate?.let {
            it.copy(isExposed = isBossExposed(it, generated.conveyorColumns))
        }
        val slots = (0 until TOTAL_DOCK_SLOTS).map { idx ->
            DockSlotState(
                index = idx,
                isLocked = idx == EXTRA_SLOT_INDEX && !extraUnlocked,
                unit = null,
                heatLevel = 0f,
                isFiringTarget = false
            )
        }
        _uiState.value = GameUiState(
            currentTab = _uiState.value.currentTab,
            progress = progress,
            showTutorial = forceShowTutorial,
            levelNumber = generated.levelNumber,
            isBossLevel = generated.isBossLevel,
            bossMegaCrate = boss,
            columnCount = generated.columnCount,
            conveyorColumns = generated.conveyorColumns,
            dockSlots = refreshTargetLocks(slots, generated.conveyorColumns, boss),
            ammoLanes = generated.ammoLanes,
            totalCrates = generated.totalCrates,
            remainingCrates = generated.totalCrates,
            comboCount = 0,
            phase = GamePhase.PLAYING,
            pendingWinCoins = 0,
            winCoinsClaimed = false,
            pendingSupplyChest = null,
            showSupplyChestDialog = false,
            supplyChestClaimed = false,
            pendingInterstitialAfterChest = false,
            statusBanner = null,
            reviveUsedThisLevel = false
        )
    }

    private fun isBossExposed(
        boss: BossMegaCrate?,
        columns: List<List<CrateItem>>
    ): Boolean {
        if (boss == null || !boss.isAlive) return false
        for (c in boss.startCol..boss.endColInclusive) {
            if (columns.getOrNull(c).isNullOrEmpty()) return true
        }
        return false
    }

    private fun refreshTargetLocks(
        slots: List<DockSlotState>,
        columns: List<List<CrateItem>>,
        boss: BossMegaCrate?
    ): List<DockSlotState> {
        val exposedColors = columns.mapNotNull { it.firstOrNull()?.color }.toSet()
        val bossExposed = isBossExposed(boss, columns)
        return slots.map { slot ->
            slot.copy(
                isFiringTarget = !slot.isLocked &&
                    slot.unit != null &&
                    (slot.unit.color in exposedColors || bossExposed)
            )
        }
    }

    fun onTapAmmoLane(laneIndex: Int) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.currentTab != AppTab.PLAY || state.showTutorial) return
        val lane = state.ammoLanes.getOrNull(laneIndex) ?: return
        val unit = lane.firstOrNull() ?: return

        val openSlotIndex = state.dockSlots.indexOfFirst { !it.isLocked && it.unit == null }
        if (openSlotIndex == -1) {
            emitHaptic(HapticSignal.ERROR)
            showBanner(
                if (!state.isExtraSlotUnlocked) {
                    "Dock full! Unlock +1 SLOT (AD)"
                } else {
                    "Dock full! Waiting for a match"
                }
            )
            return
        }

        jamTimerJob?.cancel()
        soundEngine.playCannonLock()
        emitHaptic(HapticSignal.LIGHT)

        val updatedLanes = state.ammoLanes.toMutableList()
        updatedLanes[laneIndex] = lane.drop(1)

        val updatedSlots = state.dockSlots.toMutableList()
        updatedSlots[openSlotIndex] = updatedSlots[openSlotIndex].copy(unit = unit, heatLevel = 0f)
        val lockedSlots = refreshTargetLocks(updatedSlots, state.conveyorColumns, state.bossMegaCrate)

        _uiState.update {
            it.copy(
                ammoLanes = updatedLanes,
                dockSlots = lockedSlots,
                comboCount = if (hasAnyMatch(lockedSlots, it.conveyorColumns, it.bossMegaCrate)) it.comboCount else 0
            )
        }
    }

    private fun startAutoFireLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            while (true) {
                val interval = computeFireIntervalMs(_uiState.value.progress.ammoRackLevel)
                delay(interval)
                tickAutoFire()
            }
        }
    }

    private fun computeFireIntervalMs(ammoRackLevel: Int): Long {
        val reduction = (ammoRackLevel - 1) * 11L
        return (195L - reduction).coerceAtLeast(100L)
    }

    private fun tickAutoFire() {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.currentTab != AppTab.PLAY || state.showTutorial) return

        val cooledSlots = state.dockSlots.map { slot ->
            if (slot.heatLevel > 0f) slot.copy(heatLevel = (slot.heatLevel - 0.16f).coerceAtLeast(0f)) else slot
        }

        val candidates = cooledSlots
            .filter { !it.isLocked && it.unit != null }
            .sortedBy { it.unit!!.remainingAmmo }

        var firedSlotIndex = -1
        var targetColIndex = -1
        var hittingBoss = false

        // 1. Prefer matching front-row crate (including Armored & TNT)
        for (slot in candidates) {
            val unit = slot.unit ?: continue
            val colIdx = state.conveyorColumns.indexOfFirst { col ->
                col.firstOrNull()?.color == unit.color
            }
            if (colIdx != -1) {
                firedSlotIndex = slot.index
                targetColIndex = colIdx
                hittingBoss = false
                break
            }
        }

        // 2. If no color crate matches and the Boss Mega-Crate is exposed, unleash ANY cannon at the Boss!
        val currentBoss = state.bossMegaCrate
        if (firedSlotIndex == -1 && currentBoss != null && currentBoss.isAlive && isBossExposed(currentBoss, state.conveyorColumns)) {
            val firstCannon = candidates.firstOrNull()
            if (firstCannon != null) {
                firedSlotIndex = firstCannon.index
                targetColIndex = (currentBoss.startCol..currentBoss.endColInclusive)
                    .firstOrNull { state.conveyorColumns.getOrNull(it).isNullOrEmpty() }
                    ?: currentBoss.startCol
                hittingBoss = true
            }
        }

        if (firedSlotIndex == -1 || targetColIndex == -1) {
            if (cooledSlots != state.dockSlots) {
                _uiState.update { it.copy(dockSlots = cooledSlots) }
            }
            checkJamCondition(state.copy(dockSlots = cooledSlots))
            return
        }

        jamTimerJob?.cancel()
        val nowMs = SystemClock.uptimeMillis()

        val slot = cooledSlots[firedSlotIndex]
        val unit = slot.unit ?: return
        val newAmmo = unit.remainingAmmo - 1
        val newCombo = state.comboCount + 1
        val unitPoppedOff = newAmmo <= 0

        val updatedColumns = state.conveyorColumns.map { it.toMutableList() }.toMutableList()
        var updatedBoss = currentBoss
        var updatedLanes = state.ammoLanes
        val updatedSlots = cooledSlots.toMutableList()

        val recoilTick = nextEffectId++
        if (unitPoppedOff) {
            updatedSlots[firedSlotIndex] = slot.copy(unit = null, recoilTick = recoilTick, heatLevel = 0f)
            soundEngine.playFirePew(newCombo)
            viewModelScope.launch {
                delay(75L)
                soundEngine.playUnitPop()
            }
        } else {
            updatedSlots[firedSlotIndex] = slot.copy(
                unit = unit.copy(remainingAmmo = newAmmo),
                recoilTick = recoilTick,
                heatLevel = (slot.heatLevel + 0.45f).coerceAtMost(1f)
            )
            soundEngine.playFirePew(newCombo)
        }

        val newExplosions = mutableListOf<ExplosionEffect>()
        val newFloatingTexts = mutableListOf<FloatingTextEffect>()
        val flashCols = mutableSetOf<Int>()
        var bossHitFlashNow = false
        var shakeDp = 2.7f
        var hapticSignal = HapticSignal.LIGHT

        if (hittingBoss && updatedBoss != null) {
            // Damage the exposed Boss Mega-Crate!
            val newBossHp = (updatedBoss.hp - 1).coerceAtLeast(0)
            val bossDefeated = newBossHp == 0
            updatedBoss = updatedBoss.copy(
                hp = newBossHp,
                isHitFlashing = true,
                isExposed = newBossHp > 0 && isBossExposed(updatedBoss, updatedColumns),
                recoilTick = nextEffectId++
            )
            bossHitFlashNow = true

            if (bossDefeated) {
                soundEngine.playTntBoom()
                hapticSignal = HapticSignal.EXPLOSION
                shakeDp = 9.5f
                for (c in updatedBoss.startCol..updatedBoss.endColInclusive) {
                    flashCols.add(c)
                    newExplosions.add(
                        ExplosionEffect(
                            id = nextEffectId++,
                            columnIndex = c,
                            totalColumns = state.columnCount,
                            color = CrateColor.HAZARD,
                            createdAtMs = nowMs,
                            durationMs = 950L,
                            particles = generateGoldCoinShower(count = 20) + generateDebrisParticles(CrateColor.HAZARD, count = 14),
                            isMegaBlast = true,
                            isBossRow = true
                        )
                    )
                }
                newFloatingTexts.add(
                    FloatingTextEffect(
                        id = nextEffectId++,
                        text = "BOSS DEFEATED!",
                        columnIndex = updatedBoss.startCol + updatedBoss.spanCols / 2,
                        totalColumns = state.columnCount,
                        color = Color(0xFFFFD15C),
                        createdAtMs = nowMs,
                        durationMs = 1150L,
                        isBig = true
                    )
                )
            } else {
                viewModelScope.launch {
                    delay(75L)
                    soundEngine.playArmorClang()
                }
                shakeDp = 4.2f
                hapticSignal = HapticSignal.LIGHT
                newExplosions.add(
                    ExplosionEffect(
                        id = nextEffectId++,
                        columnIndex = targetColIndex,
                        totalColumns = state.columnCount,
                        color = unit.color,
                        createdAtMs = nowMs,
                        durationMs = 420L,
                        particles = generateMetalSparks(count = 16),
                        isBossRow = true
                    )
                )
                if (newBossHp % 5 == 0 || newCombo % 4 == 0) {
                    newFloatingTexts.add(
                        FloatingTextEffect(
                            id = nextEffectId++,
                            text = "-1 BOSS",
                            columnIndex = targetColIndex,
                            totalColumns = state.columnCount,
                            color = Color(0xFFFFB703),
                            createdAtMs = nowMs
                        )
                    )
                }
            }
        } else {
            val targetCol = updatedColumns[targetColIndex]
            if (targetCol.isEmpty()) return
            val targetCrate = targetCol[0]

            when {
                // Case A: Armored crate survives with remaining HP
                targetCrate.type == CrateType.ARMORED && targetCrate.hp > 1 -> {
                    val cracked = targetCrate.copy(hp = targetCrate.hp - 1)
                    targetCol[0] = cracked
                    flashCols.add(targetColIndex)
                    viewModelScope.launch {
                        delay(75L)
                        soundEngine.playArmorClang()
                    }
                    newExplosions.add(
                        ExplosionEffect(
                            id = nextEffectId++,
                            columnIndex = targetColIndex,
                            totalColumns = state.columnCount,
                            color = targetCrate.color,
                            createdAtMs = nowMs,
                            durationMs = 430L,
                            particles = generateMetalSparks(count = 18)
                        )
                    )
                    newFloatingTexts.add(
                        FloatingTextEffect(
                            id = nextEffectId++,
                            text = if (cracked.hp == 1) "CRACKED!" else "CLANG!",
                            columnIndex = targetColIndex,
                            totalColumns = state.columnCount,
                            color = Color(0xFFFFE082),
                            createdAtMs = nowMs
                        )
                    )
                    shakeDp = 3.8f
                    hapticSignal = HapticSignal.LIGHT
                }

                // Case B: TNT explosive barrel triggers 3x3 area chain explosion!
                targetCrate.type == CrateType.TNT -> {
                    val destroyedHpByColor = mutableMapOf<CrateColor, Int>()
                    val blastCols = mutableSetOf<Int>()
                    val queue = ArrayDeque<Pair<Int, Int>>()
                    val visited = mutableSetOf<Pair<Int, Int>>()
                    queue.add(targetColIndex to 0)
                    visited.add(targetColIndex to 0)

                    val toRemoveByCol = mutableMapOf<Int, MutableSet<Int>>()

                    while (queue.isNotEmpty()) {
                        val (bc, br) = queue.removeFirst()
                        for (dc in -1..1) {
                            val nc = bc + dc
                            if (nc !in 0 until state.columnCount) continue
                            val colList = updatedColumns[nc]
                            for (dr in -1..2) {
                                val nr = br + dr
                                if (nr !in 0 until colList.size) continue
                                if (nr > 2 && br == 0) continue
                                val removeSet = toRemoveByCol.getOrPut(nc) { mutableSetOf() }
                                if (removeSet.add(nr)) {
                                    blastCols.add(nc)
                                    val victim = colList[nr]
                                    destroyedHpByColor[victim.color] =
                                        (destroyedHpByColor[victim.color] ?: 0) + victim.hp
                                    if (victim.type == CrateType.TNT && visited.add(nc to nr)) {
                                        queue.add(nc to nr)
                                    }
                                }
                            }
                        }
                    }

                    // Remove marked crates from each column (highest index first)
                    toRemoveByCol.forEach { (colIdx, rowSet) ->
                        val colList = updatedColumns[colIdx]
                        rowSet.sortedDescending().forEach { rIdx ->
                            if (rIdx in colList.indices) colList.removeAt(rIdx)
                        }
                    }

                    // Also deduct bonus TNT shockwave damage from Boss if alive and blast reached its columns
                    if (updatedBoss != null && updatedBoss.isAlive) {
                        val touchesBoss = blastCols.any { it in updatedBoss!!.startCol..updatedBoss!!.endColInclusive }
                        if (touchesBoss) {
                            val nextHp = (updatedBoss.hp - 3).coerceAtLeast(0)
                            updatedBoss = updatedBoss.copy(
                                hp = nextHp,
                                isHitFlashing = true,
                                recoilTick = nextEffectId++
                            )
                            bossHitFlashNow = true
                        }
                    }

                    // Keep ammo supply balanced so blasted crates never strand unspendable cannons
                    val trimmed = trimExcessAmmo(
                        columns = updatedColumns,
                        boss = updatedBoss,
                        lanes = updatedLanes,
                        slots = updatedSlots
                    )
                    updatedLanes = trimmed.first
                    trimmed.second.forEachIndexed { i, s -> updatedSlots[i] = s }

                    soundEngine.playTntBoom()
                    hapticSignal = HapticSignal.EXPLOSION
                    shakeDp = 9.2f

                    blastCols.forEach { c ->
                        flashCols.add(c)
                        newExplosions.add(
                            ExplosionEffect(
                                id = nextEffectId++,
                                columnIndex = c,
                                totalColumns = state.columnCount,
                                color = CrateColor.CRIMSON,
                                createdAtMs = nowMs,
                                durationMs = 820L,
                                particles = generateDebrisParticles(CrateColor.CRIMSON, count = 20) +
                                    generateMetalSparks(count = 10),
                                isMegaBlast = (c == targetColIndex)
                            )
                        )
                    }
                    newFloatingTexts.add(
                        FloatingTextEffect(
                            id = nextEffectId++,
                            text = "MEGA BOOM!",
                            columnIndex = targetColIndex,
                            totalColumns = state.columnCount,
                            color = Color(0xFFFFB703),
                            createdAtMs = nowMs,
                            durationMs = 1050L,
                            isBig = true
                        )
                    )
                }

                // Case C: Normal crate or final hit on Armored crate
                else -> {
                    targetCol.removeAt(0)
                    flashCols.add(targetColIndex)
                    viewModelScope.launch {
                        delay(85L)
                        soundEngine.playCrateCrunchBoom(newCombo)
                    }
                    newExplosions.add(
                        ExplosionEffect(
                            id = nextEffectId++,
                            columnIndex = targetColIndex,
                            totalColumns = state.columnCount,
                            color = unit.color,
                            createdAtMs = nowMs,
                            particles = generateDebrisParticles(unit.color, count = 22)
                        )
                    )
                    val label = when {
                        targetCrate.type == CrateType.ARMORED -> "SHATTER!"
                        newCombo >= 6 -> "COMBO x$newCombo!"
                        newCombo >= 4 -> "CRITICAL!"
                        newCombo == 3 -> "BOOM!"
                        unitPoppedOff -> "CLEAR!"
                        newCombo == 2 -> "SMASH!"
                        else -> "+10"
                    }
                    val fColor = when {
                        newCombo >= 6 -> Color(0xFFFFC836)
                        newCombo >= 4 -> Color(0xFFFF7A2E)
                        unitPoppedOff -> Color(0xFF22E082)
                        else -> Color.White
                    }
                    newFloatingTexts.add(
                        FloatingTextEffect(
                            id = nextEffectId++,
                            text = label,
                            columnIndex = targetColIndex,
                            totalColumns = state.columnCount,
                            color = fColor,
                            createdAtMs = nowMs
                        )
                    )
                    shakeDp = when {
                        unitPoppedOff -> 5.2f
                        newCombo >= 5 -> 4.6f
                        newCombo >= 3 -> 3.6f
                        else -> 2.7f
                    }
                    hapticSignal = if (unitPoppedOff || newCombo >= 4) HapticSignal.EXPLOSION else HapticSignal.LIGHT
                }
            }
        }

        // Refresh boss exposure after any board change
        val finalizedColumns = updatedColumns.map { it.toList() }
        if (updatedBoss != null) {
            updatedBoss = updatedBoss.copy(
                isExposed = updatedBoss.isAlive && isBossExposed(updatedBoss, finalizedColumns)
            )
        }

        val lockedSlots = refreshTargetLocks(updatedSlots, finalizedColumns, updatedBoss)

        val flashId = nextEffectId++
        val projId = nextEffectId++
        val steamId = if (unitPoppedOff) nextEffectId++ else null

        val muzzleFlash = MuzzleFlashEffect(
            id = flashId,
            slotIndex = firedSlotIndex,
            color = unit.color,
            createdAtMs = nowMs
        )
        val projectile = ProjectileEffect(
            id = projId,
            fromSlotIndex = firedSlotIndex,
            toColumnIndex = targetColIndex,
            totalColumns = state.columnCount,
            color = unit.color,
            createdAtMs = nowMs
        )
        val steamPuff = steamId?.let {
            SteamPuffEffect(
                id = it,
                slotIndex = firedSlotIndex,
                color = unit.color,
                createdAtMs = nowMs
            )
        }

        val sx = (firedSlotIndex + 0.5f) / TOTAL_DOCK_SLOTS.toFloat()
        val tx = (targetColIndex + 0.5f) / state.columnCount.coerceAtLeast(1).toFloat()
        val dx = tx - sx
        val dy = -0.85f
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(0.01f)
        emitHaptic(hapticSignal)

        val remainingRegular = finalizedColumns.sumOf { it.size }
        val bossStillAlive = updatedBoss?.isAlive == true
        val remaining = remainingRegular + if (bossStillAlive) 1 else 0
        val isWon = remaining == 0

        val updatedProgress: PlayerProgress
        val winCoins: Int
        var pendingChest: SupplyChestReward? = null

        if (isWon) {
            val newStreak = state.progress.streak + 1
            val newBest = maxOf(state.progress.bestStreak, newStreak)
            winCoins = calculateWinCoins(state.levelNumber, state.isBossLevel, state.progress)
            updatedProgress = state.progress.copy(
                streak = newStreak,
                bestStreak = newBest
            )
            repo.save(updatedProgress)

            // Every 3 wins in a row unlocks an escalating Supply Chest!
            if (newStreak > 0 && newStreak % 3 == 0) {
                val chestTier = updatedProgress.supplyChestTier
                val chestCoins = when {
                    chestTier == 0 -> 150
                    chestTier == 1 -> 300
                    else -> 500
                }
                pendingChest = SupplyChestReward(
                    coins = chestCoins,
                    bombBoosters = 1,
                    tierIndex = chestTier
                )
            }

            // Shower of gold coins on Boss victory!
            if (state.isBossLevel) {
                newExplosions.add(
                    ExplosionEffect(
                        id = nextEffectId++,
                        columnIndex = state.columnCount / 2,
                        totalColumns = state.columnCount,
                        color = CrateColor.HAZARD,
                        createdAtMs = nowMs,
                        durationMs = 1100L,
                        particles = generateGoldCoinShower(count = 32),
                        isBossRow = true
                    )
                )
            }

            viewModelScope.launch {
                delay(220L)
                soundEngine.playWin()
            }
            emitHaptic(HapticSignal.SUCCESS)
        } else {
            updatedProgress = state.progress
            winCoins = 0
        }

        val addedExpIds = newExplosions.map { it.id }.toSet()
        val addedTextIds = newFloatingTexts.map { it.id }.toSet()

        _uiState.update {
            it.copy(
                progress = updatedProgress,
                conveyorColumns = finalizedColumns,
                bossMegaCrate = updatedBoss,
                dockSlots = lockedSlots,
                ammoLanes = updatedLanes,
                remainingCrates = remaining,
                comboCount = newCombo,
                muzzleFlashes = (it.muzzleFlashes + muzzleFlash).takeLast(8),
                projectiles = (it.projectiles + projectile).takeLast(12),
                explosions = (it.explosions + newExplosions).takeLast(16),
                steamPuffs = if (steamPuff != null) (it.steamPuffs + steamPuff).takeLast(6) else it.steamPuffs,
                floatingTexts = (it.floatingTexts + newFloatingTexts).takeLast(8),
                hitFlashColumnIndices = it.hitFlashColumnIndices + flashCols,
                screenShakeTrigger = nextEffectId++,
                screenShakeIntensityDp = shakeDp,
                screenShakeDirX = dx / len,
                screenShakeDirY = dy / len,
                phase = if (isWon) GamePhase.WON else GamePhase.PLAYING,
                pendingWinCoins = winCoins,
                pendingSupplyChest = pendingChest ?: it.pendingSupplyChest
            )
        }

        if (flashCols.isNotEmpty() || bossHitFlashNow) {
            viewModelScope.launch {
                delay(55L)
                _uiState.update { s ->
                    s.copy(
                        hitFlashColumnIndices = s.hitFlashColumnIndices - flashCols,
                        bossMegaCrate = s.bossMegaCrate?.copy(isHitFlashing = false)
                    )
                }
            }
        }
        viewModelScope.launch {
            delay(190L)
            _uiState.update { s ->
                s.copy(muzzleFlashes = s.muzzleFlashes.filterNot { m -> m.id == flashId })
            }
        }
        viewModelScope.launch {
            delay(180L)
            _uiState.update { s ->
                s.copy(projectiles = s.projectiles.filterNot { p -> p.id == projId })
            }
        }
        if (addedExpIds.isNotEmpty()) {
            viewModelScope.launch {
                delay(1150L)
                _uiState.update { s ->
                    s.copy(explosions = s.explosions.filterNot { e -> e.id in addedExpIds })
                }
            }
        }
        if (steamId != null) {
            viewModelScope.launch {
                delay(480L)
                _uiState.update { s ->
                    s.copy(steamPuffs = s.steamPuffs.filterNot { sp -> sp.id == steamId })
                }
            }
        }
        if (addedTextIds.isNotEmpty()) {
            viewModelScope.launch {
                delay(1180L)
                _uiState.update { s ->
                    s.copy(floatingTexts = s.floatingTexts.filterNot { f -> f.id in addedTextIds })
                }
            }
        }
    }

    /**
     * Trims excess ammo when TNT/Magnet blasts away crates of various colors so the dock
     * never gets permanently deadlocked by leftover orphaned cannons.
     * Leaves plenty of firepower intact while the Boss Mega-Crate is still alive!
     */
    private fun trimExcessAmmo(
        columns: List<List<CrateItem>>,
        boss: BossMegaCrate?,
        lanes: List<List<AmmoUnit>>,
        slots: List<DockSlotState>
    ): Pair<List<List<AmmoUnit>>, List<DockSlotState>> {
        if (boss != null && boss.isAlive) {
            return lanes to slots
        }
        val neededByColor = mutableMapOf<CrateColor, Int>()
        columns.forEach { col ->
            col.forEach { crate ->
                neededByColor[crate.color] = (neededByColor[crate.color] ?: 0) + crate.hp
            }
        }

        val currentByColor = mutableMapOf<CrateColor, Int>()
        slots.forEach { s ->
            s.unit?.let { u -> currentByColor[u.color] = (currentByColor[u.color] ?: 0) + u.remainingAmmo }
        }
        lanes.forEach { lane ->
            lane.forEach { u -> currentByColor[u.color] = (currentByColor[u.color] ?: 0) + u.remainingAmmo }
        }

        val excessByColor = mutableMapOf<CrateColor, Int>()
        CrateColor.entries.forEach { c ->
            val excess = (currentByColor[c] ?: 0) - (neededByColor[c] ?: 0)
            if (excess > 0) excessByColor[c] = excess
        }
        if (excessByColor.isEmpty()) return lanes to slots

        // Trim from the back of ammo lanes first
        val newLanes = lanes.map { it.toMutableList() }
        for (lane in newLanes) {
            for (i in lane.indices.reversed()) {
                val u = lane[i]
                val ex = excessByColor[u.color] ?: 0
                if (ex <= 0) continue
                if (u.remainingAmmo <= ex) {
                    excessByColor[u.color] = ex - u.remainingAmmo
                    lane.removeAt(i)
                } else {
                    lane[i] = u.copy(remainingAmmo = u.remainingAmmo - ex)
                    excessByColor[u.color] = 0
                }
            }
        }

        // Trim any remaining excess from docked cannons whose crates were completely wiped
        val newSlots = slots.map { slot ->
            val u = slot.unit ?: return@map slot
            val ex = excessByColor[u.color] ?: 0
            if (ex <= 0) return@map slot
            if (u.remainingAmmo <= ex) {
                excessByColor[u.color] = ex - u.remainingAmmo
                slot.copy(unit = null, heatLevel = 0f, isFiringTarget = false)
            } else {
                excessByColor[u.color] = 0
                slot.copy(unit = u.copy(remainingAmmo = u.remainingAmmo - ex))
            }
        }

        return newLanes.map { it.toList() } to newSlots
    }

    private fun generateDebrisParticles(color: CrateColor, count: Int): List<DebrisParticle> {
        return List(count) { i ->
            val baseAngle = (i.toFloat() / count) * (2f * PI.toFloat())
            val angle = baseAngle + (vfxRandom.nextFloat() - 0.5f) * 0.55f
            val kind = when {
                i % 5 == 0 -> ParticleKind.SMOKE
                i % 3 == 0 -> ParticleKind.SPARK
                else -> ParticleKind.SPLINTER
            }
            val pColor = when (kind) {
                ParticleKind.SMOKE -> if (vfxRandom.nextBoolean()) Color(0xFFBAC4D4) else Color(0xFF8C96A6)
                ParticleKind.SPARK -> if (vfxRandom.nextBoolean()) Color(0xFFFFF8DC) else Color(0xFFFFB74D)
                ParticleKind.SPLINTER -> if (i % 2 == 0) color.primary else color.darkShade
                ParticleKind.COIN -> Color(0xFFFFD15C)
            }
            DebrisParticle(
                angleRad = angle,
                speedPx = when (kind) {
                    ParticleKind.SPARK -> 82f + vfxRandom.nextFloat() * 76f
                    ParticleKind.SPLINTER -> 48f + vfxRandom.nextFloat() * 68f
                    ParticleKind.SMOKE -> 22f + vfxRandom.nextFloat() * 30f
                    ParticleKind.COIN -> 75f + vfxRandom.nextFloat() * 85f
                },
                sizeDp = when (kind) {
                    ParticleKind.SPARK -> 2.4f + vfxRandom.nextFloat() * 2.4f
                    ParticleKind.SPLINTER -> 5.5f + vfxRandom.nextFloat() * 4.5f
                    ParticleKind.SMOKE -> 8.5f + vfxRandom.nextFloat() * 5.5f
                    ParticleKind.COIN -> 6.5f + vfxRandom.nextFloat() * 3.0f
                },
                kind = kind,
                color = pColor,
                rotationSpeed = (vfxRandom.nextFloat() - 0.5f) * 640f
            )
        }
    }

    private fun generateMetalSparks(count: Int): List<DebrisParticle> {
        return List(count) { i ->
            val angle = (i.toFloat() / count) * (2f * PI.toFloat()) + (vfxRandom.nextFloat() - 0.5f) * 0.45f
            DebrisParticle(
                angleRad = angle,
                speedPx = 88f + vfxRandom.nextFloat() * 82f,
                sizeDp = 2.6f + vfxRandom.nextFloat() * 2.2f,
                kind = ParticleKind.SPARK,
                color = if (i % 2 == 0) Color(0xFFFFF8DC) else Color(0xFFFFB703),
                rotationSpeed = (vfxRandom.nextFloat() - 0.5f) * 400f
            )
        }
    }

    private fun generateGoldCoinShower(count: Int): List<DebrisParticle> {
        return List(count) { i ->
            val angle = -PI.toFloat() * 0.92f + (i.toFloat() / count) * (PI.toFloat() * 0.84f)
            DebrisParticle(
                angleRad = angle,
                speedPx = 110f + vfxRandom.nextFloat() * 110f,
                sizeDp = 6.5f + vfxRandom.nextFloat() * 3.5f,
                kind = ParticleKind.COIN,
                color = if (i % 2 == 0) Color(0xFFFFD15C) else Color(0xFFFFB703),
                rotationSpeed = (vfxRandom.nextFloat() - 0.5f) * 720f
            )
        }
    }

    private fun checkJamCondition(state: GameUiState) {
        if (state.remainingCrates <= 0) return
        val unlockedSlots = state.dockSlots.filter { !it.isLocked }
        val allFull = unlockedSlots.all { it.unit != null }
        val hasMatch = hasAnyMatch(state.dockSlots, state.conveyorColumns, state.bossMegaCrate)

        if (!allFull || hasMatch) {
            jamTimerJob?.cancel()
            return
        }

        if (jamTimerJob?.isActive == true) return
        jamTimerJob = viewModelScope.launch {
            delay(440L)
            val latest = _uiState.value
            if (latest.phase != GamePhase.PLAYING || latest.currentTab != AppTab.PLAY || latest.showTutorial) {
                return@launch
            }
            val stillFull = latest.dockSlots.filter { !it.isLocked }.all { it.unit != null }
            val stillNoMatch = !hasAnyMatch(latest.dockSlots, latest.conveyorColumns, latest.bossMegaCrate)
            if (stillFull && stillNoMatch && latest.remainingCrates > 0) {
                soundEngine.playJam()
                emitHaptic(HapticSignal.ERROR)
                _uiState.update {
                    it.copy(phase = GamePhase.JAMMED, comboCount = 0)
                }
            }
        }
    }

    private fun hasAnyMatch(
        dockSlots: List<DockSlotState>,
        columns: List<List<CrateItem>>,
        boss: BossMegaCrate?
    ): Boolean {
        if (isBossExposed(boss, columns)) {
            return dockSlots.any { !it.isLocked && it.unit != null }
        }
        val exposedColors = columns.mapNotNull { it.firstOrNull()?.color }.toSet()
        return dockSlots.any { !it.isLocked && it.unit != null && it.unit.color in exposedColors }
    }

    private fun calculateWinCoins(
        level: Int,
        isBossLevel: Boolean,
        progress: PlayerProgress
    ): Int {
        // Standard payout scales cleanly as (40 + level * 12); Boss levels pay 3X!
        val base = 40 + level * 12
        val vaultFlat = (progress.reinforcedVaultLevel - 1) * 15
        val multiplier = 1f + (progress.commandDeskLevel - 1) * 0.15f
        val standard = ((base + vaultFlat) * multiplier).roundToInt()
        return if (isBossLevel) standard * 3 else standard
    }

    fun claimWinCoins(doubled: Boolean, onShowInterstitialIfDue: () -> Unit) {
        val state = _uiState.value
        if (state.phase != GamePhase.WON || state.winCoinsClaimed) return

        val earned = if (doubled) state.pendingWinCoins * 2 else state.pendingWinCoins
        val nextLevel = state.levelNumber + 1
        val nextExtraSlotLevels = (state.progress.extraSlotLevelsRemaining - 1).coerceAtLeast(0)
        val nextLevelsSinceAd = state.progress.levelsSinceInterstitial + 1
        val shouldShowInterstitial = nextLevelsSinceAd >= INTERSTITIAL_EVERY_N_LEVELS

        val updatedProgress = state.progress.copy(
            currentLevel = nextLevel,
            coins = state.progress.coins + earned,
            extraSlotLevelsRemaining = nextExtraSlotLevels,
            levelsSinceInterstitial = if (shouldShowInterstitial) 0 else nextLevelsSinceAd
        )
        repo.save(updatedProgress)

        // Every 3 consecutive wins opens the celebratory Supply Chest Dialog!
        val chestReward = state.pendingSupplyChest
        if (chestReward != null) {
            soundEngine.playChestOpen()
            emitHaptic(HapticSignal.SUCCESS)
            _uiState.update {
                it.copy(
                    winCoinsClaimed = true,
                    progress = updatedProgress,
                    showSupplyChestDialog = true,
                    supplyChestClaimed = false,
                    pendingInterstitialAfterChest = shouldShowInterstitial
                )
            }
            return
        }

        _uiState.update { it.copy(winCoinsClaimed = true, progress = updatedProgress) }
        soundEngine.playUpgrade()

        if (shouldShowInterstitial) {
            onShowInterstitialIfDue()
        }
        loadLevel(nextLevel, updatedProgress)
    }

    fun claimSupplyChest(doubled: Boolean, onShowInterstitialIfDue: () -> Unit) {
        val state = _uiState.value
        val reward = state.pendingSupplyChest ?: return
        if (state.supplyChestClaimed) return

        val coinsBonus = if (doubled) reward.coins * 2 else reward.coins
        val bombsBonus = if (doubled) reward.bombBoosters * 2 else reward.bombBoosters
        val updatedProgress = state.progress.copy(
            coins = state.progress.coins + coinsBonus,
            freeBombBoosters = state.progress.freeBombBoosters + bombsBonus,
            supplyChestTier = state.progress.supplyChestTier + 1
        )
        repo.save(updatedProgress)
        soundEngine.playUpgrade()
        emitHaptic(HapticSignal.SUCCESS)

        val shouldShowInterstitial = state.pendingInterstitialAfterChest
        val nextLevel = updatedProgress.currentLevel

        _uiState.update {
            it.copy(
                progress = updatedProgress,
                showSupplyChestDialog = false,
                supplyChestClaimed = true,
                pendingSupplyChest = null,
                pendingInterstitialAfterChest = false
            )
        }
        if (shouldShowInterstitial) {
            onShowInterstitialIfDue()
        }
        loadLevel(nextLevel, updatedProgress)
        showBanner("+$coinsBonus Coins & +$bombsBonus Free Bomb!")
    }

    fun restartLevel() {
        val current = _uiState.value.progress
        val updated = if (_uiState.value.phase == GamePhase.JAMMED) {
            current.copy(streak = 0).also { repo.save(it) }
        } else {
            current
        }
        soundEngine.playCannonLock()
        loadLevel(updated.currentLevel, updated)
    }

    fun grantExtraDockSlotReward() {
        val state = _uiState.value
        val updatedProgress = state.progress.copy(
            extraSlotLevelsRemaining = maxOf(state.progress.extraSlotLevelsRemaining, 1)
        )
        repo.save(updatedProgress)

        val updatedSlots = state.dockSlots.map { slot ->
            if (slot.index == EXTRA_SLOT_INDEX) slot.copy(isLocked = false) else slot
        }

        jamTimerJob?.cancel()
        soundEngine.playUpgrade()
        emitHaptic(HapticSignal.SUCCESS)

        _uiState.update {
            it.copy(
                progress = updatedProgress,
                dockSlots = refreshTargetLocks(updatedSlots, it.conveyorColumns, it.bossMegaCrate),
                phase = if (it.phase == GamePhase.JAMMED) GamePhase.PLAYING else it.phase
            )
        }
        showBanner("+1 Firing Pad unlocked!")
    }

    fun grantReviveClearDockReward() {
        val state = _uiState.value
        val stuckUnits = state.dockSlots.mapNotNull { it.unit }
        val exposedColors = state.conveyorColumns.mapNotNull { it.firstOrNull()?.color }.toSet()

        val allPool = mutableListOf<AmmoUnit>()
        allPool.addAll(stuckUnits)
        state.ammoLanes.forEach { allPool.addAll(it) }

        val matchingFront = allPool.filter { it.color in exposedColors }
        val others = allPool.filterNot { it.color in exposedColors }

        val laneCount = state.ammoLanes.size.coerceAtLeast(1)
        val rebuiltLanes = MutableList(laneCount) { mutableListOf<AmmoUnit>() }

        matchingFront.forEachIndexed { idx, unit ->
            rebuiltLanes[idx % laneCount].add(unit)
        }
        others.forEachIndexed { idx, unit ->
            rebuiltLanes[(matchingFront.size + idx) % laneCount].add(unit)
        }

        val clearedSlots = state.dockSlots.map { it.copy(unit = null, heatLevel = 0f, isFiringTarget = false) }
        val nowMs = SystemClock.uptimeMillis()
        val puffs = state.dockSlots.filter { it.unit != null }.map { slot ->
            SteamPuffEffect(
                id = nextEffectId++,
                slotIndex = slot.index,
                color = slot.unit!!.color,
                createdAtMs = nowMs
            )
        }

        jamTimerJob?.cancel()
        soundEngine.playMagnetBlast()
        emitHaptic(HapticSignal.SUCCESS)

        _uiState.update {
            it.copy(
                dockSlots = clearedSlots,
                ammoLanes = rebuiltLanes.map { lane -> lane.toList() },
                steamPuffs = (it.steamPuffs + puffs).takeLast(8),
                phase = GamePhase.PLAYING,
                reviveUsedThisLevel = true,
                comboCount = 0
            )
        }
        showBanner("Dock cleared! Streak protected!")
        val puffIds = puffs.map { it.id }.toSet()
        viewModelScope.launch {
            delay(480L)
            _uiState.update { s -> s.copy(steamPuffs = s.steamPuffs.filterNot { it.id in puffIds }) }
        }
    }

    fun useFreeMagnetBomb() {
        val state = _uiState.value
        if (state.progress.freeBombBoosters <= 0 || state.remainingCrates <= 0) return
        val updatedProgress = state.progress.copy(freeBombBoosters = state.progress.freeBombBoosters - 1)
        repo.save(updatedProgress)
        _uiState.update { it.copy(progress = updatedProgress) }
        grantMagnetBombReward()
    }

    fun grantMagnetBombReward() {
        val state = _uiState.value
        if (state.remainingCrates <= 0) return

        val counts = mutableMapOf<CrateColor, Int>()
        state.conveyorColumns.forEach { col ->
            col.forEach { crate ->
                counts[crate.color] = (counts[crate.color] ?: 0) + 1
            }
        }
        val targetColor = counts.maxByOrNull { it.value }?.key
        val nowMs = SystemClock.uptimeMillis()

        val updatedColumns = if (targetColor != null) {
            state.conveyorColumns.map { col -> col.filterNot { it.color == targetColor } }
        } else {
            state.conveyorColumns
        }

        // Deal 5 shockwave damage to an alive Boss Mega-Crate too!
        var updatedBoss = state.bossMegaCrate
        if (updatedBoss != null && updatedBoss.isAlive) {
            val nextHp = (updatedBoss.hp - if (targetColor == null) 8 else 5).coerceAtLeast(0)
            updatedBoss = updatedBoss.copy(
                hp = nextHp,
                isHitFlashing = true,
                isExposed = nextHp > 0 && isBossExposed(updatedBoss, updatedColumns),
                recoilTick = nextEffectId++
            )
        }

        val trimmedPair = trimExcessAmmo(updatedColumns, updatedBoss, state.ammoLanes, state.dockSlots)
        val updatedLanes = trimmedPair.first
        val updatedSlots = trimmedPair.second

        val remainingRegular = updatedColumns.sumOf { it.size }
        val bossAlive = updatedBoss?.isAlive == true
        val remaining = remainingRegular + if (bossAlive) 1 else 0
        val expColor = targetColor ?: CrateColor.HAZARD

        val explosions = (0 until state.columnCount).map { colIdx ->
            ExplosionEffect(
                id = nextEffectId++,
                columnIndex = colIdx,
                totalColumns = state.columnCount,
                color = expColor,
                createdAtMs = nowMs,
                durationMs = 760L,
                particles = generateDebrisParticles(expColor, count = 22),
                isMegaBlast = colIdx == state.columnCount / 2
            )
        }
        val floatId = nextEffectId++
        val floatText = FloatingTextEffect(
            id = floatId,
            text = if (targetColor != null) "OBLITERATED!" else "BOSS BLAST!",
            columnIndex = state.columnCount / 2,
            totalColumns = state.columnCount,
            color = Color(0xFFFFC836),
            createdAtMs = nowMs,
            durationMs = 1050L,
            isBig = true
        )

        val isWon = remaining == 0
        val winCoins: Int
        val updatedProgress: PlayerProgress
        var pendingChest: SupplyChestReward? = null
        if (isWon) {
            val newStreak = state.progress.streak + 1
            winCoins = calculateWinCoins(state.levelNumber, state.isBossLevel, state.progress)
            updatedProgress = state.progress.copy(
                streak = newStreak,
                bestStreak = maxOf(state.progress.bestStreak, newStreak)
            )
            repo.save(updatedProgress)
            if (newStreak > 0 && newStreak % 3 == 0) {
                val chestTier = updatedProgress.supplyChestTier
                val chestCoins = when {
                    chestTier == 0 -> 150
                    chestTier == 1 -> 300
                    else -> 500
                }
                pendingChest = SupplyChestReward(coins = chestCoins, bombBoosters = 1, tierIndex = chestTier)
            }
            viewModelScope.launch {
                delay(240L)
                soundEngine.playWin()
            }
        } else {
            winCoins = 0
            updatedProgress = state.progress
        }
        soundEngine.playMagnetBlast()

        jamTimerJob?.cancel()
        emitHaptic(HapticSignal.EXPLOSION)

        _uiState.update {
            it.copy(
                progress = updatedProgress,
                conveyorColumns = updatedColumns,
                bossMegaCrate = updatedBoss,
                dockSlots = refreshTargetLocks(updatedSlots, updatedColumns, updatedBoss),
                ammoLanes = updatedLanes,
                remainingCrates = remaining,
                explosions = (it.explosions + explosions).takeLast(14),
                floatingTexts = (it.floatingTexts + floatText).takeLast(6),
                screenShakeTrigger = nextEffectId++,
                screenShakeIntensityDp = 8.2f,
                screenShakeDirX = 0.25f,
                screenShakeDirY = -0.96f,
                phase = if (isWon) GamePhase.WON else GamePhase.PLAYING,
                pendingWinCoins = winCoins,
                pendingSupplyChest = pendingChest ?: it.pendingSupplyChest,
                magnetTriggerCount = it.magnetTriggerCount + 1
            )
        }

        showBanner(
            if (targetColor != null) "Magnet obliterated all ${targetColor.displayName} crates!"
            else "Shockwave hammered the Boss Mega-Crate!"
        )
        val expIds = explosions.map { it.id }.toSet()
        viewModelScope.launch {
            delay(800L)
            _uiState.update { s ->
                s.copy(
                    explosions = s.explosions.filterNot { e -> e.id in expIds },
                    bossMegaCrate = s.bossMegaCrate?.copy(isHitFlashing = false)
                )
            }
        }
        viewModelScope.launch {
            delay(1080L)
            _uiState.update { s ->
                s.copy(floatingTexts = s.floatingTexts.filterNot { f -> f.id == floatId })
            }
        }
    }

    fun upgradeVaultItem(type: VaultItemType) {
        val progress = _uiState.value.progress
        val currentLevel = progress.levelOf(type)
        if (currentLevel >= type.maxLevel) return
        val cost = type.upgradeCost(currentLevel)
        if (progress.coins < cost) {
            emitHaptic(HapticSignal.ERROR)
            showBanner("Need ${cost - progress.coins} more coins")
            return
        }

        val updated = when (type) {
            VaultItemType.AMMO_RACK -> progress.copy(
                coins = progress.coins - cost,
                ammoRackLevel = currentLevel + 1
            )
            VaultItemType.COMMAND_DESK -> progress.copy(
                coins = progress.coins - cost,
                commandDeskLevel = currentLevel + 1
            )
            VaultItemType.REINFORCED_VAULT -> progress.copy(
                coins = progress.coins - cost,
                reinforcedVaultLevel = currentLevel + 1
            )
        }
        repo.save(updated)
        soundEngine.playUpgrade()
        emitHaptic(HapticSignal.SUCCESS)
        _uiState.update { it.copy(progress = updated) }
        showBanner("${type.title} upgraded to Lv ${currentLevel + 1}!")
    }

    fun toggleSound(enabled: Boolean) {
        val updated = _uiState.value.progress.copy(soundEnabled = enabled)
        soundEngine.soundEnabled = enabled
        repo.save(updated)
        _uiState.update { it.copy(progress = updated) }
    }

    fun toggleMusic(enabled: Boolean) {
        val updated = _uiState.value.progress.copy(musicEnabled = enabled)
        soundEngine.musicEnabled = enabled
        repo.save(updated)
        _uiState.update { it.copy(progress = updated) }
    }

    fun toggleHaptics(enabled: Boolean) {
        val updated = _uiState.value.progress.copy(hapticsEnabled = enabled)
        repo.save(updated)
        _uiState.update { it.copy(progress = updated) }
    }

    fun resetAllProgress() {
        val fresh = repo.reset()
        soundEngine.soundEnabled = fresh.soundEnabled
        soundEngine.musicEnabled = fresh.musicEnabled
        loadLevel(1, fresh)
        showBanner("Progress reset to Level 1")
    }

    private fun showBanner(message: String) {
        statusClearJob?.cancel()
        _uiState.update { it.copy(statusBanner = message) }
        statusClearJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update { it.copy(statusBanner = null) }
        }
    }

    private fun emitHaptic(signal: HapticSignal) {
        if (_uiState.value.progress.hapticsEnabled) {
            _haptics.tryEmit(signal)
        }
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
        jamTimerJob?.cancel()
        soundEngine.release()
    }

    companion object {
        const val TOTAL_DOCK_SLOTS = 5
        const val EXTRA_SLOT_INDEX = 4
        const val INTERSTITIAL_EVERY_N_LEVELS = 4
    }
}

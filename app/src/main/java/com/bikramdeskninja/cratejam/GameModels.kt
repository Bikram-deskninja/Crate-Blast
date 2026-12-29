package com.bikramdeskninja.cratejam

import androidx.compose.ui.graphics.Color

enum class CrateColor(
    val displayName: String,
    val primary: Color,
    val darkShade: Color,
    val glow: Color,
    val label: String
) {
    CRIMSON(
        displayName = "Crimson",
        primary = Color(0xFFF03A47),
        darkShade = Color(0xFF9E1C28),
        glow = Color(0xFFFF8E96),
        label = "R"
    ),
    ELECTRIC(
        displayName = "Cobalt",
        primary = Color(0xFF2196F3),
        darkShade = Color(0xFF0D5AA6),
        glow = Color(0xFF8ACAFF),
        label = "B"
    ),
    TACTICAL(
        displayName = "Emerald",
        primary = Color(0xFF22C55E),
        darkShade = Color(0xFF137A3A),
        glow = Color(0xFF86F0AB),
        label = "G"
    ),
    HAZARD(
        displayName = "Amber",
        primary = Color(0xFFFFB703),
        darkShade = Color(0xFFAD7400),
        glow = Color(0xFFFFE182),
        label = "Y"
    ),
    PLASMA(
        displayName = "Orchid",
        primary = Color(0xFFB05CE6),
        darkShade = Color(0xFF672496),
        glow = Color(0xFFDEB0FF),
        label = "P"
    )
}

enum class CrateType {
    NORMAL,
    ARMORED,
    TNT
}

data class CrateItem(
    val id: Long,
    val color: CrateColor,
    val type: CrateType = CrateType.NORMAL,
    val hp: Int = 1,
    val maxHp: Int = 1
)

data class BossMegaCrate(
    val hp: Int,
    val maxHp: Int,
    val startCol: Int,
    val spanCols: Int,
    val isHitFlashing: Boolean = false,
    val isExposed: Boolean = false,
    val recoilTick: Long = 0L
) {
    val isAlive: Boolean get() = hp > 0
    val endColInclusive: Int get() = startCol + spanCols - 1
    val hpFraction: Float get() = if (maxHp > 0) (hp.toFloat() / maxHp.toFloat()).coerceIn(0f, 1f) else 0f
}

data class AmmoUnit(
    val id: Long,
    val color: CrateColor,
    val initialAmmo: Int,
    val remainingAmmo: Int
)

data class DockSlotState(
    val index: Int,
    val isLocked: Boolean,
    val unit: AmmoUnit? = null,
    val recoilTick: Long = 0L,
    val heatLevel: Float = 0f,
    val isFiringTarget: Boolean = false
)

data class MuzzleFlashEffect(
    val id: Long,
    val slotIndex: Int,
    val color: CrateColor,
    val createdAtMs: Long,
    val durationMs: Long = 180L
)

data class ProjectileEffect(
    val id: Long,
    val fromSlotIndex: Int,
    val toColumnIndex: Int,
    val totalColumns: Int,
    val color: CrateColor,
    val createdAtMs: Long,
    val durationMs: Long = 155L
)

enum class ParticleKind {
    SPLINTER,
    SPARK,
    SMOKE,
    COIN
}

data class DebrisParticle(
    val angleRad: Float,
    val speedPx: Float,
    val sizeDp: Float,
    val kind: ParticleKind,
    val color: Color,
    val rotationSpeed: Float
)

data class ExplosionEffect(
    val id: Long,
    val columnIndex: Int,
    val totalColumns: Int,
    val color: CrateColor,
    val createdAtMs: Long,
    val durationMs: Long = 600L,
    val particles: List<DebrisParticle>,
    val isMegaBlast: Boolean = false,
    val isBossRow: Boolean = false
)

data class SteamPuffEffect(
    val id: Long,
    val slotIndex: Int,
    val color: CrateColor,
    val createdAtMs: Long,
    val durationMs: Long = 460L
)

data class FloatingTextEffect(
    val id: Long,
    val text: String,
    val columnIndex: Int,
    val totalColumns: Int,
    val color: Color,
    val createdAtMs: Long,
    val durationMs: Long = 760L,
    val isBig: Boolean = false
)

data class SupplyChestReward(
    val coins: Int,
    val bombBoosters: Int,
    val tierIndex: Int
)

enum class GamePhase {
    PLAYING,
    WON,
    JAMMED
}

enum class AppTab {
    PLAY,
    VAULT,
    SETTINGS
}

enum class VaultItemType(
    val title: String,
    val subtitle: String,
    val baseCost: Int,
    val costStep: Int,
    val maxLevel: Int = 10
) {
    AMMO_RACK(
        title = "Ammo Rack",
        subtitle = "Auto-fire rate +8% per level",
        baseCost = 80,
        costStep = 65
    ),
    COMMAND_DESK(
        title = "Command Desk",
        subtitle = "Sector coin reward +15% per level",
        baseCost = 100,
        costStep = 80
    ),
    REINFORCED_VAULT(
        title = "Reinforced Vault",
        subtitle = "+15 bonus coins on every clear",
        baseCost = 120,
        costStep = 95
    );

    fun upgradeCost(currentLevel: Int): Int = baseCost + (currentLevel - 1) * costStep
}

data class PlayerProgress(
    val currentLevel: Int = 1,
    val coins: Int = 50,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val supplyChestTier: Int = 0,
    val freeBombBoosters: Int = 0,
    val extraSlotLevelsRemaining: Int = 0,
    val levelsSinceInterstitial: Int = 0,
    val ammoRackLevel: Int = 1,
    val commandDeskLevel: Int = 1,
    val reinforcedVaultLevel: Int = 1,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val hasSeenTutorial: Boolean = false
) {
    val winStreak: Int get() = streak

    fun levelOf(type: VaultItemType): Int = when (type) {
        VaultItemType.AMMO_RACK -> ammoRackLevel
        VaultItemType.COMMAND_DESK -> commandDeskLevel
        VaultItemType.REINFORCED_VAULT -> reinforcedVaultLevel
    }
}

data class GeneratedLevel(
    val levelNumber: Int,
    val columnCount: Int,
    val conveyorColumns: List<List<CrateItem>>,
    val ammoLanes: List<List<AmmoUnit>>,
    val totalCrates: Int,
    val colorCount: Int,
    val isBossLevel: Boolean = false,
    val bossMegaCrate: BossMegaCrate? = null
)

data class GameUiState(
    val currentTab: AppTab = AppTab.PLAY,
    val progress: PlayerProgress = PlayerProgress(),
    val showTutorial: Boolean = false,
    val levelNumber: Int = 1,
    val isBossLevel: Boolean = false,
    val bossMegaCrate: BossMegaCrate? = null,
    val columnCount: Int = 4,
    val conveyorColumns: List<List<CrateItem>> = emptyList(),
    val dockSlots: List<DockSlotState> = emptyList(),
    val ammoLanes: List<List<AmmoUnit>> = emptyList(),
    val muzzleFlashes: List<MuzzleFlashEffect> = emptyList(),
    val projectiles: List<ProjectileEffect> = emptyList(),
    val explosions: List<ExplosionEffect> = emptyList(),
    val steamPuffs: List<SteamPuffEffect> = emptyList(),
    val floatingTexts: List<FloatingTextEffect> = emptyList(),
    val hitFlashColumnIndices: Set<Int> = emptySet(),
    val screenShakeTrigger: Long = 0L,
    val screenShakeIntensityDp: Float = 0f,
    val screenShakeDirX: Float = 1f,
    val screenShakeDirY: Float = 1f,
    val totalCrates: Int = 0,
    val remainingCrates: Int = 0,
    val comboCount: Int = 0,
    val phase: GamePhase = GamePhase.PLAYING,
    val pendingWinCoins: Int = 0,
    val winCoinsClaimed: Boolean = false,
    val pendingSupplyChest: SupplyChestReward? = null,
    val showSupplyChestDialog: Boolean = false,
    val supplyChestClaimed: Boolean = false,
    val pendingInterstitialAfterChest: Boolean = false,
    val statusBanner: String? = null,
    val magnetTriggerCount: Int = 0,
    val reviveUsedThisLevel: Boolean = false
) {
    val clearedCrates: Int get() = (totalCrates - remainingCrates).coerceAtLeast(0)
    val isExtraSlotUnlocked: Boolean get() = progress.extraSlotLevelsRemaining > 0
}

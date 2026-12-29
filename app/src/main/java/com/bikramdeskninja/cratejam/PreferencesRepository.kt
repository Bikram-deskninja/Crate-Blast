package com.bikramdeskninja.cratejam

import android.content.Context
import android.content.SharedPreferences

/**
 * Lightweight SharedPreferences persistence for Crate Jam progress, coins, Vault upgrades, and settings.
 */
class PreferencesRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): PlayerProgress {
        return PlayerProgress(
            currentLevel = prefs.getInt(KEY_LEVEL, 1).coerceAtLeast(1),
            coins = prefs.getInt(KEY_COINS, 50).coerceAtLeast(0),
            streak = prefs.getInt(KEY_STREAK, 0).coerceAtLeast(0),
            bestStreak = prefs.getInt(KEY_BEST_STREAK, 0).coerceAtLeast(0),
            supplyChestTier = prefs.getInt(KEY_SUPPLY_CHEST_TIER, 0).coerceAtLeast(0),
            freeBombBoosters = prefs.getInt(KEY_FREE_BOMBS, 0).coerceAtLeast(0),
            extraSlotLevelsRemaining = prefs.getInt(KEY_EXTRA_SLOT_LEVELS, 0).coerceAtLeast(0),
            levelsSinceInterstitial = prefs.getInt(KEY_LEVELS_SINCE_AD, 0).coerceAtLeast(0),
            ammoRackLevel = prefs.getInt(KEY_AMMO_RACK, 1).coerceIn(1, 10),
            commandDeskLevel = prefs.getInt(KEY_COMMAND_DESK, 1).coerceIn(1, 10),
            reinforcedVaultLevel = prefs.getInt(KEY_REINFORCED_VAULT, 1).coerceIn(1, 10),
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            musicEnabled = prefs.getBoolean(KEY_MUSIC, true),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            hasSeenTutorial = prefs.getBoolean(KEY_SEEN_TUTORIAL, false)
        )
    }

    fun save(progress: PlayerProgress) {
        prefs.edit()
            .putInt(KEY_LEVEL, progress.currentLevel)
            .putInt(KEY_COINS, progress.coins)
            .putInt(KEY_STREAK, progress.streak)
            .putInt(KEY_BEST_STREAK, progress.bestStreak)
            .putInt(KEY_SUPPLY_CHEST_TIER, progress.supplyChestTier)
            .putInt(KEY_FREE_BOMBS, progress.freeBombBoosters)
            .putInt(KEY_EXTRA_SLOT_LEVELS, progress.extraSlotLevelsRemaining)
            .putInt(KEY_LEVELS_SINCE_AD, progress.levelsSinceInterstitial)
            .putInt(KEY_AMMO_RACK, progress.ammoRackLevel)
            .putInt(KEY_COMMAND_DESK, progress.commandDeskLevel)
            .putInt(KEY_REINFORCED_VAULT, progress.reinforcedVaultLevel)
            .putBoolean(KEY_SOUND, progress.soundEnabled)
            .putBoolean(KEY_MUSIC, progress.musicEnabled)
            .putBoolean(KEY_HAPTICS, progress.hapticsEnabled)
            .putBoolean(KEY_SEEN_TUTORIAL, progress.hasSeenTutorial)
            .apply()
    }

    fun reset(): PlayerProgress {
        val current = load()
        val fresh = PlayerProgress(
            soundEnabled = current.soundEnabled,
            musicEnabled = current.musicEnabled,
            hapticsEnabled = current.hapticsEnabled,
            hasSeenTutorial = current.hasSeenTutorial
        )
        save(fresh)
        return fresh
    }

    companion object {
        private const val PREFS_NAME = "crate_jam_progress"
        private const val KEY_LEVEL = "current_level"
        private const val KEY_COINS = "coins"
        private const val KEY_STREAK = "streak"
        private const val KEY_BEST_STREAK = "best_streak"
        private const val KEY_SUPPLY_CHEST_TIER = "supply_chest_tier"
        private const val KEY_FREE_BOMBS = "free_bomb_boosters"
        private const val KEY_EXTRA_SLOT_LEVELS = "extra_slot_levels"
        private const val KEY_LEVELS_SINCE_AD = "levels_since_interstitial"
        private const val KEY_AMMO_RACK = "vault_ammo_rack"
        private const val KEY_COMMAND_DESK = "vault_command_desk"
        private const val KEY_REINFORCED_VAULT = "vault_reinforced"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_MUSIC = "music_enabled"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_SEEN_TUTORIAL = "has_seen_tutorial"
    }
}

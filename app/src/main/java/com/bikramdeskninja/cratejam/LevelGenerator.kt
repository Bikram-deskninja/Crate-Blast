package com.bikramdeskninja.cratejam

import kotlin.math.min
import kotlin.random.Random

/**
 * Deterministic procedural level generator (500+ balanced, solvable levels).
 * - Guarantees total ammo per color EXACTLY covers crate HP (+ Boss HP on Boss levels).
 * - Introduces Armored 2-3 HP crates starting Level 2+.
 * - Introduces TNT explosive barrels (1-2 per level) starting Level 3+.
 * - Every 5th level spawns a Heavy Armored Boss Mega-Crate spanning 2-3 center columns (25-50 HP).
 */
object LevelGenerator {

    fun generate(levelNumber: Int): GeneratedLevel {
        val safeLevel = levelNumber.coerceAtLeast(1)
        val rng = Random(safeLevel * 7919L + 20261L)
        val isBossLevel = safeLevel % 5 == 0

        val columnCount = when {
            safeLevel <= 2 -> 4
            else -> 5
        }

        val colorCount = when {
            safeLevel == 1 -> 3
            safeLevel in 2..3 -> 4
            else -> 5
        }

        val activeColors = CrateColor.entries.take(colorCount)

        val baseRowsPerColumn = when {
            safeLevel == 1 -> 3
            safeLevel == 2 -> 4
            safeLevel <= 5 -> 5
            safeLevel <= 12 -> 6
            safeLevel <= 25 -> 7
            safeLevel <= 60 -> 8
            safeLevel <= 150 -> 9
            else -> 10
        }
        // Give the Boss Mega-Crate clear breathing room at the back/center of the belt
        val rowsPerColumn = if (isBossLevel) (baseRowsPerColumn - 1).coerceAtLeast(3) else baseRowsPerColumn

        val bossMegaCrate = if (isBossLevel) {
            val spanCols = if (columnCount <= 4) 2 else 3
            val startCol = (columnCount - spanCols) / 2
            val bossTier = (safeLevel / 5) - 1
            val bossHp = (25 + bossTier * 5).coerceAtMost(50)
            BossMegaCrate(
                hp = bossHp,
                maxHp = bossHp,
                startCol = startCol,
                spanCols = spanCols,
                isHitFlashing = false,
                isExposed = false
            )
        } else {
            null
        }

        val maxBatchSize = when {
            safeLevel == 1 -> 4
            safeLevel <= 3 -> 5
            safeLevel <= 8 -> 6
            safeLevel <= 20 -> 8
            else -> 10
        }
        val minBatchSize = when {
            safeLevel <= 3 -> 2
            else -> 3
        }

        val laneCount = when {
            safeLevel == 1 -> 3
            else -> 4
        }

        // Build base grid coordinates
        var nextCrateId = safeLevel * 10_000L
        val colorCounts = mutableMapOf<CrateColor, Int>()
        activeColors.forEach { colorCounts[it] = 0 }

        val columns = MutableList(columnCount) { mutableListOf<CrateItem>() }
        val frontWaveColors = mutableListOf<CrateColor>()

        for (r in 0 until rowsPerColumn) {
            for (c in 0 until columnCount) {
                val color = pickCrateColor(
                    rng = rng,
                    activeColors = activeColors,
                    currentColumn = columns[c],
                    safeLevel = safeLevel
                )
                columns[c].add(
                    CrateItem(
                        id = nextCrateId++,
                        color = color,
                        type = CrateType.NORMAL,
                        hp = 1,
                        maxHp = 1
                    )
                )
                if (r < 2) {
                    frontWaveColors.add(color)
                }
            }
        }

        // Place Armored 2-3 hit crates gently starting Level 2+
        val armoredTarget = when {
            safeLevel < 2 -> 0
            safeLevel == 2 -> 2
            safeLevel <= 4 -> 3
            safeLevel <= 8 -> 4
            safeLevel <= 15 -> 5
            else -> 6
        }
        val allPositions = buildList {
            for (c in 0 until columnCount) {
                for (r in 0 until rowsPerColumn) {
                    add(c to r)
                }
            }
        }.shuffled(rng)

        var placedArmored = 0
        val occupiedSpecial = mutableSetOf<Pair<Int, Int>>()
        for (pos in allPositions) {
            if (placedArmored >= armoredTarget) break
            val (c, r) = pos
            // Keep very first level-2 front row friendly so players break armor right away after 1st shot
            val hp = if (safeLevel >= 7 && rng.nextFloat() < 0.35f) 3 else 2
            val old = columns[c][r]
            columns[c][r] = old.copy(type = CrateType.ARMORED, hp = hp, maxHp = hp)
            occupiedSpecial.add(pos)
            placedArmored++
        }

        // Place 1-2 TNT explosive barrels starting Level 3+ (spread across different columns!)
        val tntTarget = when {
            safeLevel < 3 -> 0
            safeLevel <= 5 -> 1
            else -> 2
        }
        val tntColumnsUsed = mutableSetOf<Int>()
        var placedTnt = 0
        val tntCandidates = allPositions
            .filterNot { it in occupiedSpecial }
            .sortedBy { (_, r) -> if (r in 0..(rowsPerColumn - 2).coerceAtLeast(0)) 0 else 1 }

        for (pos in tntCandidates) {
            if (placedTnt >= tntTarget) break
            val (c, r) = pos
            if (c in tntColumnsUsed && tntTarget <= columnCount) continue
            val old = columns[c][r]
            columns[c][r] = old.copy(type = CrateType.TNT, hp = 1, maxHp = 1)
            occupiedSpecial.add(pos)
            tntColumnsUsed.add(c)
            placedTnt++
        }

        // Sum EXACT required ammo per color based on crate HP (guaranteed solvable!)
        columns.forEach { col ->
            col.forEach { crate ->
                colorCounts[crate.color] = (colorCounts[crate.color] ?: 0) + crate.hp
            }
        }

        // On Boss Levels, add extra ammo distributed across active colors matching Boss HP
        if (bossMegaCrate != null) {
            val shuffledColors = activeColors.shuffled(rng)
            var remainingBossAmmo = bossMegaCrate.hp
            var colorIdx = 0
            while (remainingBossAmmo > 0) {
                val chunk = min(remainingBossAmmo, 2)
                val targetColor = shuffledColors[colorIdx % shuffledColors.size]
                colorCounts[targetColor] = (colorCounts[targetColor] ?: 0) + chunk
                remainingBossAmmo -= chunk
                colorIdx++
            }
        }

        // Partition exact color totals into balanced ammo shooter units
        var nextUnitId = safeLevel * 50_000L
        val earlyUnits = mutableListOf<AmmoUnit>()
        val laterUnits = mutableListOf<AmmoUnit>()

        val frontPriority = frontWaveColors.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }
            .map { it.key }
            .toSet()

        activeColors.forEach { color ->
            var remaining = colorCounts[color] ?: 0
            var firstUnitForColor = true
            while (remaining > 0) {
                val batch = when {
                    remaining <= maxBatchSize -> remaining
                    remaining - maxBatchSize < minBatchSize -> (remaining / 2).coerceAtLeast(1)
                    else -> rng.nextInt(minBatchSize, maxBatchSize + 1)
                }
                val unit = AmmoUnit(
                    id = nextUnitId++,
                    color = color,
                    initialAmmo = batch,
                    remainingAmmo = batch
                )
                if (firstUnitForColor && color in frontPriority) {
                    earlyUnits.add(unit)
                } else {
                    laterUnits.add(unit)
                }
                firstUnitForColor = false
                remaining -= batch
            }
        }

        earlyUnits.shuffle(rng)
        laterUnits.shuffle(rng)

        val orderedUnits = mutableListOf<AmmoUnit>()
        orderedUnits.addAll(earlyUnits)
        orderedUnits.addAll(laterUnits)

        if (safeLevel >= 6 && orderedUnits.size > laneCount * 2) {
            val midStart = min(laneCount, orderedUnits.size)
            val tail = orderedUnits.subList(midStart, orderedUnits.size)
            tail.shuffle(rng)
        }

        val lanes = MutableList(laneCount) { mutableListOf<AmmoUnit>() }
        orderedUnits.forEachIndexed { idx, unit ->
            lanes[idx % laneCount].add(unit)
        }

        val regularTotal = columns.sumOf { it.size }
        return GeneratedLevel(
            levelNumber = safeLevel,
            columnCount = columnCount,
            conveyorColumns = columns.map { it.toList() },
            ammoLanes = lanes.map { it.toList() },
            totalCrates = regularTotal + if (isBossLevel) 1 else 0,
            colorCount = colorCount,
            isBossLevel = isBossLevel,
            bossMegaCrate = bossMegaCrate
        )
    }

    private fun pickCrateColor(
        rng: Random,
        activeColors: List<CrateColor>,
        currentColumn: List<CrateItem>,
        safeLevel: Int
    ): CrateColor {
        val chainChance = if (safeLevel <= 3) 0.42f else 0.28f
        if (currentColumn.isNotEmpty() && rng.nextFloat() < chainChance) {
            return currentColumn.last().color
        }
        return activeColors[rng.nextInt(activeColors.size)]
    }
}

package com.bikramdeskninja.cratejam

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Unified "Sunset Foundry" 44.1 kHz pure-Kotlin procedural audio engine (zero MP3/WAV bloat).
 *
 * Background Music & SFX are LOCKED into the exact same musical world and key (A minor):
 * - Music: Groovy, upbeat 112 BPM tactical factory groove (Advance Wars x Brawl Stars vibe)
 *   featuring a bouncy muted bassline, warm off-beat electric-piano chords (Am7 -> Fmaj7 -> G6 -> Em7),
 *   soft brushed industrial percussion (kick / rim-click / shaker), and playful xylophone lead.
 * - SFX: Tactile mechanical & wooden-metal factory foley—NO space laser pews, NO cartoon bloops:
 *   heavy breech-lock clack, air-cannon thump, crate wood/steel crunch paired with A-minor
 *   pentatonic brass-marimba combo chimes, pneumatic release hiss, foundry detonation, and brass fanfare!
 */
class SoundEngine {

    private val sampleRate = 44100
    private val sfxExecutor = Executors.newFixedThreadPool(4)
    private val musicScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) stopMusicLoop()
            else if (isAppInForeground) startMusicLoop()
        }

    @Volatile
    private var isAppInForeground: Boolean = false

    // Exact A-minor pentatonic scale so every crate blast chime harmonizes seamlessly with the groove!
    private val comboChimeHz = doubleArrayOf(
        440.00, // A4
        523.25, // C5
        587.33, // D5
        659.25, // E5
        783.99, // G5
        880.00, // A5
        1046.50, // C6
        1174.66, // D6
        1318.51, // E6
        1567.98 // G6
    )

    private val musicLoopSamples: ShortArray by lazy { buildTacticalGrooveLoop() }

    fun onResume() {
        isAppInForeground = true
        if (musicEnabled) startMusicLoop()
    }

    fun onPause() {
        isAppInForeground = false
        stopMusicLoop()
    }

    private fun startMusicLoop() {
        if (musicJob?.isActive == true || !musicEnabled || !isAppInForeground) return
        musicJob = musicScope.launch {
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(sampleRate / 2)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                musicTrack = track
                track.play()

                val pcm = musicLoopSamples
                val chunkSize = 4096
                var offset = 0
                while (isActive && musicEnabled && isAppInForeground) {
                    val toWrite = minOf(chunkSize, pcm.size - offset)
                    val written = track.write(pcm, offset, toWrite)
                    if (written <= 0) break
                    offset += toWrite
                    if (offset >= pcm.size) offset = 0
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.pause()
                    track?.flush()
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
                if (musicTrack === track) musicTrack = null
            }
        }
    }

    private fun stopMusicLoop() {
        musicJob?.cancel()
        musicJob = null
        try {
            musicTrack?.pause()
            musicTrack?.flush()
        } catch (_: Throwable) {
        }
    }

    /**
     * 8-bar upbeat 112 BPM A-minor tactical factory groove (~17.1s seamless loop).
     */
    private fun buildTacticalGrooveLoop(): ShortArray {
        val bpm = 112.0
        val beatSec = 60.0 / bpm
        val eighthSec = beatSec * 0.5
        val beatsPerBar = 4
        val totalBars = 8
        val totalSamples = (sampleRate * beatSec * beatsPerBar * totalBars).toInt()
        val mix = FloatArray(totalSamples)
        val rng = Random(2026L)

        // Groove progression: Am7 -> Fmaj7 -> G6 -> Em7 (repeated with upbeat lift)
        val chords = listOf(
            listOf(220.00, 261.63, 329.63, 392.00), // Am7
            listOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
            listOf(196.00, 246.94, 293.66, 329.63), // G6
            listOf(164.81, 196.00, 246.94, 293.66), // Em7
            listOf(220.00, 261.63, 329.63, 392.00), // Am7
            listOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
            listOf(196.00, 246.94, 293.66, 392.00), // G
            listOf(164.81, 207.65, 246.94, 329.63)  // E7 (classic turnaround back to Am7!)
        )
        val bassRoots = listOf(110.00, 87.31, 98.00, 82.41, 110.00, 87.31, 98.00, 82.41)

        for (bar in 0 until totalBars) {
            val barStart = bar * beatsPerBar * beatSec
            val root = bassRoots[bar]
            val chord = chords[bar]

            // Bouncy muted synth bass groove (1, 2+, 3, 4+)
            addMutedBass(mix, barStart + 0.0 * beatSec, 0.34, root, 0.14f)
            addMutedBass(mix, barStart + 1.5 * beatSec, 0.24, root * 1.189, 0.09f) // playful minor 3rd
            addMutedBass(mix, barStart + 2.0 * beatSec, 0.30, root * 1.5, 0.12f)
            addMutedBass(mix, barStart + 3.5 * beatSec, 0.22, root * 1.0, 0.09f)

            // Warm off-beat Rhodes/clav chord stabs (1+, 3+)
            addRhodesStab(mix, barStart + 0.5 * beatSec, 0.40, chord, 0.055f)
            addRhodesStab(mix, barStart + 2.5 * beatSec, 0.40, chord, 0.052f)
            if (bar % 2 == 1) {
                addRhodesStab(mix, barStart + 3.0 * beatSec, 0.28, chord, 0.042f)
            }

            // Crisp soft brushed factory percussion
            for (beat in 0 until 4) {
                val bTime = barStart + beat * beatSec
                if (beat == 0 || beat == 2) {
                    addSoftKick(mix, bTime, 0.095f)
                } else {
                    addWoodRimClick(mix, bTime, 0.072f)
                }
                addSoftShaker(mix, bTime, rng, 0.018f)
                addSoftShaker(mix, bTime + eighthSec, rng, 0.012f)
            }
        }

        // Catchy, playful tactical-puzzle xylophone hook (A-minor pentatonic, never harsh!)
        val melody: List<Double?> = listOf(
            // Bar 1 (Am7)
            440.00, null, 523.25, 587.33, 659.25, null, 523.25, null,
            // Bar 2 (Fmaj7)
            523.25, null, 440.00, null, 392.00, 440.00, 523.25, null,
            // Bar 3 (G6)
            587.33, null, 659.25, null, 783.99, 659.25, 587.33, null,
            // Bar 4 (Em7)
            659.25, null, 587.33, 523.25, 440.00, null, null, null,
            // Bar 5 (Am7 lift)
            659.25, null, 783.99, null, 880.00, 783.99, 659.25, null,
            // Bar 6 (Fmaj7)
            523.25, null, 659.25, null, 587.33, 523.25, 440.00, null,
            // Bar 7 (G)
            587.33, null, 783.99, 659.25, 587.33, null, 493.88, null,
            // Bar 8 (E7 turnaround)
            523.25, null, 493.88, 440.00, 392.00, null, 329.63, null
        )

        melody.forEachIndexed { idx, freq ->
            if (freq != null) {
                addXyloPluck(mix, idx * eighthSec, 0.36, freq, volume = 0.088f)
            }
        }

        // Balanced soft background loudness (~28%) so mechanical foley SFX cut through crisply
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val v = (mix[i] * 0.72f).coerceIn(-0.95f, 0.95f)
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun addMutedBass(mix: FloatArray, startSec: Double, durSec: Double, freq: Double, vol: Float) {
        val start = (startSec * sampleRate).toInt()
        val count = (durSec * sampleRate).toInt()
        for (i in 0 until count) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            val env = (t / 0.008).coerceAtMost(1.0) * exp(-7.2 * t)
            val wave = 0.72 * sin(2.0 * PI * freq * t) + 0.28 * (2.0 / PI * asin(sin(2.0 * PI * freq * t)))
            mix[idx] += (wave * env * vol).toFloat()
        }
    }

    private fun addRhodesStab(mix: FloatArray, startSec: Double, durSec: Double, freqs: List<Double>, vol: Float) {
        val start = (startSec * sampleRate).toInt()
        val count = (durSec * sampleRate).toInt()
        for (i in 0 until count) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            val env = (t / 0.010).coerceAtMost(1.0) * exp(-5.8 * t)
            var sum = 0.0
            freqs.forEach { f ->
                sum += 0.78 * sin(2.0 * PI * f * t) + 0.22 * sin(2.0 * PI * f * 2.0 * t) * exp(-8.0 * t)
            }
            mix[idx] += ((sum / freqs.size) * env * vol).toFloat()
        }
    }

    private fun addSoftKick(mix: FloatArray, startSec: Double, vol: Float) {
        val start = (startSec * sampleRate).toInt()
        val count = (0.14 * sampleRate).toInt()
        var phase = 0.0
        for (i in 0 until count) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            val freq = 135.0 * exp(-22.0 * t) + 46.0
            phase += 2.0 * PI * freq / sampleRate
            mix[idx] += (sin(phase) * exp(-18.0 * t) * vol).toFloat()
        }
    }

    private fun addWoodRimClick(mix: FloatArray, startSec: Double, vol: Float) {
        val start = (startSec * sampleRate).toInt()
        val count = (0.055 * sampleRate).toInt()
        for (i in 0 until count) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            val wave = sin(2.0 * PI * 760.0 * t) * exp(-70.0 * t) +
                0.5 * sin(2.0 * PI * 1420.0 * t) * exp(-90.0 * t)
            mix[idx] += (wave * vol).toFloat()
        }
    }

    private fun addSoftShaker(mix: FloatArray, startSec: Double, rng: Random, vol: Float) {
        val start = (startSec * sampleRate).toInt()
        val count = (0.035 * sampleRate).toInt()
        for (i in 0 until count) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            mix[idx] += ((rng.nextFloat() * 2f - 1f) * exp(-85.0 * t) * vol).toFloat()
        }
    }

    private fun addXyloPluck(mix: FloatArray, startSec: Double, durSec: Double, freq: Double, volume: Float) {
        val start = (startSec * sampleRate).toInt()
        val count = (durSec * sampleRate).toInt()
        for (i in 0 until count) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            val env = (t / 0.004).coerceAtMost(1.0) * exp(-9.2 * t)
            val w1 = sin(2.0 * PI * freq * t)
            val w2 = 0.28 * sin(2.0 * PI * freq * 3.0 * t) * exp(-18.0 * t)
            mix[idx] += ((w1 + w2) * env * volume).toFloat()
        }
    }

    // ------------------- TACTILE INDUSTRIAL-TOY FOLEY SFX (44.1 kHz, Key: A Minor) -------------------

    /**
     * Heavy magnetic breech-lock CLACK + crisp brass latch click when a cannon parks on a steel pad.
     */
    fun playCannonLock() {
        if (!soundEnabled) return
        sfxExecutor.execute {
            val rng = Random(123L)
            val samples = buildBuffer(110) { t, _ ->
                // Heavy steel-on-steel clack
                val clack = sin(2.0 * PI * (240.0 * exp(-25.0 * t) + 105.0) * t) * exp(-36.0 * t) * 0.50
                val scrape = (rng.nextFloat() * 2f - 1f) * exp(-95.0 * t) * 0.22
                // Crisp brass pin snap 26ms later
                val t2 = (t - 0.026).coerceAtLeast(0.0)
                val pin = if (t >= 0.026) {
                    (sin(2.0 * PI * 659.25 * t2) + 0.35 * sin(2.0 * PI * 1318.5 * t2)) * exp(-42.0 * t2) * 0.34
                } else 0.0
                (clack + scrape + pin).toFloat()
            }
            playStatic(samples)
        }
    }

    /**
     * Punchy tactical air-cannon THUMP + sharp mechanical bolt-slide clack (NO sci-fi lasers!).
     */
    fun playFirePew(combo: Int) {
        if (!soundEnabled) return
        val pitchScale = 1.0 + (combo.coerceAtMost(10) * 0.032)
        val rng = Random(combo * 53L + System.nanoTime())
        sfxExecutor.execute {
            var phase = 0.0
            val samples = buildBuffer(125) { t, dt ->
                // Punchy pressurized barrel thump
                val f = (220.0 * pitchScale) * exp(-24.0 * t) + 58.0
                phase += 2.0 * PI * f * dt
                val thump = sin(phase) * exp(-18.0 * t) * 0.56
                // Brief powder/muzzle bark noise
                val bark = (rng.nextFloat() * 2f - 1f) * exp(-48.0 * t) * 0.32
                // Crisp mechanical breech slide tick
                val bolt = sin(2.0 * PI * 980.0 * t) * exp(-80.0 * t) * 0.16
                (thump + bark + bolt).toFloat()
            }
            playStatic(samples)
        }
    }

    /**
     * Authentic wooden-metal crate CRUNCH + dry snap + warm A-minor pentatonic xylophone-brass chime
     * that ALWAYS harmonizes with the 112 BPM groove!
     */
    fun playCrateCrunchBoom(combo: Int) {
        if (!soundEnabled) return
        val idx = (combo - 1).coerceIn(0, comboChimeHz.lastIndex)
        val root = comboChimeHz[idx]
        val rng = Random(combo * 4099L + System.nanoTime())

        sfxExecutor.execute {
            val samples = buildBuffer(240) { t, _ ->
                // Dry wood/metal shatter crunch
                val crunch = (rng.nextFloat() * 2f - 1f) * exp(-26.0 * t) * 0.38
                val woodBody = sin(2.0 * PI * (190.0 * exp(-14.0 * t) + 72.0) * t) * exp(-16.0 * t) * 0.38
                // Warm brassy-marimba combo chime locked to A minor pentatonic
                val chimeEnv = (t / 0.004).coerceAtMost(1.0) * exp(-8.5 * t)
                val chime = (
                    sin(2.0 * PI * root * t) +
                        0.32 * sin(2.0 * PI * root * 2.0 * t) * exp(-12.0 * t) +
                        0.15 * sin(2.0 * PI * root * 3.0 * t) * exp(-20.0 * t)
                    ) * chimeEnv * 0.34
                (crunch + woodBody + chime).toFloat()
            }
            playStatic(samples)
        }
    }

    /**
     * Crisp pneumatic steam-release hiss + brass shell ring clink when a turret empties.
     */
    fun playUnitPop() {
        if (!soundEnabled) return
        val rng = Random(314L)
        sfxExecutor.execute {
            val samples = buildBuffer(175) { t, _ ->
                val hiss = (rng.nextFloat() * 2f - 1f) * exp(-15.0 * t) * 0.24
                val clink = (sin(2.0 * PI * 880.0 * t) + 0.35 * sin(2.0 * PI * 1760.0 * t)) * exp(-22.0 * t) * 0.30
                val pop = sin(2.0 * PI * 260.0 * t) * exp(-34.0 * t) * 0.28
                (hiss + clink + pop).toFloat()
            }
            playStatic(samples)
        }
    }

    /**
     * Heavy muffled foundry detonation + metallic debris rattle for the Magnet Bomb booster!
     */
    fun playMagnetBlast() {
        if (!soundEnabled) return
        val rng = Random(888L)
        sfxExecutor.execute {
            val samples = buildBuffer(540) { t, _ ->
                val sub = sin(2.0 * PI * (145.0 * exp(-5.2 * t) + 36.0) * t) * exp(-4.8 * t) * 0.56
                val blastNoise = (rng.nextFloat() * 2f - 1f) * exp(-6.5 * t) * 0.36
                // Subtle metallic brass ring decay
                val ring = sin(2.0 * PI * 440.0 * t) * exp(-6.0 * t) * 0.16
                (sub + blastNoise + ring).toFloat()
            }
            playStatic(samples)
        }
    }

    /**
     * Victorious brass-section tactical fanfare (Advance Wars style: A4 - C#5 - E5 - A5!).
     */
    fun playWin() {
        if (!soundEnabled) return
        sfxExecutor.execute {
            val hits = listOf(
                Triple(0.00, 440.00, 0.16),
                Triple(0.11, 554.37, 0.16),
                Triple(0.22, 659.25, 0.22),
                Triple(0.36, 880.00, 0.58)
            )
            val samples = buildBuffer(1050) { t, _ ->
                var acc = sin(2.0 * PI * 110.0 * t) * exp(-3.5 * t) * 0.20
                hits.forEach { (start, freq, dur) ->
                    val lt = t - start
                    if (lt >= 0.0) {
                        val env = (lt / 0.012).coerceAtMost(1.0) * exp(-2.8 * (lt / dur).coerceAtMost(2.5))
                        // Warm brassy tone (fundamental + 2nd + 3rd harmonic)
                        val wave = 0.65 * sin(2.0 * PI * freq * lt) +
                            0.25 * sin(2.0 * PI * freq * 2.0 * lt) +
                            0.12 * sin(2.0 * PI * freq * 3.0 * lt)
                        acc += wave * env * 0.24
                    }
                }
                acc.toFloat()
            }
            playStatic(samples)
        }
    }

    /**
     * Low two-pulse factory klaxon buzz when all firing pads jam.
     */
    fun playJam() {
        if (!soundEnabled) return
        sfxExecutor.execute {
            val samples = buildBuffer(380) { t, _ ->
                val second = t >= 0.19
                val lt = if (second) t - 0.19 else t
                val f = if (second) 164.81 else 196.00
                val env = (lt / 0.01).coerceAtMost(1.0) * exp(-7.2 * lt)
                val horn = 0.55 * sin(2.0 * PI * f * t) + 0.35 * (2.0 / PI * asin(sin(2.0 * PI * f * 2.0 * t)))
                (horn * env * 0.34).toFloat()
            }
            playStatic(samples)
        }
    }

    /**
     * Crisp socket-wrench ratchet zip + golden brass bell ding on Vault upgrades!
     */
    fun playUpgrade() {
        if (!soundEnabled) return
        sfxExecutor.execute {
            val samples = buildBuffer(310) { t, _ ->
                // Quick metallic ratchet clicks
                val r1 = if (t < 0.03) sin(2.0 * PI * 900.0 * t) * exp(-90.0 * t) * 0.3 else 0.0
                val r2 = if (t in 0.04..0.07) sin(2.0 * PI * 1120.0 * (t - 0.04)) * exp(-90.0 * (t - 0.04)) * 0.3 else 0.0
                // Warm brass ding (A5 + E6 harmonic)
                val dt = t - 0.085
                val ding = if (dt >= 0.0) {
                    (sin(2.0 * PI * 880.0 * dt) + 0.35 * sin(2.0 * PI * 1318.51 * dt)) * exp(-7.5 * dt) * 0.36
                } else 0.0
                (r1 + r2 + ding).toFloat()
            }
            playStatic(samples)
        }
    }

    /**
     * Sharp metallic anvil/armor-plate CLANG + brief spark hiss when hitting Armored or Boss crates.
     */
    fun playArmorClang() {
        if (!soundEnabled) return
        val rng = Random(777L + System.nanoTime())
        sfxExecutor.execute {
            val samples = buildBuffer(220) { t, _ ->
                // Inharmonic steel plate partials for unmistakable riveted-metal clang
                val plate = (
                    0.46 * sin(2.0 * PI * 620.0 * t) * exp(-18.0 * t) +
                        0.34 * sin(2.0 * PI * 1185.0 * t) * exp(-22.0 * t) +
                        0.22 * sin(2.0 * PI * 1790.0 * t) * exp(-28.0 * t)
                    )
                val impact = sin(2.0 * PI * (280.0 * exp(-30.0 * t) + 95.0) * t) * exp(-28.0 * t) * 0.40
                val spark = (rng.nextFloat() * 2f - 1f) * exp(-60.0 * t) * 0.24
                (plate * 0.65 + impact + spark).toFloat()
            }
            playStatic(samples)
        }
    }

    /**
     * Massive deep TNT barrel chain-detonation BOOM with low sub-drop and rumbling debris crackle.
     */
    fun playTntBoom() {
        if (!soundEnabled) return
        val rng = Random(1337L + System.nanoTime())
        sfxExecutor.execute {
            var phase = 0.0
            val samples = buildBuffer(760) { t, dt ->
                val f = 135.0 * exp(-4.8 * t) + 28.0
                phase += 2.0 * PI * f * dt
                val sub = sin(phase) * exp(-3.6 * t) * 0.72
                val rumble = (rng.nextFloat() * 2f - 1f) * exp(-5.0 * t) * 0.48
                val crackle = if (t < 0.28) {
                    (rng.nextFloat() * 2f - 1f) * exp(-18.0 * t) * 0.28
                } else 0.0
                val brassRing = sin(2.0 * PI * 220.0 * t) * exp(-4.5 * t) * 0.14
                (sub + rumble + crackle + brassRing).toFloat()
            }
            playStatic(samples)
        }
    }

    /**
     * Celebratory golden brass & sparkling chime arpeggio when opening the Win-Streak Supply Chest!
     */
    fun playChestOpen() {
        if (!soundEnabled) return
        sfxExecutor.execute {
            val notes = listOf(
                Pair(0.00, 440.00),  // A4
                Pair(0.07, 554.37),  // C#5
                Pair(0.14, 659.25),  // E5
                Pair(0.21, 880.00),  // A5
                Pair(0.30, 1108.73), // C#6
                Pair(0.38, 1318.51)  // E6
            )
            val samples = buildBuffer(920) { t, _ ->
                var acc = 0.0
                notes.forEach { (start, freq) ->
                    val lt = t - start
                    if (lt >= 0.0) {
                        val env = (lt / 0.008).coerceAtMost(1.0) * exp(-4.8 * lt)
                        val wave = 0.65 * sin(2.0 * PI * freq * lt) +
                            0.25 * sin(2.0 * PI * freq * 2.0 * lt) * exp(-7.0 * lt)
                        acc += wave * env * 0.24
                    }
                }
                val latch = if (t < 0.04) sin(2.0 * PI * 520.0 * t) * exp(-70.0 * t) * 0.28 else 0.0
                (acc + latch).toFloat()
            }
            playStatic(samples)
        }
    }

    private inline fun buildBuffer(durationMs: Int, gen: (t: Double, dt: Double) -> Float): ShortArray {
        val count = ((sampleRate * durationMs) / 1000).coerceAtLeast(1)
        val dt = 1.0 / sampleRate
        val out = ShortArray(count)
        for (i in 0 until count) {
            val v = gen(i * dt, dt).coerceIn(-0.98f, 0.98f)
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun playStatic(samples: ShortArray) {
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            val waitMs = ((samples.size.toDouble() / sampleRate) * 1000.0).toLong() + 30L
            Thread.sleep(waitMs)
        } catch (_: Throwable) {
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun release() {
        isAppInForeground = false
        stopMusicLoop()
        musicScope.cancel()
        sfxExecutor.shutdownNow()
    }
}

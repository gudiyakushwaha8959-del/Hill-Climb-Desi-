package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.media.audiofx.LoudnessEnhancer
import android.speech.tts.TextToSpeech
import com.example.R
import com.example.game.model.VehicleType
import com.example.game.physics.GameAudioCallback
import com.example.game.physics.SurfaceType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class DesiAudioEngine(private val context: Context) : GameAudioCallback {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val musicLock = Any()
    private val sampleRate = 22050

    @Volatile
    var soundEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                stopEngineLoop()
                pendingGameOverJingleJob?.cancel()
                pendingGameOverJingleJob = null
                runCatching { tts?.stop() }
            }
        }

    @Volatile
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                stopGameplayMusic(resetToStart = false)
                stopLobbyMusic(resetToStart = false)
            }
        }

    private var soundPool: SoundPool? = null
    private var bgmPlayer: MediaPlayer? = null
    private var bgmLoudnessEnhancer: LoudnessEnhancer? = null
    private var lobbyPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var initialized = false
    private var pendingGameOverJingleJob: Job? = null

    private var idCarEngineLoop = 0
    private var idCarHorn = 0
    private var idCoin = 0
    private var idFuel = 0
    private var idLowFuel = 0
    private var idDhol = 0
    private var idMud = 0
    private var idWood = 0
    private var idSpring = 0
    private var idWrench = 0
    private var idClick = 0
    private var idCrash = 0
    private var idGameOver = 0
    private var idNitro = 0

    private var activeEngineStream = 0

    init {
        initSoundPoolAndSynthesize()
        initTts()
    }

    private fun initSoundPoolAndSynthesize() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(attrs)
            .build()

        scope.launch {
            runCatching {
                val sp = soundPool ?: return@launch
                val dir = File(context.cacheDir, "desi_sfx_v3").apply { mkdirs() }

                idCarEngineLoop = loadWav(sp, dir, "car_engine.wav", synthRallyCarEngine())
                idCarHorn = loadWav(sp, dir, "car_horn.wav", synthDesiCarHorn())
                idCoin = loadWav(sp, dir, "coin.wav", synthCoinChime())
                idFuel = loadWav(sp, dir, "fuel.wav", synthFuelPour())
                idLowFuel = loadWav(sp, dir, "low_fuel.wav", synthLowFuelBeep())
                idDhol = loadWav(sp, dir, "dhol.wav", synthDholRoll())
                idMud = loadWav(sp, dir, "mud.wav", synthMudSquelch())
                idWood = loadWav(sp, dir, "wood.wav", synthBambooRattle())
                idSpring = loadWav(sp, dir, "spring.wav", synthSpringCreak())
                idWrench = loadWav(sp, dir, "wrench.wav", synthWrenchRatchet())
                idClick = loadWav(sp, dir, "click.wav", synthUiClick())
                idCrash = loadWav(sp, dir, "crash.wav", synthCrashImpact())
                idGameOver = loadWav(sp, dir, "game_over.wav", synthGameOverJingle())
                idNitro = loadWav(sp, dir, "nitro.wav", synthNitroWhoosh())
                initialized = true
            }
        }
    }

    private fun releaseBgmPlayerLocked() {
        runCatching { bgmLoudnessEnhancer?.release() }
        bgmLoudnessEnhancer = null
        runCatching {
            bgmPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        bgmPlayer = null
    }

    private fun releaseLobbyPlayerLocked() {
        runCatching {
            lobbyPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        lobbyPlayer = null
    }

    private fun ensureBgmPlayerLocked(): MediaPlayer? {
        bgmPlayer?.let { return it }
        return runCatching {
            val mp = MediaPlayer.create(context.applicationContext, R.raw.bgm_gameplay) ?: return@runCatching null
            mp.isLooping = true
            mp.setVolume(1.0f, 1.0f)
            mp.setOnErrorListener { _, _, _ ->
                synchronized(musicLock) { releaseBgmPlayerLocked() }
                true
            }
            runCatching {
                val enhancer = LoudnessEnhancer(mp.audioSessionId)
                enhancer.setTargetGain(650) // +6.5 dB punchy music boost
                enhancer.enabled = true
                bgmLoudnessEnhancer = enhancer
            }
            bgmPlayer = mp
            mp
        }.getOrNull()
    }

    fun startGameplayMusic(restart: Boolean = false) {
        pendingGameOverJingleJob?.cancel()
        pendingGameOverJingleJob = null
        if (!musicEnabled) return
        synchronized(musicLock) {
            stopLobbyMusicLocked(resetToStart = false)
            val ok = runCatching {
                val mp = ensureBgmPlayerLocked() ?: return
                mp.isLooping = true
                mp.setVolume(1.0f, 1.0f)
                if (restart) {
                    if (mp.isPlaying) mp.pause()
                    mp.seekTo(0)
                }
                if (!mp.isPlaying) {
                    mp.start()
                }
            }.isSuccess
            if (!ok) {
                // Recover cleanly with a fresh single instance so BGM never dies or overlaps
                releaseBgmPlayerLocked()
                runCatching {
                    val fresh = ensureBgmPlayerLocked() ?: return
                    fresh.seekTo(0)
                    fresh.start()
                }
            }
        }
    }

    fun stopGameplayMusic(resetToStart: Boolean = true) {
        synchronized(musicLock) {
            stopGameplayMusicLocked(resetToStart)
        }
    }

    private fun stopGameplayMusicLocked(resetToStart: Boolean) {
        runCatching {
            val mp = bgmPlayer ?: return
            if (mp.isPlaying) {
                mp.pause()
            }
            if (resetToStart) {
                mp.seekTo(0)
            }
        }.onFailure {
            releaseBgmPlayerLocked()
        }
    }

    private fun ensureLobbyPlayerLocked(): MediaPlayer? {
        lobbyPlayer?.let { return it }
        return runCatching {
            val mp = MediaPlayer.create(context.applicationContext, R.raw.bgm_lobby) ?: return@runCatching null
            mp.isLooping = true
            mp.setVolume(0.88f, 0.88f)
            mp.setOnErrorListener { _, _, _ ->
                synchronized(musicLock) { releaseLobbyPlayerLocked() }
                true
            }
            lobbyPlayer = mp
            mp
        }.getOrNull()
    }

    fun startLobbyMusic(restart: Boolean = false) {
        pendingGameOverJingleJob?.cancel()
        pendingGameOverJingleJob = null
        if (!musicEnabled) return
        synchronized(musicLock) {
            stopGameplayMusicLocked(resetToStart = false)
            val ok = runCatching {
                val mp = ensureLobbyPlayerLocked() ?: return
                mp.isLooping = true
                mp.setVolume(0.88f, 0.88f)
                if (restart) {
                    if (mp.isPlaying) mp.pause()
                    mp.seekTo(0)
                }
                if (!mp.isPlaying) {
                    mp.start()
                }
            }.isSuccess
            if (!ok) {
                releaseLobbyPlayerLocked()
                runCatching {
                    val fresh = ensureLobbyPlayerLocked() ?: return
                    fresh.seekTo(0)
                    fresh.start()
                }
            }
        }
    }

    fun stopLobbyMusic(resetToStart: Boolean = false) {
        synchronized(musicLock) {
            stopLobbyMusicLocked(resetToStart)
        }
    }

    private fun stopLobbyMusicLocked(resetToStart: Boolean) {
        runCatching {
            val mp = lobbyPlayer ?: return
            if (mp.isPlaying) {
                mp.pause()
            }
            if (resetToStart) {
                mp.seekTo(0)
            }
        }.onFailure {
            releaseLobbyPlayerLocked()
        }
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val indianEnglish = Locale("en", "IN")
                    val res = tts?.setLanguage(indianEnglish)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts?.setLanguage(Locale.US)
                    }
                    tts?.setPitch(1.12f)
                    tts?.setSpeechRate(1.16f)
                    ttsReady = true
                }
            }
        }
    }

    private fun loadWav(sp: SoundPool, dir: File, name: String, pcm: ShortArray): Int {
        val file = File(dir, name)
        writeWavFile(file, pcm, sampleRate)
        return sp.load(file.absolutePath, 1)
    }

    private fun playSfx(soundId: Int, volume: Float = 0.55f, rate: Float = 1.0f) {
        if (!soundEnabled || !initialized || soundId == 0) return
        runCatching {
            soundPool?.play(soundId, volume, volume, 1, 0, rate.coerceIn(0.5f, 2.0f))
        }
    }

    fun playUiClick() = playSfx(idClick, volume = 0.48f, rate = 1.0f)
    fun playWrenchUpgrade() = playSfx(idWrench, volume = 0.62f, rate = 1.0f)
    fun playHornPreview(vehicle: VehicleType) = playSfx(idCarHorn, volume = 0.65f)

    fun stopEngineLoop() {
        if (activeEngineStream != 0) {
            runCatching { soundPool?.stop(activeEngineStream) }
            activeEngineStream = 0
        }
    }

    override fun onEngineState(
        vehicle: VehicleType,
        rpmNorm: Float,
        throttle: Boolean,
        nitro: Boolean,
        pausedOrEnded: Boolean
    ) {
        if (!soundEnabled || !initialized || pausedOrEnded) {
            if (activeEngineStream != 0) stopEngineLoop()
            if (pausedOrEnded) stopGameplayMusic(resetToStart = false)
            return
        }
        val sp = soundPool ?: return
        if (idCarEngineLoop == 0) return

        // Keep engine hum subtle so the gameplay music stays clearly higher in the mix
        val rate = (0.72f + rpmNorm.coerceIn(0f, 1f) * 1.15f + if (nitro) 0.16f else 0f).coerceIn(0.70f, 1.98f)
        val vol = (0.06f + (if (throttle) 0.06f else 0.0f) + rpmNorm * 0.05f).coerceIn(0.06f, 0.17f)

        if (activeEngineStream == 0) {
            activeEngineStream = sp.play(idCarEngineLoop, vol, vol, 0, -1, rate)
        } else {
            sp.setRate(activeEngineStream, rate)
            sp.setVolume(activeEngineStream, vol, vol)
        }
    }

    override fun onCoinPickup(streak: Int) {
        val pitch = (1.0f + streak * 0.055f).coerceAtMost(1.65f)
        playSfx(idCoin, volume = 0.48f, rate = pitch)
    }

    override fun onFuelPickup(nearMiss: Boolean) {
        playSfx(idFuel, volume = 0.60f, rate = if (nearMiss) 1.15f else 1.0f)
    }

    override fun onLowFuelBeep() {
        playSfx(idLowFuel, volume = 0.50f, rate = 1.0f)
    }

    override fun onFlipOrMilestone() {
        playSfx(idDhol, volume = 0.62f, rate = 1.0f)
    }

    override fun onHornPressed(vehicle: VehicleType, triggeredNitro: Boolean) {
        playSfx(idCarHorn, volume = 0.62f)
        if (triggeredNitro) {
            playSfx(idNitro, volume = 0.58f, rate = 1.0f)
        }
    }

    override fun onSurfaceFoley(surface: SurfaceType, speed: Float) {
        val rate = (0.85f + speed * 0.03f).coerceIn(0.8f, 1.4f)
        when (surface) {
            SurfaceType.MUD -> playSfx(idMud, volume = 0.45f, rate = rate)
            SurfaceType.BAMBOO_BRIDGE -> playSfx(idWood, volume = 0.44f, rate = rate)
            SurfaceType.SPEED_BREAKER -> playSfx(idSpring, volume = 0.42f, rate = 1.05f)
            SurfaceType.WATER -> playSfx(idMud, volume = 0.38f, rate = 1.35f)
            else -> Unit
        }
    }

    override fun onHardLanding() {
        playSfx(idSpring, volume = 0.50f, rate = 0.95f)
    }

    override fun onCrash() {
        onGameOver(crashed = true)
    }

    override fun onGameOver(crashed: Boolean) {
        stopEngineLoop()
        stopGameplayMusic(resetToStart = true)
        runCatching { tts?.stop() }
        pendingGameOverJingleJob?.cancel()
        if (crashed) {
            playSfx(idCrash, volume = 0.78f, rate = 1.0f)
            pendingGameOverJingleJob = scope.launch {
                delay(240L)
                playSfx(idGameOver, volume = 0.88f, rate = 1.0f)
            }
        } else {
            pendingGameOverJingleJob = null
            playSfx(idGameOver, volume = 0.88f, rate = 1.0f)
        }
    }

    override fun onVoiceLine(line: String) {
        if (!soundEnabled || !ttsReady) return
        runCatching {
            tts?.speak(line, TextToSpeech.QUEUE_FLUSH, null, "desi_voice_${System.nanoTime()}")
        }
    }

    fun release() {
        stopEngineLoop()
        pendingGameOverJingleJob?.cancel()
        pendingGameOverJingleJob = null
        scope.cancel()
        synchronized(musicLock) {
            releaseBgmPlayerLocked()
            releaseLobbyPlayerLocked()
        }
        runCatching { soundPool?.release() }
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        soundPool = null
        tts = null
    }

    // --- Procedural PCM Sound Synthesizers ---

    private fun synthRallyCarEngine(): ShortArray {
        // Throaty 4-cylinder hill-climb rally car engine purr & growl
        val duration = 0.42f
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        val rng = Random(17)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val fundamental = 92f
            val wave = sin(2f * PI.toFloat() * fundamental * t) * 0.42f +
                sin(2f * PI.toFloat() * (fundamental * 2f) * t) * 0.30f +
                sin(2f * PI.toFloat() * (fundamental * 3f) * t) * 0.16f +
                sin(2f * PI.toFloat() * (fundamental * 4f) * t) * 0.08f
            val firingPulse = 0.62f + 0.38f * sin(2f * PI.toFloat() * 19.0f * t)
            val exhaustAir = (rng.nextFloat() * 2f - 1f) * 0.10f
            val sample = (wave + exhaustAir) * firingPulse
            out[i] = (sample.coerceIn(-1f, 1f) * 24000).toInt().toShort()
        }
        return out
    }

    private fun synthDesiCarHorn(): ShortArray {
        // Classic Indian car dual-tone "Peep-Peep!" horn
        val dur = 0.38f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = when {
                t < 0.14f -> (minOf(t / 0.012f, 1f) * minOf((0.14f - t) / 0.015f, 1f)).coerceIn(0f, 1f)
                t in 0.19f..0.36f -> {
                    val lt = t - 0.19f
                    (minOf(lt / 0.012f, 1f) * minOf((0.17f - lt) / 0.02f, 1f)).coerceIn(0f, 1f)
                }
                else -> 0f
            }
            // Dual-tone 440Hz + 554Hz car horn chord
            val h1 = sin(2f * PI.toFloat() * 440f * t) * 0.45f + sin(2f * PI.toFloat() * 880f * t) * 0.20f
            val h2 = sin(2f * PI.toFloat() * 554.37f * t) * 0.42f + sin(2f * PI.toFloat() * 1108.7f * t) * 0.16f
            out[i] = (((h1 + h2) * 0.68f * env).coerceIn(-1f, 1f) * 26500).toInt().toShort()
        }
        return out
    }

    private fun synthCoinChime(): ShortArray {
        val dur = 0.22f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val f = if (t < 0.07f) 1174.66f else 1567.98f
            val env = exp(-t * 14f)
            val s = (sin(2f * PI.toFloat() * f * t) * 0.7f + sin(2f * PI.toFloat() * f * 2.02f * t) * 0.3f) * env
            out[i] = (s.coerceIn(-1f, 1f) * 26000).toInt().toShort()
        }
        return out
    }

    private fun synthFuelPour(): ShortArray {
        val dur = 0.42f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val glugCycle = (t * 7.2f) % 1f
            val f = 260f + glugCycle * 420f + t * 240f
            val env = sin(glugCycle * PI.toFloat()) * (1f - t / dur * 0.35f)
            val s = sin(2f * PI.toFloat() * f * t) * env
            out[i] = (s.coerceIn(-1f, 1f) * 25000).toInt().toShort()
        }
        return out
    }

    private fun synthLowFuelBeep(): ShortArray {
        val dur = 0.20f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val on = (t < 0.07f) || (t in 0.11f..0.18f)
            val s = if (on) sin(2f * PI.toFloat() * 980f * t) * 0.7f else 0f
            out[i] = (s.coerceIn(-1f, 1f) * 24000).toInt().toShort()
        }
        return out
    }

    private fun synthDholRoll(): ShortArray {
        val dur = 0.62f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        val rng = Random(33)
        val hitTimes = floatArrayOf(0.00f, 0.11f, 0.19f, 0.30f, 0.40f, 0.48f)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            var mix = 0f
            for (hIdx in hitTimes.indices) {
                val dt = t - hitTimes[hIdx]
                if (dt >= 0f && dt < 0.18f) {
                    val isBass = (hIdx % 2 == 0)
                    val env = exp(-dt * (if (isBass) 16f else 28f))
                    val freq = if (isBass) (145f - dt * 260f).coerceAtLeast(65f) else 420f
                    val tone = sin(2f * PI.toFloat() * freq * dt)
                    val snap = if (!isBass) (rng.nextFloat() * 2f - 1f) * 0.45f else 0f
                    mix += (tone * 0.85f + snap) * env
                }
            }
            out[i] = ((mix * 0.65f).coerceIn(-1f, 1f) * 28000).toInt().toShort()
        }
        return out
    }

    private fun synthMudSquelch(): ShortArray {
        val dur = 0.22f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        val rng = Random(44)
        var lp = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = sin((t / dur) * PI.toFloat())
            val raw = (rng.nextFloat() * 2f - 1f) * 0.6f + sin(2f * PI.toFloat() * (180f + 160f * sin(t * 28f)) * t) * 0.4f
            lp += (raw - lp) * 0.22f
            out[i] = ((lp * env).coerceIn(-1f, 1f) * 25000).toInt().toShort()
        }
        return out
    }

    private fun synthBambooRattle(): ShortArray {
        val dur = 0.26f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        val knocks = floatArrayOf(0.0f, 0.085f, 0.17f)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            var mix = 0f
            for (k in knocks.indices) {
                val dt = t - knocks[k]
                if (dt >= 0f && dt < 0.06f) {
                    val env = exp(-dt * 55f)
                    val f = 520f + k * 65f
                    mix += sin(2f * PI.toFloat() * f * dt) * env
                }
            }
            out[i] = (mix.coerceIn(-1f, 1f) * 24000).toInt().toShort()
        }
        return out
    }

    private fun synthSpringCreak(): ShortArray {
        val dur = 0.28f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 9.5f)
            val f = 190f + 140f * sin(2f * PI.toFloat() * 11f * t)
            val s = (sin(2f * PI.toFloat() * f * t) * 0.7f + sin(2f * PI.toFloat() * 90f * t) * 0.3f) * env
            out[i] = (s.coerceIn(-1f, 1f) * 24000).toInt().toShort()
        }
        return out
    }

    private fun synthWrenchRatchet(): ShortArray {
        val dur = 0.34f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        val clicks = floatArrayOf(0.0f, 0.055f, 0.11f, 0.18f)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            var mix = 0f
            for (idx in clicks.indices) {
                val dt = t - clicks[idx]
                if (dt >= 0f && dt < 0.12f) {
                    val isFinal = idx == clicks.lastIndex
                    val env = exp(-dt * (if (isFinal) 18f else 70f))
                    val f = if (isFinal) 1380f else (820f + idx * 140f)
                    mix += sin(2f * PI.toFloat() * f * dt) * env
                }
            }
            out[i] = (mix.coerceIn(-1f, 1f) * 25000).toInt().toShort()
        }
        return out
    }

    private fun synthUiClick(): ShortArray {
        val dur = 0.06f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 65f)
            val s = sin(2f * PI.toFloat() * (640f + t * 1800f) * t) * env
            out[i] = (s.coerceIn(-1f, 1f) * 22000).toInt().toShort()
        }
        return out
    }

    private fun synthCrashImpact(): ShortArray {
        val dur = 0.45f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        val rng = Random(55)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val thudEnv = exp(-t * 10f)
            val thud = sin(2f * PI.toFloat() * (110f * exp(-t * 5f)) * t) * thudEnv
            val crunch = (rng.nextFloat() * 2f - 1f) * exp(-t * 16f) * 0.5f
            val comicBoing = if (t > 0.12f) {
                val bt = t - 0.12f
                sin(2f * PI.toFloat() * (280f + 160f * sin(bt * 24f)) * bt) * exp(-bt * 7f) * 0.45f
            } else 0f
            val s = thud * 0.8f + crunch + comicBoing
            out[i] = (s.coerceIn(-1f, 1f) * 29000).toInt().toShort()
        }
        return out
    }

    private fun synthGameOverJingle(): ShortArray {
        // Original royalty-free arcade descending brass/synth "Game Over" fail SFX
        val dur = 1.25f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        // Four descending chromatic notes: G4 -> F#4 -> F4 -> E4 (with downward pitch slide on final note)
        val starts = floatArrayOf(0.00f, 0.23f, 0.46f, 0.69f)
        val lengths = floatArrayOf(0.21f, 0.21f, 0.21f, 0.54f)
        val freqs = floatArrayOf(392.00f, 369.99f, 349.23f, 329.63f)

        var phase = 0f
        var bassPhase = 0f
        var activeNote = -1
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            var noteIdx = -1
            for (k in starts.indices) {
                if (t >= starts[k] && t < starts[k] + lengths[k]) {
                    noteIdx = k
                    break
                }
            }
            if (noteIdx != activeNote) {
                activeNote = noteIdx
            }
            if (noteIdx >= 0) {
                val lt = t - starts[noteIdx]
                val len = lengths[noteIdx]
                val isLast = noteIdx == 3
                val baseFreq = freqs[noteIdx]
                // Expressive pitch drop + gentle vibrato on the final sad note
                val freq = if (isLast) {
                    val bend = 1f - 0.14f * ((lt / len) * (lt / len))
                    val vib = 1f + 0.014f * sin(2f * PI.toFloat() * 6.5f * lt)
                    baseFreq * bend * vib
                } else {
                    baseFreq * (1f - 0.025f * (lt / len))
                }
                phase += (2f * PI.toFloat() * freq) / sampleRate
                bassPhase += (2f * PI.toFloat() * (freq * 0.5f)) / sampleRate

                val attack = (lt / 0.016f).coerceIn(0f, 1f)
                val release = ((len - lt) / (if (isLast) 0.14f else 0.045f)).coerceIn(0f, 1f)
                val decay = exp(-lt * (if (isLast) 2.2f else 3.2f))
                val env = attack * release * (0.45f + 0.55f * decay)

                // Warm retro brass harmonics
                val tone = sin(phase) * 0.55f +
                    sin(phase * 2f) * 0.26f +
                    sin(phase * 3f) * 0.13f +
                    sin(bassPhase) * 0.28f
                out[i] = ((tone * 0.72f * env).coerceIn(-1f, 1f) * 28500).toInt().toShort()
            } else {
                out[i] = 0
            }
        }
        return out
    }

    private fun synthNitroWhoosh(): ShortArray {
        val dur = 0.48f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        val rng = Random(66)
        var filt = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = sin((t / dur) * PI.toFloat())
            val white = rng.nextFloat() * 2f - 1f
            filt += (white - filt) * (0.08f + (t / dur) * 0.35f)
            val turbine = sin(2f * PI.toFloat() * (240f + t * 920f) * t) * 0.35f
            out[i] = (((filt * 0.7f + turbine) * env).coerceIn(-1f, 1f) * 24000).toInt().toShort()
        }
        return out
    }

    private fun writeWavFile(file: File, pcm: ShortArray, sampleRate: Int) {
        val byteLen = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray())
        header.putInt(36 + byteLen)
        header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray())
        header.putInt(16)
        header.putShort(1)
        header.putShort(1)
        header.putInt(sampleRate)
        header.putInt(sampleRate * 2)
        header.putShort(2)
        header.putShort(16)
        header.put("data".toByteArray())
        header.putInt(byteLen)

        val dataBuf = ByteBuffer.allocate(byteLen).order(ByteOrder.LITTLE_ENDIAN)
        for (s in pcm) dataBuf.putShort(s)

        FileOutputStream(file).use { fos ->
            fos.write(header.array())
            fos.write(dataBuf.array())
        }
    }
}

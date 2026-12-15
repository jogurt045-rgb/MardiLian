package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.BlockData
import com.example.model.BlockType
import com.example.model.ProjectData
import com.example.model.SpriteData
import com.example.model.SpriteShape
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class RuntimeSprite(
    val id: String,
    val name: String,
    val shape: SpriteShape,
    val colorHex: Long,
    val x: Float,
    val y: Float,
    val sizePercent: Float,
    val rotationDeg: Float,
    val visible: Boolean,
    val speechText: String? = null,
    val speechExpiresAtMs: Long = 0L,
    val blocks: List<BlockData> = emptyList()
)

data class RuntimeParticle(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val colorHex: Long,
    val life: Float
)

data class StageState(
    val sprites: List<RuntimeSprite> = emptyList(),
    val particles: List<RuntimeParticle> = emptyList(),
    val score: Int = 0,
    val isRunning: Boolean = false,
    val stageColorHex: Long = 0xFF1A1230
)

class GameRuntime(private val scope: CoroutineScope) {
    private val _state = MutableStateFlow(StageState())
    val state: StateFlow<StageState> = _state.asStateFlow()

    private val scriptJobs = mutableListOf<Job>()
    private var physicsJob: Job? = null
    private var nextParticleId = 1L

    fun loadProject(project: ProjectData) {
        stop()
        val initialSprites = project.sprites.map { it.toRuntime() }
        _state.value = StageState(
            sprites = initialSprites,
            particles = emptyList(),
            score = 0,
            isRunning = false,
            stageColorHex = project.stageColorHex
        )
    }

    fun start(project: ProjectData) {
        loadProject(project)
        _state.update { it.copy(isRunning = true) }

        physicsJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                val now = System.currentTimeMillis()
                _state.update { current ->
                    val updatedSprites = current.sprites.map { s ->
                        if (s.speechText != null && now > s.speechExpiresAtMs) {
                            s.copy(speechText = null)
                        } else s
                    }
                    val updatedParticles = current.particles.mapNotNull { p ->
                        val nextLife = p.life - 0.04f
                        if (nextLife <= 0f) null
                        else p.copy(
                            x = p.x + p.vx,
                            y = p.y + p.vy,
                            vy = p.vy - 0.15f,
                            life = nextLife
                        )
                    }
                    current.copy(sprites = updatedSprites, particles = updatedParticles)
                }
                delay(16L)
            }
        }

        // Launch WHEN_SCENE_STARTS blocks for each sprite
        _state.value.sprites.forEach { sprite ->
            val segments = extractHatScripts(sprite.blocks, BlockType.WHEN_SCENE_STARTS)
            segments.forEach { script ->
                val job = scope.launch(Dispatchers.Default) {
                    executeBlocks(sprite.id, script)
                }
                scriptJobs.add(job)
            }
        }
    }

    fun stop() {
        scriptJobs.forEach { it.cancel() }
        scriptJobs.clear()
        physicsJob?.cancel()
        physicsJob = null
        _state.update { it.copy(isRunning = false, particles = emptyList()) }
    }

    fun onSpriteTapped(spriteId: String) {
        if (!_state.value.isRunning) return
        val sprite = _state.value.sprites.firstOrNull { it.id == spriteId } ?: return
        val segments = extractHatScripts(sprite.blocks, BlockType.WHEN_SPRITE_TAPPED)
        segments.forEach { script ->
            val job = scope.launch(Dispatchers.Default) {
                executeBlocks(spriteId, script)
            }
            scriptJobs.add(job)
        }
    }

    fun onScreenTapped() {
        if (!_state.value.isRunning) return
        _state.value.sprites.forEach { sprite ->
            val segments = extractHatScripts(sprite.blocks, BlockType.WHEN_SCREEN_TAPPED)
            segments.forEach { script ->
                val job = scope.launch(Dispatchers.Default) {
                    executeBlocks(sprite.id, script)
                }
                scriptJobs.add(job)
            }
        }
    }

    private fun extractHatScripts(blocks: List<BlockData>, hatType: BlockType): List<List<BlockData>> {
        val result = mutableListOf<List<BlockData>>()
        var currentList: MutableList<BlockData>? = null
        for (block in blocks) {
            val type = block.blockType()
            if (type.category.name == "EVENTS") {
                if (currentList != null) {
                    result.add(currentList)
                }
                currentList = if (type == hatType) mutableListOf() else null
            } else {
                currentList?.add(block)
            }
        }
        if (currentList != null) {
            result.add(currentList)
        }
        return result
    }

    private suspend fun executeBlocks(spriteId: String, blocks: List<BlockData>) {
        var index = 0
        val loopStack = ArrayDeque<LoopFrame>()
        var safetyTicks = 0
        while (index < blocks.size && _state.value.isRunning) {
            val block = blocks[index]
            when (block.blockType()) {
                BlockType.WAIT_SECONDS -> {
                    val ms = (block.num1.coerceIn(0.01, 30.0) * 1000.0).toLong()
                    delay(ms)
                }

                BlockType.REPEAT_TIMES -> {
                    val count = block.num1.toInt().coerceIn(1, 500)
                    loopStack.addLast(LoopFrame(startIndex = index + 1, remaining = count - 1, forever = false))
                }

                BlockType.FOREVER_START -> {
                    loopStack.addLast(LoopFrame(startIndex = index + 1, remaining = 0, forever = true))
                }

                BlockType.END_BLOCK -> {
                    val top = loopStack.lastOrNull()
                    if (top != null) {
                        if (top.forever) {
                            index = top.startIndex
                            delay(16L)
                            continue
                        } else if (top.remaining > 0) {
                            top.remaining -= 1
                            index = top.startIndex
                            delay(16L)
                            continue
                        } else {
                            loopStack.removeLast()
                        }
                    }
                }

                BlockType.MOVE_STEPS -> {
                    val dist = block.num1.toFloat()
                    updateSprite(spriteId) { s ->
                        val rad = s.rotationDeg * PI / 180.0
                        val nx = s.x + (dist * cos(rad)).toFloat()
                        val ny = s.y + (dist * sin(rad)).toFloat()
                        s.copy(x = nx, y = ny)
                    }
                }

                BlockType.CHANGE_XY -> {
                    val dx = block.num1.toFloat()
                    val dy = block.num2.toFloat()
                    updateSprite(spriteId) { s -> s.copy(x = s.x + dx, y = s.y + dy) }
                }

                BlockType.SET_POSITION -> {
                    val nx = block.num1.toFloat().coerceIn(-100f, 100f)
                    val ny = block.num2.toFloat().coerceIn(-100f, 100f)
                    updateSprite(spriteId) { s -> s.copy(x = nx, y = ny) }
                }

                BlockType.TURN_DEGREES -> {
                    val deg = block.num1.toFloat()
                    updateSprite(spriteId) { s -> s.copy(rotationDeg = (s.rotationDeg + deg) % 360f) }
                }

                BlockType.BOUNCE_ON_EDGE -> {
                    updateSprite(spriteId) { s ->
                        var nx = s.x
                        var ny = s.y
                        var rot = s.rotationDeg
                        if (nx > 85f) {
                            nx = 85f
                            rot = 180f - rot
                        } else if (nx < -85f) {
                            nx = -85f
                            rot = 180f - rot
                        }
                        if (ny > 85f) {
                            ny = 85f
                            rot = -rot
                        } else if (ny < -85f) {
                            ny = -85f
                            rot = -rot
                        }
                        s.copy(x = nx, y = ny, rotationDeg = rot)
                    }
                }

                BlockType.SAY_TEXT -> {
                    val text = block.textValue.take(40).ifBlank { "Hi!" }
                    val expires = System.currentTimeMillis() + 2200L
                    updateSprite(spriteId) { s -> s.copy(speechText = text, speechExpiresAtMs = expires) }
                }

                BlockType.CHANGE_SIZE -> {
                    val delta = block.num1.toFloat()
                    updateSprite(spriteId) { s ->
                        s.copy(sizePercent = (s.sizePercent + delta).coerceIn(25f, 250f))
                    }
                }

                BlockType.SET_SIZE -> {
                    val target = block.num1.toFloat().coerceIn(25f, 250f)
                    updateSprite(spriteId) { s -> s.copy(sizePercent = target) }
                }

                BlockType.SHOW_SPRITE -> {
                    updateSprite(spriteId) { s -> s.copy(visible = true) }
                }

                BlockType.HIDE_SPRITE -> {
                    updateSprite(spriteId) { s -> s.copy(visible = false) }
                }

                BlockType.PLAY_BEEP -> {
                    val pitch = block.num1.toInt().coerceIn(20, 110)
                    scope.launch(Dispatchers.IO) {
                        playSynthBeep(pitch)
                    }
                }

                BlockType.BURST_PARTICLES -> {
                    val target = _state.value.sprites.firstOrNull { it.id == spriteId }
                    if (target != null) {
                        val spawned = List(14) {
                            val angle = Random.nextFloat() * (2f * PI.toFloat())
                            val speed = 1.2f + Random.nextFloat() * 2.8f
                            val palette = listOf(0xFF38BDF8L, 0xFFFACC15L, 0xFFEC4899L, 0xFF34D399L, target.colorHex)
                            RuntimeParticle(
                                id = nextParticleId++,
                                x = target.x,
                                y = target.y,
                                vx = cos(angle) * speed,
                                vy = sin(angle) * speed,
                                colorHex = palette.random(),
                                life = 1.0f
                            )
                        }
                        _state.update { it.copy(particles = (it.particles + spawned).takeLast(90)) }
                    }
                }

                BlockType.CHANGE_SCORE -> {
                    val delta = block.num1.toInt()
                    _state.update { it.copy(score = it.score + delta) }
                }

                BlockType.SET_SCORE -> {
                    val value = block.num1.toInt()
                    _state.update { it.copy(score = value) }
                }

                else -> Unit
            }

            index++
            safetyTicks++
            if (safetyTicks % 20 == 0) delay(1L)
        }
    }

    private fun updateSprite(spriteId: String, transform: (RuntimeSprite) -> RuntimeSprite) {
        _state.update { current ->
            current.copy(
                sprites = current.sprites.map { if (it.id == spriteId) transform(it) else it }
            )
        }
    }

    private fun playSynthBeep(midiPitch: Int) {
        try {
            val sampleRate = 22050
            val durationSamples = (sampleRate * 0.11).toInt()
            val freq = 440.0 * Math.pow(2.0, (midiPitch - 69) / 12.0)
            val samples = ShortArray(durationSamples)
            for (i in 0 until durationSamples) {
                val env = 1.0 - (i.toDouble() / durationSamples)
                val valDouble = sin(2.0 * PI * i * freq / sampleRate) * env * 0.35
                samples[i] = (valDouble * Short.MAX_VALUE).toInt().toShort()
            }
            val track = AudioTrack.Builder()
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
            Thread.sleep(130)
            track.stop()
            track.release()
        } catch (_: Exception) {
            // Audio device unavailable in headless tests
        }
    }

    private data class LoopFrame(
        val startIndex: Int,
        var remaining: Int,
        val forever: Boolean
    )

    private fun SpriteData.toRuntime(): RuntimeSprite = RuntimeSprite(
        id = id,
        name = name,
        shape = spriteShape(),
        colorHex = colorHex,
        x = x.toFloat(),
        y = y.toFloat(),
        sizePercent = sizePercent.toFloat(),
        rotationDeg = rotationDeg.toFloat(),
        visible = visible,
        blocks = blocks
    )
}

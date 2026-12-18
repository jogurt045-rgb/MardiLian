package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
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
    val imageUri: String = "",
    val vx: Float = 0f,
    val vy: Float = 0f,
    val gravity: Float = 0f,
    val friction: Float = 0.96f,
    val initialX: Float = x,
    val initialY: Float = y,
    val initialSizePercent: Float = sizePercent,
    val initialRotationDeg: Float = rotationDeg,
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

data class RuntimeJoystick(
    val id: String,
    val targetSpriteId: String,
    val label: String,
    val speed: Float,
    val rotateWithStick: Boolean
)

data class RuntimeButton(
    val id: String,
    val ownerSpriteId: String,
    val label: String,
    val posX: Float,
    val posY: Float,
    val colorHex: Long = 0xFF6B4E9DL
)

data class StageState(
    val sprites: List<RuntimeSprite> = emptyList(),
    val particles: List<RuntimeParticle> = emptyList(),
    val joysticks: List<RuntimeJoystick> = emptyList(),
    val buttons: List<RuntimeButton> = emptyList(),
    val score: Int = 0,
    val shakeIntensity: Float = 0f,
    val isRunning: Boolean = false,
    val stageColorHex: Long = 0xFF1A1230
)

class GameRuntime(private val scope: CoroutineScope) {
    private val _state = MutableStateFlow(StageState())
    val state: StateFlow<StageState> = _state.asStateFlow()

    private val scriptJobs = mutableListOf<Job>()
    private var physicsJob: Job? = null
    private var nextParticleId = 1L
    private var lastJoystickAxisX = 0f
    private var lastJoystickAxisY = 0f
    private var lastJoyMoveEventAt = 0L
    private val joystickVectors = mutableMapOf<String, Pair<Float, Float>>()

    fun loadProject(project: ProjectData) {
        stop()
        val initialSprites = project.sprites.map { it.toRuntime() }
        _state.value = StageState(
            sprites = initialSprites,
            particles = emptyList(),
            joysticks = emptyList(),
            buttons = emptyList(),
            score = 0,
            shakeIntensity = 0f,
            isRunning = false,
            stageColorHex = project.stageColorHex
        )
    }

    fun start(project: ProjectData) {
        loadProject(project)
        joystickVectors.clear()
        _state.update { it.copy(isRunning = true) }

        physicsJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                val now = System.currentTimeMillis()
                _state.update { current ->
                    val updatedSprites = current.sprites.map { s ->
                        var nx = s.x
                        var ny = s.y
                        var nvx = s.vx
                        var nvy = s.vy + s.gravity
                        var nrot = s.rotationDeg

                        // Apply active joystick steering if registered for this sprite
                        val joy = current.joysticks.firstOrNull { it.targetSpriteId == s.id }
                        val vec = joystickVectors[s.id]
                        if (joy != null && vec != null && (vec.first != 0f || vec.second != 0f)) {
                            val step = joy.speed * 0.45f
                            nx = (nx + vec.first * step).coerceIn(-94f, 94f)
                            ny = (ny + vec.second * step).coerceIn(-94f, 94f)
                            if (joy.rotateWithStick && hypot(vec.first, vec.second) > 0.12f) {
                                nrot = Math.toDegrees(atan2(-vec.second.toDouble(), vec.first.toDouble())).toFloat()
                            }
                        }

                        if (nvx != 0f || nvy != 0f || s.gravity != 0f) {
                            nx = (nx + nvx).coerceIn(-94f, 94f)
                            ny += nvy
                            if (ny < -88f && s.gravity < 0f) {
                                ny = -88f
                                nvy = 0f
                            } else if (ny > 94f) {
                                ny = 94f
                                nvy = 0f
                            }
                            nvx *= s.friction
                            nvy *= s.friction
                            if (kotlin.math.abs(nvx) < 0.02f) nvx = 0f
                            if (kotlin.math.abs(nvy) < 0.02f && s.gravity == 0f) nvy = 0f
                        }

                        val nextSpeech = if (s.speechText != null && now > s.speechExpiresAtMs) null else s.speechText
                        s.copy(
                            x = nx,
                            y = ny,
                            vx = nvx,
                            vy = nvy,
                            rotationDeg = nrot,
                            speechText = nextSpeech
                        )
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
                    val nextShake = (current.shakeIntensity * 0.85f).let { if (it < 0.25f) 0f else it }
                    current.copy(
                        sprites = updatedSprites,
                        particles = updatedParticles,
                        shakeIntensity = nextShake
                    )
                }
                delay(16L)
            }
        }

        // Execute WHEN_SCENE_STARTS AND any standalone top-level control blocks placed before hats
        _state.value.sprites.forEach { sprite ->
            val topLevel = extractTopLevelStandaloneBlocks(sprite.blocks)
            if (topLevel.isNotEmpty()) {
                val job = scope.launch(Dispatchers.Default) {
                    executeBlocks(sprite.id, topLevel)
                }
                scriptJobs.add(job)
            }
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
        joystickVectors.clear()
        _state.update {
            it.copy(
                isRunning = false,
                particles = emptyList(),
                joysticks = emptyList(),
                buttons = emptyList(),
                shakeIntensity = 0f
            )
        }
    }

    fun onJoystickInput(targetSpriteId: String, dxNorm: Float, dyNorm: Float) {
        if (!_state.value.isRunning) return
        val cx = dxNorm.coerceIn(-1f, 1f)
        val cy = dyNorm.coerceIn(-1f, 1f)
        lastJoystickAxisX = cx
        lastJoystickAxisY = cy
        if (cx == 0f && cy == 0f) {
            joystickVectors.remove(targetSpriteId)
            return
        }
        joystickVectors[targetSpriteId] = cx to cy

        val now = System.currentTimeMillis()
        if (now - lastJoyMoveEventAt > 180L) {
            lastJoyMoveEventAt = now
            val sprite = _state.value.sprites.firstOrNull { it.id == targetSpriteId } ?: return
            val segments = extractHatScripts(sprite.blocks, BlockType.WHEN_JOYSTICK_MOVED)
            segments.forEach { script ->
                val job = scope.launch(Dispatchers.Default) {
                    executeBlocks(targetSpriteId, script)
                }
                scriptJobs.add(job)
            }
        }
    }

    fun onVirtualButtonPressed(label: String) {
        if (!_state.value.isRunning) return
        val normalized = label.trim()
        var matchedAny = false
        _state.value.sprites.forEach { sprite ->
            val segments = extractButtonHatScripts(sprite.blocks, normalized)
            if (segments.isNotEmpty()) {
                matchedAny = true
                segments.forEach { script ->
                    val job = scope.launch(Dispatchers.Default) {
                        executeBlocks(sprite.id, script)
                    }
                    scriptJobs.add(job)
                }
            }
        }
        if (!matchedAny) {
            // Fallback: trigger tap on owner sprite of that button
            val ownerId = _state.value.buttons.firstOrNull {
                it.label.equals(normalized, ignoreCase = true)
            }?.ownerSpriteId
            if (ownerId != null) {
                onSpriteTapped(ownerId)
            }
        }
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

    private fun extractTopLevelStandaloneBlocks(blocks: List<BlockData>): List<BlockData> {
        val result = mutableListOf<BlockData>()
        for (block in blocks) {
            if (block.blockType().isHatEvent) break
            result.add(block)
        }
        return result
    }

    private fun extractHatScripts(blocks: List<BlockData>, hatType: BlockType): List<List<BlockData>> {
        val result = mutableListOf<List<BlockData>>()
        var currentList: MutableList<BlockData>? = null
        for (block in blocks) {
            val type = block.blockType()
            if (type.isHatEvent) {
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

    private fun extractButtonHatScripts(blocks: List<BlockData>, buttonLabel: String): List<List<BlockData>> {
        val result = mutableListOf<List<BlockData>>()
        var currentList: MutableList<BlockData>? = null
        for (block in blocks) {
            val type = block.blockType()
            if (type.isHatEvent) {
                if (currentList != null) {
                    result.add(currentList)
                }
                currentList = if (
                    type == BlockType.WHEN_BUTTON_TAPPED &&
                    (block.textValue.isBlank() || block.textValue.trim().equals(buttonLabel, ignoreCase = true))
                ) {
                    mutableListOf()
                } else {
                    null
                }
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

                BlockType.SHOW_SPRITE -> updateSprite(spriteId) { it.copy(visible = true) }
                BlockType.HIDE_SPRITE -> updateSprite(spriteId) { it.copy(visible = false) }

                BlockType.PLAY_BEEP -> {
                    val pitch = block.num1.toInt().coerceIn(20, 110)
                    scope.launch(Dispatchers.IO) { playSynthBeep(pitch) }
                }

                BlockType.BURST_PARTICLES -> spawnParticles(spriteId)

                BlockType.CHANGE_SCORE -> {
                    val delta = block.num1.toInt()
                    _state.update { it.copy(score = it.score + delta) }
                }

                BlockType.SET_SCORE -> {
                    val value = block.num1.toInt()
                    _state.update { it.copy(score = value) }
                }

                // Physics blocks
                BlockType.SET_VELOCITY -> {
                    val vx = block.num1.toFloat().coerceIn(-30f, 30f)
                    val vy = block.num2.toFloat().coerceIn(-30f, 30f)
                    updateSprite(spriteId) { it.copy(vx = vx, vy = vy) }
                }

                BlockType.APPLY_IMPULSE -> {
                    val ix = block.num1.toFloat().coerceIn(-30f, 30f)
                    val iy = block.num2.toFloat().coerceIn(-30f, 30f)
                    updateSprite(spriteId) { it.copy(vx = it.vx + ix, vy = it.vy + iy) }
                }

                BlockType.SET_GRAVITY -> {
                    val g = block.num1.toFloat().coerceIn(-3f, 3f)
                    updateSprite(spriteId) { it.copy(gravity = g) }
                }

                BlockType.SET_FRICTION -> {
                    val f = block.num1.toFloat().coerceIn(0.6f, 1.0f)
                    updateSprite(spriteId) { it.copy(friction = f) }
                }

                BlockType.STOP_VELOCITY -> updateSprite(spriteId) { it.copy(vx = 0f, vy = 0f) }

                // Sensor blocks
                BlockType.CLAMP_TO_STAGE -> {
                    val margin = block.num1.toFloat().coerceIn(20f, 95f)
                    updateSprite(spriteId) {
                        it.copy(x = it.x.coerceIn(-margin, margin), y = it.y.coerceIn(-margin, margin))
                    }
                }

                BlockType.RANDOM_POSITION -> {
                    val range = block.num1.toFloat().coerceIn(5f, 90f)
                    val rx = (Random.nextFloat() * 2f - 1f) * range
                    val ry = (Random.nextFloat() * 2f - 1f) * range
                    updateSprite(spriteId) { it.copy(x = rx, y = ry) }
                }

                BlockType.POINT_TO_CENTER -> {
                    updateSprite(spriteId) { s ->
                        val deg = Math.toDegrees(atan2(-s.y.toDouble(), -s.x.toDouble())).toFloat()
                        s.copy(rotationDeg = deg)
                    }
                }

                BlockType.CHECK_SCORE_GOAL -> {
                    val goal = block.num1.toInt()
                    val bonus = block.num2.toInt()
                    if (_state.value.score >= goal) {
                        val msg = block.textValue.ifBlank { "Goal!" }
                        val expires = System.currentTimeMillis() + 2000L
                        _state.update { it.copy(score = it.score + bonus) }
                        updateSprite(spriteId) { it.copy(speechText = msg, speechExpiresAtMs = expires) }
                    }
                }

                // Logic & Math blocks
                BlockType.MULTIPLY_SCORE -> {
                    val factor = block.num1
                    _state.update { it.copy(score = (it.score * factor).toInt()) }
                }

                BlockType.ADD_RANDOM_SCORE -> {
                    val lo = minOf(block.num1.toInt(), block.num2.toInt())
                    val hi = maxOf(block.num1.toInt(), block.num2.toInt())
                    val add = if (lo == hi) lo else Random.nextInt(lo, hi + 1)
                    _state.update { it.copy(score = it.score + add) }
                }

                BlockType.FLIP_DIRECTION -> {
                    updateSprite(spriteId) { it.copy(rotationDeg = (it.rotationDeg + 180f) % 360f) }
                }

                BlockType.PULSE_SCALE -> {
                    val boost = block.num1.toFloat()
                    updateSprite(spriteId) { it.copy(sizePercent = (it.sizePercent + boost).coerceIn(25f, 250f)) }
                    delay(120L)
                    updateSprite(spriteId) { it.copy(sizePercent = (it.sizePercent - boost).coerceIn(25f, 250f)) }
                }

                // Scene & Camera blocks
                BlockType.SET_STAGE_COLOR -> {
                    val hue = ((block.num1.toFloat() % 360f) + 360f) % 360f
                    val colorInt = Color.hsl(hue, 0.55f, 0.16f).toArgb().toLong() and 0xFFFFFFFFL
                    _state.update { it.copy(stageColorHex = colorInt) }
                }

                BlockType.SCREEN_SHAKE -> {
                    val strength = block.num1.toFloat().coerceIn(1f, 32f)
                    _state.update { it.copy(shakeIntensity = strength) }
                }

                BlockType.RESET_SPRITE -> {
                    updateSprite(spriteId) {
                        it.copy(
                            x = it.initialX,
                            y = it.initialY,
                            sizePercent = it.initialSizePercent,
                            rotationDeg = it.initialRotationDeg,
                            vx = 0f,
                            vy = 0f
                        )
                    }
                }

                BlockType.BROADCAST_SIGNAL -> {
                    val sig = block.textValue.trim().ifBlank { "go" }
                    val expires = System.currentTimeMillis() + 1400L
                    updateSprite(spriteId) { it.copy(speechText = "⚡$sig", speechExpiresAtMs = expires) }
                }

                // Joystick blocks
                BlockType.ADD_JOYSTICK -> {
                    val label = block.textValue.trim().ifBlank { "Move" }
                    val speed = block.num1.toFloat().coerceIn(0.8f, 15f)
                    val rotate = block.num2 >= 0.5
                    val joy = RuntimeJoystick(
                        id = "joy_$spriteId",
                        targetSpriteId = spriteId,
                        label = label,
                        speed = speed,
                        rotateWithStick = rotate
                    )
                    _state.update { st ->
                        val others = st.joysticks.filterNot { it.targetSpriteId == spriteId }
                        st.copy(joysticks = others + joy)
                    }
                }

                BlockType.JOYSTICK_DASH -> {
                    val dash = block.num1.toFloat().coerceIn(2f, 40f)
                    val dx = if (lastJoystickAxisX != 0f || lastJoystickAxisY != 0f) lastJoystickAxisX * dash else 0f
                    val dy = if (lastJoystickAxisX != 0f || lastJoystickAxisY != 0f) lastJoystickAxisY * dash else 0f
                    updateSprite(spriteId) { s ->
                        if (dx != 0f || dy != 0f) {
                            s.copy(
                                x = (s.x + dx).coerceIn(-94f, 94f),
                                y = (s.y + dy).coerceIn(-94f, 94f)
                            )
                        } else {
                            val rad = s.rotationDeg * PI / 180.0
                            s.copy(
                                x = (s.x + (dash * cos(rad)).toFloat()).coerceIn(-94f, 94f),
                                y = (s.y + (dash * sin(rad)).toFloat()).coerceIn(-94f, 94f)
                            )
                        }
                    }
                }

                BlockType.REMOVE_JOYSTICK -> {
                    joystickVectors.remove(spriteId)
                    _state.update { st ->
                        st.copy(joysticks = st.joysticks.filterNot { it.targetSpriteId == spriteId })
                    }
                }

                // Buttons blocks
                BlockType.ADD_BUTTON -> {
                    val label = block.textValue.trim().ifBlank { "BTN" }.take(12)
                    val btn = RuntimeButton(
                        id = "btn_${spriteId}_${label.lowercase()}",
                        ownerSpriteId = spriteId,
                        label = label,
                        posX = block.num1.toFloat().coerceIn(-90f, 90f),
                        posY = block.num2.toFloat().coerceIn(-90f, 90f)
                    )
                    _state.update { st ->
                        val others = st.buttons.filterNot { it.label.equals(label, ignoreCase = true) }
                        st.copy(buttons = others + btn)
                    }
                }

                BlockType.SET_BUTTON_STYLE -> {
                    val label = block.textValue.trim().ifBlank { "BTN" }
                    val hue = ((block.num1.toFloat() % 360f) + 360f) % 360f
                    val colorInt = Color.hsl(hue, 0.72f, 0.45f).toArgb().toLong() and 0xFFFFFFFFL
                    _state.update { st ->
                        st.copy(
                            buttons = st.buttons.map {
                                if (it.label.equals(label, ignoreCase = true)) it.copy(colorHex = colorInt) else it
                            }
                        )
                    }
                }

                BlockType.REMOVE_BUTTON -> {
                    val label = block.textValue.trim()
                    _state.update { st ->
                        st.copy(buttons = st.buttons.filterNot { it.label.equals(label, ignoreCase = true) })
                    }
                }

                else -> Unit
            }

            index++
            safetyTicks++
            if (safetyTicks % 20 == 0) delay(1L)
        }
    }

    private fun spawnParticles(spriteId: String) {
        val target = _state.value.sprites.firstOrNull { it.id == spriteId } ?: return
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
        imageUri = imageUri,
        blocks = blocks
    )
}

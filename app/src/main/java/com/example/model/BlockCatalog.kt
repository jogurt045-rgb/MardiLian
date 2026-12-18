package com.example.model

import java.util.UUID

data class BlockPreset(
    val id: String,
    val category: BlockCategory,
    val title: String,
    val subtitle: String,
    val blockType: BlockType,
    val num1: Double = blockType.defaultNum1,
    val num2: Double = blockType.defaultNum2,
    val textValue: String = blockType.defaultText
) {
    fun toBlockData(): BlockData = BlockData(
        id = UUID.randomUUID().toString().take(8),
        type = blockType.name,
        num1 = num1,
        num2 = num2,
        textValue = textValue
    )
}

object BlockCatalog {

    val allPresets: List<BlockPreset> by lazy {
        buildList {
            addAll(buildEventsPresets())
            addAll(buildControlPresets())
            addAll(buildMotionPresets())
            addAll(buildLooksPresets())
            addAll(buildSoundPresets())
            addAll(buildVariablesPresets())
            addAll(buildPhysicsPresets())
            addAll(buildSensorsPresets())
            addAll(buildLogicPresets())
            addAll(buildScenePresets())
            addAll(buildJoystickPresets())
            addAll(buildButtonsPresets())
        }
    }

    val byCategory: Map<BlockCategory, List<BlockPreset>> by lazy {
        allPresets.groupBy { it.category }
    }

    fun presetsFor(category: BlockCategory): List<BlockPreset> =
        byCategory[category].orEmpty()

    private fun buildEventsPresets(): List<BlockPreset> = buildList {
        add(BlockPreset("ev_start", BlockCategory.EVENTS, "When Scene Starts", "Запускает скрипт при старте", BlockType.WHEN_SCENE_STARTS))
        add(BlockPreset("ev_sprite_tap", BlockCategory.EVENTS, "When Sprite Tapped", "При нажатии на спрайт", BlockType.WHEN_SPRITE_TAPPED))
        add(BlockPreset("ev_screen_tap", BlockCategory.EVENTS, "When Screen Tapped", "При нажатии в любое место", BlockType.WHEN_SCREEN_TAPPED))
        add(BlockPreset("ev_joy_move", BlockCategory.EVENTS, "When Joystick Moved", "При движении джойстика", BlockType.WHEN_JOYSTICK_MOVED))
        val buttonNames = listOf(
            "JUMP", "FIRE", "SHOOT", "DASH", "BOOST", "SHIELD", "ATTACK", "KICK", "CAST", "BOMB",
            "LEFT", "RIGHT", "UP", "DOWN", "ACTION", "USE", "OPEN", "GRAB", "THROW", "FLY",
            "DIVE", "TURBO", "BRAKE", "HORN", "HEAL", "MAGIC", "LASER", "SWING", "SPIN", "DROP",
            "WARP", "FLASH", "FREEZE", "GROW", "SHRINK", "PAUSE", "PLAY", "RETRY", "WIN", "NEXT",
            "A", "B", "X", "Y", "L1", "R1", "UP_BTN", "DOWN_BTN", "START", "SELECT",
            "PING", "BLINK", "SMASH", "CHARGE", "SLIDE", "CROUCH", "CLIMB", "GLIDE", "PARRY", "DODGE",
            "AIM", "RELOAD", "ZOOM", "SCAN", "BUILD", "MINE", "CRAFT", "EAT", "DRINK", "SLEEP",
            "SPAWN", "CLONE", "CLEAR", "SWAP", "LOCK", "UNLOCK", "SAVE", "LOAD", "MUTE", "SFX",
            "WAVE", "DANCE", "ROAR", "CHEER", "SPARK", "NOVA"
        )
        buttonNames.forEachIndexed { idx, label ->
            add(
                BlockPreset(
                    id = "ev_btn_${idx}_$label",
                    category = BlockCategory.EVENTS,
                    title = "When Button [$label] Tapped",
                    subtitle = "Срабатывает при нажатии кнопки $label",
                    blockType = BlockType.WHEN_BUTTON_TAPPED,
                    textValue = label
                )
            )
        }
    }

    private fun buildControlPresets(): List<BlockPreset> = buildList {
        add(BlockPreset("ctrl_forever", BlockCategory.CONTROL, "Forever loop", "Бесконечный цикл", BlockType.FOREVER_START))
        add(BlockPreset("ctrl_end", BlockCategory.CONTROL, "End loop", "Конец цикла Repeat / Forever", BlockType.END_BLOCK))
        val waits = listOf(
            0.01, 0.02, 0.03, 0.05, 0.08, 0.1, 0.15, 0.2, 0.25, 0.3, 0.4, 0.5, 0.6, 0.75, 0.8,
            1.0, 1.2, 1.5, 2.0, 2.5, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0, 10.0, 12.0, 15.0, 20.0, 30.0
        )
        waits.forEachIndexed { i, sec ->
            add(BlockPreset("ctrl_wait_$i", BlockCategory.CONTROL, "Wait $sec sec", "Пауза $sec сек.", BlockType.WAIT_SECONDS, num1 = sec))
        }
        val repeats = (2..60).toList()
        repeats.forEach { count ->
            add(BlockPreset("ctrl_rep_$count", BlockCategory.CONTROL, "Repeat $count times", "Повторить блок $count раз", BlockType.REPEAT_TIMES, num1 = count.toDouble()))
        }
    }

    private fun buildMotionPresets(): List<BlockPreset> = buildList {
        add(BlockPreset("mot_bounce", BlockCategory.MOTION, "If on edge, bounce", "Отскок от краёв сцены", BlockType.BOUNCE_ON_EDGE))
        val steps = listOf(-25.0, -15.0, -10.0, -5.0, -2.0, 1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 8.0, 10.0, 12.0, 15.0, 18.0, 20.0, 25.0, 30.0, 40.0, 50.0)
        steps.forEachIndexed { i, s ->
            add(BlockPreset("mot_step_$i", BlockCategory.MOTION, "Move $s steps", "Шаг по направлению ($s)", BlockType.MOVE_STEPS, num1 = s))
        }
        val angles = listOf(-180.0, -135.0, -90.0, -45.0, -30.0, -15.0, -10.0, -5.0, -2.0, 2.0, 3.0, 5.0, 10.0, 15.0, 25.0, 30.0, 45.0, 60.0, 90.0, 120.0, 180.0)
        angles.forEachIndexed { i, deg ->
            add(BlockPreset("mot_turn_$i", BlockCategory.MOTION, "Turn $deg°", "Поворот спрайта на $deg°", BlockType.TURN_DEGREES, num1 = deg))
        }
        val xyDeltas = listOf(
            -20 to 0, -10 to 0, -5 to 0, 5 to 0, 10 to 0, 20 to 0,
            0 to -20, 0 to -10, 0 to -5, 0 to 5, 0 to 10, 0 to 20,
            10 to 10, -10 to 10, 10 to -10, -10 to -10, 15 to 5, -15 to 5, 5 to 15, -5 to 15,
            25 to 0, 0 to 25, -25 to 0, 0 to -25, 3 to 3
        )
        xyDeltas.forEachIndexed { i, (dx, dy) ->
            add(BlockPreset("mot_dxy_$i", BlockCategory.MOTION, "Shift X:$dx Y:$dy", "Сдвинуть на ($dx, $dy)", BlockType.CHANGE_XY, num1 = dx.toDouble(), num2 = dy.toDouble()))
        }
        val setPositions = listOf(
            0 to 0, -70 to 0, 70 to 0, 0 to 70, 0 to -70,
            -70 to 70, 70 to 70, -70 to -70, 70 to -70,
            -45 to 45, 45 to 45, -45 to -45, 45 to -45,
            -30 to 0, 30 to 0, 0 to 30, 0 to -30,
            -80 to -80, 80 to -80, -80 to 80, 80 to 80,
            -55 to 20, 55 to 20, -20 to -55, 20 to 55
        )
        setPositions.forEachIndexed { i, (px, py) ->
            add(BlockPreset("mot_pos_$i", BlockCategory.MOTION, "Go to ($px, $py)", "Установить позицию ($px, $py)", BlockType.SET_POSITION, num1 = px.toDouble(), num2 = py.toDouble()))
        }
    }

    private fun buildLooksPresets(): List<BlockPreset> = buildList {
        add(BlockPreset("look_show", BlockCategory.LOOKS, "Show sprite", "Показать спрайт", BlockType.SHOW_SPRITE))
        add(BlockPreset("look_hide", BlockCategory.LOOKS, "Hide sprite", "Скрыть спрайт", BlockType.HIDE_SPRITE))
        val phrases = listOf(
            "Hello!", "Go!", "Jump!", "Boost!", "Win!", "Combo!", "+10!", "+50!", "+100!",
            "Level Up!", "Watch out!", "Nice!", "Cool!", "Power!", "Turbo!", "Shield On!",
            "Ready!", "Catch me!", "Super!", "Mega!", "Ultra!", "Boss!", "Victory!",
            "Ouch!", "Dash!", "Laser!", "Boom!", "Orbit!", "Star!", "GG!",
            "Привет!", "Погнали!", "Прыжок!", "Победа!", "Бонус!", "Комбо!", "Супер!", "Ура!",
            "Быстрее!", "Ой!", "Финиш!", "Старт!"
        )
        phrases.forEachIndexed { i, msg ->
            add(BlockPreset("look_say_$i", BlockCategory.LOOKS, "Say \"$msg\"", "Показать облачко текста", BlockType.SAY_TEXT, textValue = msg))
        }
        val sizeDeltas = listOf(-40, -25, -15, -10, -5, 5, 10, 15, 20, 25, 35, 50)
        sizeDeltas.forEachIndexed { i, d ->
            add(BlockPreset("look_dsize_$i", BlockCategory.LOOKS, "Change size $d%", "Изменить масштаб на $d%", BlockType.CHANGE_SIZE, num1 = d.toDouble()))
        }
        val sizes = (30..240 step 6).toList()
        sizes.forEach { s ->
            add(BlockPreset("look_setsize_$s", BlockCategory.LOOKS, "Set size $s%", "Задать размер $s%", BlockType.SET_SIZE, num1 = s.toDouble()))
        }
    }

    private fun buildSoundPresets(): List<BlockPreset> = buildList {
        add(BlockPreset("snd_burst", BlockCategory.SOUND, "Burst particles", "Взрыв частиц от спрайта", BlockType.BURST_PARTICLES))
        val noteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
        for (midi in 24..112) {
            val octave = (midi / 12) - 1
            val note = noteNames[midi % 12]
            add(
                BlockPreset(
                    id = "snd_note_$midi",
                    category = BlockCategory.SOUND,
                    title = "Play Note $note$octave ($midi)",
                    subtitle = "Синтезаторная нота MIDI $midi",
                    blockType = BlockType.PLAY_BEEP,
                    num1 = midi.toDouble()
                )
            )
        }
    }

    private fun buildVariablesPresets(): List<BlockPreset> = buildList {
        val deltas = (-35..55).filter { it != 0 }
        deltas.forEachIndexed { i, d ->
            val sign = if (d > 0) "+$d" else "$d"
            add(BlockPreset("var_add_$i", BlockCategory.VARIABLES, "Score $sign", "Изменить очки на $sign", BlockType.CHANGE_SCORE, num1 = d.toDouble()))
        }
        val targets = listOf(0, 1, 5, 10, 25, 50, 100, 250, 500, 1000)
        targets.forEach { v ->
            add(BlockPreset("var_set_$v", BlockCategory.VARIABLES, "Set Score = $v", "Сбросить/установить счёт = $v", BlockType.SET_SCORE, num1 = v.toDouble()))
        }
    }

    private fun buildPhysicsPresets(): List<BlockPreset> = buildList {
        add(BlockPreset("phy_stop", BlockCategory.PHYSICS, "Freeze velocity", "Остановить физическую скорость", BlockType.STOP_VELOCITY))
        val gravities = listOf(0.0, -0.05, -0.1, -0.15, -0.2, -0.25, -0.35, -0.45, -0.6, -0.8, -1.0, -1.4, 0.15, 0.35, 0.6)
        gravities.forEachIndexed { i, g ->
            add(BlockPreset("phy_grav_$i", BlockCategory.PHYSICS, "Gravity = $g", "Установить гравитацию $g", BlockType.SET_GRAVITY, num1 = g))
        }
        val impulses = listOf(
            0 to 3, 0 to 5, 0 to 7, 0 to 9, 0 to 12, 0 to 15, 0 to -5, 0 to -10,
            4 to 6, -4 to 6, 6 to 8, -6 to 8, 8 to 4, -8 to 4, 10 to 0, -10 to 0,
            12 to 6, -12 to 6, 3 to 10, -3 to 10
        )
        impulses.forEachIndexed { i, (ix, iy) ->
            add(BlockPreset("phy_imp_$i", BlockCategory.PHYSICS, "Impulse ($ix, $iy)", "Толчок / прыжок ($ix, $iy)", BlockType.APPLY_IMPULSE, num1 = ix.toDouble(), num2 = iy.toDouble()))
        }
        val velocities = listOf(
            0 to 0, 1 to 0, 2 to 0, 4 to 0, 6 to 0, -2 to 0, -4 to 0, -6 to 0,
            0 to 2, 0 to 4, 0 to 6, 0 to -2, 0 to -4, 0 to -6,
            2 to 2, -2 to 2, 3 to -3, -3 to -3, 4 to 3, -4 to 3,
            5 to 2, -5 to 2, 2 to 5, -2 to 5, 3 to 6, -3 to 6, 7 to 0, -7 to 0, 0 to 8, 0 to -8
        )
        velocities.forEachIndexed { i, (vx, vy) ->
            add(BlockPreset("phy_vel_$i", BlockCategory.PHYSICS, "Velocity ($vx, $vy)", "Скорость движения ($vx, $vy)", BlockType.SET_VELOCITY, num1 = vx.toDouble(), num2 = vy.toDouble()))
        }
        val dampings = listOf(0.70, 0.75, 0.80, 0.85, 0.88, 0.90, 0.92, 0.94, 0.96, 0.98, 0.99, 1.00)
        dampings.forEachIndexed { i, d ->
            add(BlockPreset("phy_damp_$i", BlockCategory.PHYSICS, "Friction / Damping $d", "Затухание скорости $d", BlockType.SET_FRICTION, num1 = d))
        }
        // Extra horizontal dash & bounce velocities
        for (speed in 1..12) {
            add(BlockPreset("phy_launch_r_$speed", BlockCategory.PHYSICS, "Launch Right +$speed", "Бросок вправо со скоростью $speed", BlockType.SET_VELOCITY, num1 = speed.toDouble(), num2 = 3.0))
        }
    }

    private fun buildSensorsPresets(): List<BlockPreset> = buildList {
        add(BlockPreset("sen_center", BlockCategory.SENSORS, "Point toward center", "Развернуть к центру сцены", BlockType.POINT_TO_CENTER))
        val margins = (30..95 step 5).toList()
        margins.forEach { m ->
            add(BlockPreset("sen_clamp_$m", BlockCategory.SENSORS, "Keep inside ±$m", "Ограничить сцену рамкой $m", BlockType.CLAMP_TO_STAGE, num1 = m.toDouble()))
        }
        val ranges = (20..90 step 5).toList()
        ranges.forEach { r ->
            add(BlockPreset("sen_rand_$r", BlockCategory.SENSORS, "Random pos ±$r", "Случайная позиция в радиусе $r", BlockType.RANDOM_POSITION, num1 = r.toDouble()))
        }
        val goals = (5..300 step 5).toList()
        goals.forEach { g ->
            add(
                BlockPreset(
                    id = "sen_goal_$g",
                    category = BlockCategory.SENSORS,
                    title = "If Score >= $g (+${(g / 5).coerceAtLeast(1)})",
                    subtitle = "Проверка цели: $g очков",
                    blockType = BlockType.CHECK_SCORE_GOAL,
                    num1 = g.toDouble(),
                    num2 = (g / 5).coerceAtLeast(1).toDouble(),
                    textValue = "Goal $g!"
                )
            )
        }
    }

    private fun buildLogicPresets(): List<BlockPreset> = buildList {
        add(BlockPreset("log_flip", BlockCategory.LOGIC, "Flip direction 180°", "Развернуть направление", BlockType.FLIP_DIRECTION))
        val multipliers = listOf(0.5, 1.5, 2.0, 3.0, 4.0, 5.0, 10.0, -1.0)
        multipliers.forEachIndexed { i, f ->
            add(BlockPreset("log_mul_$i", BlockCategory.LOGIC, "Score × $f", "Умножить очки на $f", BlockType.MULTIPLY_SCORE, num1 = f))
        }
        val pulses = (5..100 step 5).toList()
        pulses.forEach { p ->
            add(BlockPreset("log_pulse_$p", BlockCategory.LOGIC, "Pulse scale +$p%", "Импульс размера на $p%", BlockType.PULSE_SCALE, num1 = p.toDouble()))
        }
        for (k in 1..61) {
            val minVal = k
            val maxVal = k + 9
            add(
                BlockPreset(
                    id = "log_rand_${minVal}_$maxVal",
                    category = BlockCategory.LOGIC,
                    title = "Random Bonus ($minVal..$maxVal)",
                    subtitle = "Случайные очки от $minVal до $maxVal",
                    blockType = BlockType.ADD_RANDOM_SCORE,
                    num1 = minVal.toDouble(),
                    num2 = maxVal.toDouble()
                )
            )
        }
    }

    private fun buildScenePresets(): List<BlockPreset> = buildList {
        add(BlockPreset("scn_reset", BlockCategory.SCENE, "Reset sprite transform", "Сброс позиции и угла", BlockType.RESET_SPRITE))
        val hues = (0 until 360 step 10).toList()
        hues.forEach { h ->
            add(BlockPreset("scn_hue_$h", BlockCategory.SCENE, "Stage Hue $h°", "Цвет фона сцены ($h°)", BlockType.SET_STAGE_COLOR, num1 = h.toDouble()))
        }
        val shakes = (2..30 step 2).toList()
        shakes.forEach { s ->
            add(BlockPreset("scn_shake_$s", BlockCategory.SCENE, "Camera shake ($s)", "Встряхнуть камеру (сила $s)", BlockType.SCREEN_SHAKE, num1 = s.toDouble()))
        }
        val signals = listOf(
            "start", "go", "win", "lose", "next_level", "boss", "spawn", "bonus",
            "alert", "shield", "turbo", "freeze", "explode", "portal", "fever",
            "phase_1", "phase_2", "phase_3", "door_open", "key_found", "coin", "heart",
            "hit", "heal", "dash", "jump", "laser", "alarm", "sunset", "night",
            "day", "rain", "snow", "storm", "victory", "game_over", "checkpoint", "finish"
        )
        signals.forEachIndexed { i, sig ->
            add(BlockPreset("scn_sig_$i", BlockCategory.SCENE, "Broadcast \"$sig\"", "Отправить сигнал \"$sig\"", BlockType.BROADCAST_SIGNAL, textValue = sig))
        }
    }

    private fun buildJoystickPresets(): List<BlockPreset> = buildList {
        val stickNames = listOf(
            "Move", "Drive", "Fly", "Aim", "Run", "Steer", "Walk", "Swim", "Drift",
            "Glide", "Jet", "Ship", "Tank", "Hero", "Drone"
        )
        val speeds = listOf(2.0, 3.6, 5.5, 8.0)
        stickNames.forEach { label ->
            speeds.forEachIndexed { sIdx, spd ->
                val modeTag = if (sIdx % 2 == 0) "Rotate" else "Free"
                val rotFlag = if (sIdx % 2 == 0) 1.0 else 0.0
                add(
                    BlockPreset(
                        id = "joy_${label}_${sIdx}_$spd",
                        category = BlockCategory.JOYSTICK,
                        title = "Joystick [$label] • Speed $spd ($modeTag)",
                        subtitle = "Быстрый джойстик для управления этим спрайтом",
                        blockType = BlockType.ADD_JOYSTICK,
                        num1 = spd,
                        num2 = rotFlag,
                        textValue = label
                    )
                )
            }
        }
        val dashes = (6..30 step 2).toList()
        dashes.forEach { d ->
            add(BlockPreset("joy_dash_$d", BlockCategory.JOYSTICK, "Joystick Dash +$d", "Рывок по направлению стика ($d)", BlockType.JOYSTICK_DASH, num1 = d.toDouble()))
        }
        stickNames.forEach { label ->
            add(BlockPreset("joy_hide_$label", BlockCategory.JOYSTICK, "Hide Joystick [$label]", "Скрыть джойстик $label", BlockType.REMOVE_JOYSTICK, textValue = label))
        }
    }

    private fun buildButtonsPresets(): List<BlockPreset> = buildList {
        val labels = listOf(
            "JUMP", "FIRE", "BOOST", "DASH", "SHIELD", "ATTACK", "LEFT", "RIGHT",
            "UP", "DOWN", "ACTION", "USE", "TURBO", "LASER", "BOMB", "HEAL",
            "MAGIC", "SPIN", "DROP", "PAUSE", "PLAY", "RETRY", "A", "B"
        )
        val spots = listOf(
            68.0 to -62.0,
            40.0 to -62.0,
            70.0 to -30.0
        )
        labels.forEachIndexed { idx, lbl ->
            val (px, py) = spots[idx % spots.size]
            add(
                BlockPreset(
                    id = "btn_add_${idx}_$lbl",
                    category = BlockCategory.BUTTONS,
                    title = "Add Button [$lbl]",
                    subtitle = "Создаёт экранную кнопку $lbl",
                    blockType = BlockType.ADD_BUTTON,
                    num1 = px,
                    num2 = py,
                    textValue = lbl
                )
            )
            add(
                BlockPreset(
                    id = "btn_on_${idx}_$lbl",
                    category = BlockCategory.BUTTONS,
                    title = "On Button [$lbl] Tap",
                    subtitle = "Событие нажатия кнопки $lbl",
                    blockType = BlockType.WHEN_BUTTON_TAPPED,
                    textValue = lbl
                )
            )
            add(
                BlockPreset(
                    id = "btn_hue_${idx}_$lbl",
                    category = BlockCategory.BUTTONS,
                    title = "Color Button [$lbl]",
                    subtitle = "Сменить цвет кнопки $lbl",
                    blockType = BlockType.SET_BUTTON_STYLE,
                    num1 = ((idx * 25) % 360).toDouble(),
                    textValue = lbl
                )
            )
            add(
                BlockPreset(
                    id = "btn_rm_${idx}_$lbl",
                    category = BlockCategory.BUTTONS,
                    title = "Hide Button [$lbl]",
                    subtitle = "Скрыть кнопку $lbl",
                    blockType = BlockType.REMOVE_BUTTON,
                    textValue = lbl
                )
            )
        }
    }
}

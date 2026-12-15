package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BlockControlOrange
import com.example.ui.theme.BlockEventsAmber
import com.example.ui.theme.BlockLooksPurple
import com.example.ui.theme.BlockMotionBlue
import com.example.ui.theme.BlockSoundPink
import com.example.ui.theme.BlockVarGreen
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.UUID

enum class ProjectDimension(val label: String) {
    DIM_2D("2D"),
    DIM_3D("3D");

    companion object {
        fun fromRaw(raw: String): ProjectDimension =
            entries.firstOrNull { it.label == raw } ?: DIM_2D
    }
}

enum class SpriteShape(val displayName: String, val thumbnailKey: String) {
    SEAL("Seal", "seal"),
    GUINEA_PIG("Guinea Pig", "guinea_pig"),
    ROCKET("Rocket", "rocket"),
    STAR("Star", "star"),
    ORB("Orb", "orb"),
    GEM("Gem", "gem"),
    BOX("Box", "box");

    companion object {
        fun fromRaw(raw: String): SpriteShape =
            entries.firstOrNull { it.name == raw } ?: STAR
    }
}

enum class BlockCategory(val title: String, val color: Color) {
    EVENTS("Events", BlockEventsAmber),
    CONTROL("Control", BlockControlOrange),
    MOTION("Motion", BlockMotionBlue),
    LOOKS("Looks", BlockLooksPurple),
    SOUND("Effects", BlockSoundPink),
    VARIABLES("Variables", BlockVarGreen)
}

enum class BlockType(
    val category: BlockCategory,
    val title: String,
    val hasNum1: Boolean = false,
    val num1Label: String = "",
    val defaultNum1: Double = 0.0,
    val hasNum2: Boolean = false,
    val num2Label: String = "",
    val defaultNum2: Double = 0.0,
    val hasText: Boolean = false,
    val textLabel: String = "",
    val defaultText: String = ""
) {
    // Events
    WHEN_SCENE_STARTS(BlockCategory.EVENTS, "When scene starts"),
    WHEN_SPRITE_TAPPED(BlockCategory.EVENTS, "When sprite tapped"),
    WHEN_SCREEN_TAPPED(BlockCategory.EVENTS, "When screen tapped"),

    // Control
    WAIT_SECONDS(BlockCategory.CONTROL, "Wait seconds", hasNum1 = true, num1Label = "Seconds", defaultNum1 = 0.5),
    REPEAT_TIMES(BlockCategory.CONTROL, "Repeat block", hasNum1 = true, num1Label = "Count", defaultNum1 = 5.0),
    FOREVER_START(BlockCategory.CONTROL, "Forever loop"),
    END_BLOCK(BlockCategory.CONTROL, "End loop"),

    // Motion
    MOVE_STEPS(BlockCategory.MOTION, "Move steps", hasNum1 = true, num1Label = "Steps", defaultNum1 = 12.0),
    CHANGE_XY(BlockCategory.MOTION, "Change X & Y", hasNum1 = true, num1Label = "dX", defaultNum1 = 10.0, hasNum2 = true, num2Label = "dY", defaultNum2 = 0.0),
    SET_POSITION(BlockCategory.MOTION, "Set X & Y", hasNum1 = true, num1Label = "X (-100..100)", defaultNum1 = 0.0, hasNum2 = true, num2Label = "Y (-100..100)", defaultNum2 = 0.0),
    TURN_DEGREES(BlockCategory.MOTION, "Turn degrees", hasNum1 = true, num1Label = "Degrees", defaultNum1 = 15.0),
    BOUNCE_ON_EDGE(BlockCategory.MOTION, "If on edge, bounce"),

    // Looks
    SAY_TEXT(BlockCategory.LOOKS, "Say bubble", hasText = true, textLabel = "Message", defaultText = "Hello!"),
    CHANGE_SIZE(BlockCategory.LOOKS, "Change size %", hasNum1 = true, num1Label = "Delta %", defaultNum1 = 10.0),
    SET_SIZE(BlockCategory.LOOKS, "Set size %", hasNum1 = true, num1Label = "Size %", defaultNum1 = 100.0),
    SHOW_SPRITE(BlockCategory.LOOKS, "Show sprite"),
    HIDE_SPRITE(BlockCategory.LOOKS, "Hide sprite"),

    // Sound & Effects
    PLAY_BEEP(BlockCategory.SOUND, "Play synth tone", hasNum1 = true, num1Label = "Pitch (1-99)", defaultNum1 = 60.0),
    BURST_PARTICLES(BlockCategory.SOUND, "Burst particles"),

    // Variables
    CHANGE_SCORE(BlockCategory.VARIABLES, "Change score by", hasNum1 = true, num1Label = "Points", defaultNum1 = 1.0),
    SET_SCORE(BlockCategory.VARIABLES, "Set score to", hasNum1 = true, num1Label = "Value", defaultNum1 = 0.0);

    companion object {
        fun fromRaw(raw: String): BlockType =
            entries.firstOrNull { it.name == raw } ?: MOVE_STEPS
    }
}

@Keep
@IgnoreExtraProperties
data class BlockData(
    val id: String = "",
    val type: String = BlockType.MOVE_STEPS.name,
    val num1: Double = 0.0,
    val num2: Double = 0.0,
    val textValue: String = ""
) {
    fun blockType(): BlockType = BlockType.fromRaw(type)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id.ifBlank { UUID.randomUUID().toString().take(8) },
        "type" to type,
        "num1" to num1,
        "num2" to num2,
        "textValue" to textValue
    )
}

@Keep
@IgnoreExtraProperties
data class SpriteData(
    val id: String = "",
    val name: String = "Sprite",
    val shape: String = SpriteShape.STAR.name,
    val colorHex: Long = 0xFF38BDF8,
    val x: Double = 0.0,
    val y: Double = 0.0,
    val sizePercent: Long = 100L,
    val rotationDeg: Double = 0.0,
    val visible: Boolean = true,
    val blocks: List<BlockData> = emptyList()
) {
    fun spriteShape(): SpriteShape = SpriteShape.fromRaw(shape)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id.ifBlank { UUID.randomUUID().toString().take(8) },
        "name" to name.take(40).ifBlank { "Sprite" },
        "shape" to shape,
        "colorHex" to colorHex,
        "x" to x,
        "y" to y,
        "sizePercent" to sizePercent,
        "rotationDeg" to rotationDeg,
        "visible" to visible,
        "blocks" to blocks.take(100).map { it.toFirestoreMap() }
    )
}

@Keep
@IgnoreExtraProperties
data class ProjectData(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "New project",
    val dimension: String = "2D",
    val thumbnailKey: String = "seal",
    val stageColorHex: Long = 0xFF1A1230,
    val sprites: List<SpriteData> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun dimensionEnum(): ProjectDimension = ProjectDimension.fromRaw(dimension)

    fun toCreateMap(ownerUid: String, serverCreatedAt: Any, serverUpdatedAt: Any): Map<String, Any> =
        mapOf(
            "userId" to ownerUid,
            "name" to name.trim().take(60).ifBlank { "Untitled" },
            "dimension" to dimensionEnum().label,
            "thumbnailKey" to thumbnailKey.take(40).ifBlank { "seal" },
            "stageColorHex" to stageColorHex,
            "sprites" to sprites.take(30).map { it.toFirestoreMap() },
            "createdAt" to serverCreatedAt,
            "updatedAt" to serverUpdatedAt
        )
}

@Keep
@IgnoreExtraProperties
data class CommunityGameData(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "Creator",
    val name: String = "Community Game",
    val description: String = "",
    val dimension: String = "2D",
    val thumbnailKey: String = "seal",
    val stageColorHex: Long = 0xFF1A1230,
    val sprites: List<SpriteData> = emptyList(),
    val likesCount: Long = 0L,
    val playsCount: Long = 0L,
    val moderationApproved: Boolean = true,
    val moderationSummary: String = "Approved for all ages.",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toProjectData(): ProjectData = ProjectData(
        id = id,
        userId = authorId,
        name = name,
        dimension = dimension,
        thumbnailKey = thumbnailKey,
        stageColorHex = stageColorHex,
        sprites = sprites,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    fun toCreateMap(
        ownerUid: String,
        publicAuthorName: String,
        serverCreatedAt: Any,
        serverUpdatedAt: Any
    ): Map<String, Any> {
        val safeThumb = if (thumbnailKey.startsWith("content://") || thumbnailKey.startsWith("file://")) {
            "rocket"
        } else {
            thumbnailKey.take(40).ifBlank { "seal" }
        }
        return mapOf(
            "authorId" to ownerUid,
            "authorName" to publicAuthorName.trim().take(40).ifBlank { "Creator" },
            "name" to name.trim().take(60).ifBlank { "Untitled" },
            "description" to description.trim().take(200),
            "dimension" to if (dimension == "3D") "3D" else "2D",
            "thumbnailKey" to safeThumb,
            "stageColorHex" to stageColorHex,
            "sprites" to sprites.take(30).map { it.toFirestoreMap() },
            "likesCount" to 0L,
            "playsCount" to 0L,
            "moderationApproved" to true,
            "moderationSummary" to moderationSummary.take(240).ifBlank { "Approved for all ages." },
            "createdAt" to serverCreatedAt,
            "updatedAt" to serverUpdatedAt
        )
    }
}

object ProjectTemplates {
    fun newBlock(type: BlockType): BlockData = BlockData(
        id = UUID.randomUUID().toString().take(8),
        type = type.name,
        num1 = type.defaultNum1,
        num2 = type.defaultNum2,
        textValue = type.defaultText
    )

    fun createStarter2DProject(userId: String): ProjectData {
        val sealSprite = SpriteData(
            id = "spr_seal",
            name = "Pocket Seal",
            shape = SpriteShape.SEAL.name,
            colorHex = 0xFF93C5FD,
            x = 0.0,
            y = 10.0,
            sizePercent = 115L,
            rotationDeg = 12.0,
            visible = true,
            blocks = listOf(
                BlockData("b1", BlockType.WHEN_SCENE_STARTS.name, 0.0, 0.0, ""),
                BlockData("b2", BlockType.SAY_TEXT.name, 0.0, 0.0, "Tap me!"),
                BlockData("b3", BlockType.FOREVER_START.name, 0.0, 0.0, ""),
                BlockData("b4", BlockType.MOVE_STEPS.name, 4.5, 0.0, ""),
                BlockData("b5", BlockType.BOUNCE_ON_EDGE.name, 0.0, 0.0, ""),
                BlockData("b6", BlockType.WAIT_SECONDS.name, 0.03, 0.0, ""),
                BlockData("b7", BlockType.END_BLOCK.name, 0.0, 0.0, ""),
                BlockData("b8", BlockType.WHEN_SPRITE_TAPPED.name, 0.0, 0.0, ""),
                BlockData("b9", BlockType.CHANGE_SCORE.name, 1.0, 0.0, ""),
                BlockData("b10", BlockType.PLAY_BEEP.name, 75.0, 0.0, ""),
                BlockData("b11", BlockType.BURST_PARTICLES.name, 0.0, 0.0, ""),
                BlockData("b12", BlockType.TURN_DEGREES.name, 25.0, 0.0, "")
            )
        )
        val starSprite = SpriteData(
            id = "spr_star",
            name = "Bonus Star",
            shape = SpriteShape.STAR.name,
            colorHex = 0xFFFACC15,
            x = -45.0,
            y = -45.0,
            sizePercent = 85L,
            rotationDeg = 0.0,
            visible = true,
            blocks = listOf(
                BlockData("sb1", BlockType.WHEN_SPRITE_TAPPED.name, 0.0, 0.0, ""),
                BlockData("sb2", BlockType.CHANGE_SCORE.name, 5.0, 0.0, ""),
                BlockData("sb3", BlockType.PLAY_BEEP.name, 90.0, 0.0, ""),
                BlockData("sb4", BlockType.BURST_PARTICLES.name, 0.0, 0.0, ""),
                BlockData("sb5", BlockType.SAY_TEXT.name, 0.0, 0.0, "+5!")
            )
        )
        return ProjectData(
            userId = userId,
            name = "New project 1",
            dimension = ProjectDimension.DIM_2D.label,
            thumbnailKey = "seal",
            stageColorHex = 0xFF1A1230,
            sprites = listOf(sealSprite, starSprite)
        )
    }

    fun createStarter3DProject(userId: String): ProjectData {
        return ProjectData(
            userId = userId,
            name = "New project 2",
            dimension = ProjectDimension.DIM_3D.label,
            thumbnailKey = "guinea_pig",
            stageColorHex = 0xFF141129,
            sprites = listOf(
                SpriteData(
                    id = "spr_3d_cube",
                    name = "3D Preview Mesh",
                    shape = SpriteShape.BOX.name,
                    colorHex = 0xFF38BDF8,
                    x = 0.0,
                    y = 0.0,
                    sizePercent = 100L,
                    rotationDeg = 0.0,
                    visible = true,
                    blocks = emptyList()
                )
            )
        )
    }

    fun createCommunityShowcaseGames(authorId: String, authorName: String): List<CommunityGameData> {
        val astroRocket = CommunityGameData(
            authorId = authorId,
            authorName = authorName,
            name = "Astro Rocket Tap",
            description = "Tap the flying rocket to boost your score and burst cosmic sparks!",
            dimension = "2D",
            thumbnailKey = "rocket",
            stageColorHex = 0xFF0F172AL,
            moderationApproved = true,
            moderationSummary = "AI Verified: safe all-ages arcade game.",
            sprites = listOf(
                SpriteData(
                    id = "comm_rocket",
                    name = "Rocket",
                    shape = SpriteShape.ROCKET.name,
                    colorHex = 0xFF38BDF8L,
                    x = 0.0,
                    y = 0.0,
                    sizePercent = 120L,
                    rotationDeg = 28.0,
                    visible = true,
                    blocks = listOf(
                        BlockData("r1", BlockType.WHEN_SCENE_STARTS.name, 0.0, 0.0, ""),
                        BlockData("r2", BlockType.FOREVER_START.name, 0.0, 0.0, ""),
                        BlockData("r3", BlockType.MOVE_STEPS.name, 5.2, 0.0, ""),
                        BlockData("r4", BlockType.BOUNCE_ON_EDGE.name, 0.0, 0.0, ""),
                        BlockData("r5", BlockType.WAIT_SECONDS.name, 0.03, 0.0, ""),
                        BlockData("r6", BlockType.END_BLOCK.name, 0.0, 0.0, ""),
                        BlockData("r7", BlockType.WHEN_SPRITE_TAPPED.name, 0.0, 0.0, ""),
                        BlockData("r8", BlockType.CHANGE_SCORE.name, 10.0, 0.0, ""),
                        BlockData("r9", BlockType.BURST_PARTICLES.name, 0.0, 0.0, ""),
                        BlockData("r10", BlockType.PLAY_BEEP.name, 82.0, 0.0, ""),
                        BlockData("r11", BlockType.SAY_TEXT.name, 0.0, 0.0, "Boost!")
                    )
                )
            )
        )

        val gemChase = CommunityGameData(
            authorId = authorId,
            authorName = authorName,
            name = "Crystal Gem Orbit",
            description = "Catch the spinning gem and collect points.",
            dimension = "2D",
            thumbnailKey = "gem",
            stageColorHex = 0xFF2E1065L,
            moderationApproved = true,
            moderationSummary = "AI Verified: safe all-ages puzzle game.",
            sprites = listOf(
                SpriteData(
                    id = "comm_gem",
                    name = "Gem",
                    shape = SpriteShape.GEM.name,
                    colorHex = 0xFFEC4899L,
                    x = -20.0,
                    y = 15.0,
                    sizePercent = 125L,
                    rotationDeg = -22.0,
                    visible = true,
                    blocks = listOf(
                        BlockData("g1", BlockType.WHEN_SCENE_STARTS.name, 0.0, 0.0, ""),
                        BlockData("g2", BlockType.FOREVER_START.name, 0.0, 0.0, ""),
                        BlockData("g3", BlockType.MOVE_STEPS.name, 3.8, 0.0, ""),
                        BlockData("g4", BlockType.TURN_DEGREES.name, 3.0, 0.0, ""),
                        BlockData("g5", BlockType.BOUNCE_ON_EDGE.name, 0.0, 0.0, ""),
                        BlockData("g6", BlockType.WAIT_SECONDS.name, 0.03, 0.0, ""),
                        BlockData("g7", BlockType.END_BLOCK.name, 0.0, 0.0, ""),
                        BlockData("g8", BlockType.WHEN_SPRITE_TAPPED.name, 0.0, 0.0, ""),
                        BlockData("g9", BlockType.CHANGE_SCORE.name, 5.0, 0.0, ""),
                        BlockData("g10", BlockType.BURST_PARTICLES.name, 0.0, 0.0, ""),
                        BlockData("g11", BlockType.PLAY_BEEP.name, 74.0, 0.0, "")
                    )
                )
            )
        )
        return listOf(astroRocket, gemChase)
    }

    fun createBlankProject(userId: String, name: String, dimension: ProjectDimension, thumbnailKey: String): ProjectData {
        val defaultSprite = if (dimension == ProjectDimension.DIM_2D) {
            SpriteData(
                id = UUID.randomUUID().toString().take(8),
                name = "Player",
                shape = SpriteShape.ROCKET.name,
                colorHex = 0xFF38BDF8,
                x = 0.0,
                y = 0.0,
                sizePercent = 100L,
                rotationDeg = 0.0,
                visible = true,
                blocks = listOf(
                    newBlock(BlockType.WHEN_SCENE_STARTS),
                    newBlock(BlockType.SAY_TEXT).copy(textValue = "Ready!")
                )
            )
        } else {
            SpriteData(
                id = UUID.randomUUID().toString().take(8),
                name = "3D Cube",
                shape = SpriteShape.BOX.name,
                colorHex = 0xFFA855F7
            )
        }
        return ProjectData(
            userId = userId,
            name = name.trim().take(60).ifBlank { "My Game" },
            dimension = dimension.label,
            thumbnailKey = thumbnailKey,
            stageColorHex = 0xFF1A1230,
            sprites = listOf(defaultSprite)
        )
    }
}

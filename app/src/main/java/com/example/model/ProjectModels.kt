package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BlockButtonsGold
import com.example.ui.theme.BlockControlOrange
import com.example.ui.theme.BlockEventsAmber
import com.example.ui.theme.BlockJoystickEmerald
import com.example.ui.theme.BlockLogicIndigo
import com.example.ui.theme.BlockLooksPurple
import com.example.ui.theme.BlockMotionBlue
import com.example.ui.theme.BlockPhysicsTeal
import com.example.ui.theme.BlockSceneRose
import com.example.ui.theme.BlockSensorsCyan
import com.example.ui.theme.BlockSoundPink
import com.example.ui.theme.BlockVarGreen
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.UUID

enum class ProjectDimension(val label: String) {
    DIM_2D("2D"),
    DIM_3D("3D"),
    DIM_HTML("HTML");

    companion object {
        fun fromRaw(raw: String): ProjectDimension =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: DIM_2D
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
    EVENTS("События", BlockEventsAmber),
    CONTROL("Управление", BlockControlOrange),
    MOTION("Движение", BlockMotionBlue),
    LOOKS("Внешность", BlockLooksPurple),
    SOUND("Звук и FX", BlockSoundPink),
    VARIABLES("Переменные", BlockVarGreen),
    PHYSICS("Физика", BlockPhysicsTeal),
    SENSORS("Сенсоры", BlockSensorsCyan),
    LOGIC("Логика и мат.", BlockLogicIndigo),
    SCENE("Сцена и камера", BlockSceneRose),
    JOYSTICK("Джойстик", BlockJoystickEmerald),
    BUTTONS("Кнопки", BlockButtonsGold)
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
    val defaultText: String = "",
    val isHatEvent: Boolean = false
) {
    // Events
    WHEN_SCENE_STARTS(BlockCategory.EVENTS, "When Scene Starts", isHatEvent = true),
    WHEN_SPRITE_TAPPED(BlockCategory.EVENTS, "When Sprite Tapped", isHatEvent = true),
    WHEN_SCREEN_TAPPED(BlockCategory.EVENTS, "When Screen Tapped", isHatEvent = true),
    WHEN_BUTTON_TAPPED(
        BlockCategory.EVENTS,
        "When Button Tapped",
        hasText = true,
        textLabel = "Button Label",
        defaultText = "JUMP",
        isHatEvent = true
    ),
    WHEN_JOYSTICK_MOVED(BlockCategory.EVENTS, "When Joystick Moved", isHatEvent = true),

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
    SET_SCORE(BlockCategory.VARIABLES, "Set score to", hasNum1 = true, num1Label = "Value", defaultNum1 = 0.0),

    // Physics (New Basic Tab 1)
    SET_VELOCITY(BlockCategory.PHYSICS, "Set velocity Vx / Vy", hasNum1 = true, num1Label = "Vx", defaultNum1 = 2.5, hasNum2 = true, num2Label = "Vy", defaultNum2 = 0.0),
    APPLY_IMPULSE(BlockCategory.PHYSICS, "Apply jump impulse", hasNum1 = true, num1Label = "Impulse X", defaultNum1 = 0.0, hasNum2 = true, num2Label = "Impulse Y", defaultNum2 = 6.5),
    SET_GRAVITY(BlockCategory.PHYSICS, "Set gravity", hasNum1 = true, num1Label = "Gravity", defaultNum1 = -0.35),
    SET_FRICTION(BlockCategory.PHYSICS, "Set damping (0.7..1)", hasNum1 = true, num1Label = "Damping", defaultNum1 = 0.94),
    STOP_VELOCITY(BlockCategory.PHYSICS, "Freeze velocity"),

    // Sensors (New Basic Tab 2)
    CLAMP_TO_STAGE(BlockCategory.SENSORS, "Keep inside stage", hasNum1 = true, num1Label = "Margin", defaultNum1 = 85.0),
    RANDOM_POSITION(BlockCategory.SENSORS, "Random X & Y", hasNum1 = true, num1Label = "Range", defaultNum1 = 75.0),
    POINT_TO_CENTER(BlockCategory.SENSORS, "Point toward center"),
    CHECK_SCORE_GOAL(BlockCategory.SENSORS, "If score goal reached", hasNum1 = true, num1Label = "Goal", defaultNum1 = 10.0, hasNum2 = true, num2Label = "Bonus", defaultNum2 = 5.0, hasText = true, textLabel = "Win Text", defaultText = "Goal!"),

    // Logic & Math (New Basic Tab 3)
    MULTIPLY_SCORE(BlockCategory.LOGIC, "Multiply score by", hasNum1 = true, num1Label = "Factor", defaultNum1 = 2.0),
    ADD_RANDOM_SCORE(BlockCategory.LOGIC, "Add random score", hasNum1 = true, num1Label = "Min", defaultNum1 = 1.0, hasNum2 = true, num2Label = "Max", defaultNum2 = 10.0),
    FLIP_DIRECTION(BlockCategory.LOGIC, "Flip direction 180°"),
    PULSE_SCALE(BlockCategory.LOGIC, "Pulse scale %", hasNum1 = true, num1Label = "Boost %", defaultNum1 = 25.0),

    // Scene & Camera (New Basic Tab 4)
    SET_STAGE_COLOR(BlockCategory.SCENE, "Set stage hue", hasNum1 = true, num1Label = "Hue (0-360)", defaultNum1 = 260.0),
    SCREEN_SHAKE(BlockCategory.SCENE, "Camera shake", hasNum1 = true, num1Label = "Strength", defaultNum1 = 8.0),
    RESET_SPRITE(BlockCategory.SCENE, "Reset sprite transform"),
    BROADCAST_SIGNAL(BlockCategory.SCENE, "Broadcast signal", hasText = true, textLabel = "Signal", defaultText = "go"),

    // Joystick Tab ("Джойстик")
    ADD_JOYSTICK(
        BlockCategory.JOYSTICK,
        "Quick Joystick (Control Sprite)",
        hasNum1 = true,
        num1Label = "Speed",
        defaultNum1 = 3.6,
        hasNum2 = true,
        num2Label = "Rotate (1=Yes,0=No)",
        defaultNum2 = 1.0,
        hasText = true,
        textLabel = "Stick Name",
        defaultText = "Move"
    ),
    JOYSTICK_DASH(BlockCategory.JOYSTICK, "Joystick turbo dash", hasNum1 = true, num1Label = "Dash", defaultNum1 = 14.0),
    REMOVE_JOYSTICK(BlockCategory.JOYSTICK, "Hide Joystick", hasText = true, textLabel = "Stick Name", defaultText = "Move"),

    // Buttons Tab ("Кнопки")
    ADD_BUTTON(
        BlockCategory.BUTTONS,
        "Create On-Screen Button",
        hasNum1 = true,
        num1Label = "Pos X (-90..90)",
        defaultNum1 = 65.0,
        hasNum2 = true,
        num2Label = "Pos Y (-90..90)",
        defaultNum2 = -60.0,
        hasText = true,
        textLabel = "Button Text",
        defaultText = "JUMP"
    ),
    SET_BUTTON_STYLE(
        BlockCategory.BUTTONS,
        "Set Button Hue",
        hasNum1 = true,
        num1Label = "Hue (0-360)",
        defaultNum1 = 195.0,
        hasText = true,
        textLabel = "Button Text",
        defaultText = "JUMP"
    ),
    REMOVE_BUTTON(BlockCategory.BUTTONS, "Hide Button", hasText = true, textLabel = "Button Text", defaultText = "JUMP");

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
    val imageUri: String = "",
    val blocks: List<BlockData> = emptyList()
) {
    fun spriteShape(): SpriteShape = SpriteShape.fromRaw(shape)

    fun toFirestoreMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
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
        if (imageUri.isNotBlank() && imageUri.length <= 512) {
            map["imageUri"] = imageUri
        }
        return map
    }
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
    val htmlCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun dimensionEnum(): ProjectDimension = ProjectDimension.fromRaw(dimension)

    fun toCreateMap(ownerUid: String, serverCreatedAt: Any, serverUpdatedAt: Any): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to ownerUid,
            "name" to name.trim().take(60).ifBlank { "Untitled" },
            "dimension" to dimensionEnum().label,
            "thumbnailKey" to thumbnailKey.take(200).ifBlank { "seal" },
            "stageColorHex" to stageColorHex,
            "sprites" to sprites.take(30).map { it.toFirestoreMap() },
            "createdAt" to serverCreatedAt,
            "updatedAt" to serverUpdatedAt
        )
        if (htmlCode.isNotEmpty() || dimensionEnum() == ProjectDimension.DIM_HTML) {
            map["htmlCode"] = htmlCode.take(100_000)
        }
        return map
    }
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
    val htmlCode: String = "",
    val likesCount: Long = 0L,
    val playsCount: Long = 0L,
    val moderationApproved: Boolean = true,
    val moderationSummary: String = "Approved for all ages.",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun dimensionEnum(): ProjectDimension = ProjectDimension.fromRaw(dimension)

    fun toProjectData(): ProjectData = ProjectData(
        id = id,
        userId = authorId,
        name = name,
        dimension = dimension,
        thumbnailKey = thumbnailKey,
        stageColorHex = stageColorHex,
        sprites = sprites,
        htmlCode = htmlCode,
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
        val map = mutableMapOf<String, Any>(
            "authorId" to ownerUid,
            "authorName" to publicAuthorName.trim().take(40).ifBlank { "Creator" },
            "name" to name.trim().take(60).ifBlank { "Untitled" },
            "description" to description.trim().take(200),
            "dimension" to dimensionEnum().label,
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
        if (htmlCode.isNotEmpty() || dimensionEnum() == ProjectDimension.DIM_HTML) {
            map["htmlCode"] = htmlCode.take(100_000)
        }
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class CreatorProfileData(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "MardiLian Creator",
    val handle: String = "creator",
    val bio: String = "Building 2D, 3D & HTML5 games on MardiLian",
    val avatarKey: String = "seal",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val totalLikesCount: Long = 0L,
    val publicProfile: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String, serverCreatedAt: Any, serverUpdatedAt: Any): Map<String, Any> =
        mapOf(
            "userId" to ownerUid,
            "displayName" to displayName.trim().take(40).ifBlank { "MardiLian Creator" },
            "handle" to sanitizeHandle(handle, ownerUid),
            "bio" to bio.trim().take(200),
            "avatarKey" to safeAvatarKey(avatarKey),
            "followersCount" to 0L,
            "followingCount" to 0L,
            "totalLikesCount" to 0L,
            "publicProfile" to true,
            "createdAt" to serverCreatedAt,
            "updatedAt" to serverUpdatedAt
        )

    companion object {
        fun sanitizeHandle(raw: String, fallbackUid: String): String {
            val cleaned = raw.lowercase()
                .replace(Regex("[^a-z0-9_.]"), "")
                .take(30)
            return cleaned.ifBlank {
                "dev_${fallbackUid.lowercase().replace(Regex("[^a-z0-9]"), "").take(8).ifBlank { "user" }}"
            }
        }

        fun safeAvatarKey(raw: String): String {
            val clean = if (raw.startsWith("content://") || raw.startsWith("file://")) "seal" else raw
            return clean.take(40).ifBlank { "seal" }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CommunityPostData(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "Creator",
    val authorAvatarKey: String = "seal",
    val text: String = "",
    val attachedGameId: String = "",
    val attachedGameName: String = "",
    val attachedGameDimension: String = "",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val moderationApproved: Boolean = true,
    val moderationSummary: String = "Approved for community.",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String, serverCreatedAt: Any, serverUpdatedAt: Any): Map<String, Any> {
        val safeDim = when (attachedGameDimension) {
            "2D", "3D", "HTML" -> attachedGameDimension
            else -> ""
        }
        return mapOf(
            "authorId" to ownerUid,
            "authorName" to authorName.trim().take(40).ifBlank { "Creator" },
            "authorAvatarKey" to CreatorProfileData.safeAvatarKey(authorAvatarKey),
            "text" to text.trim().take(500).ifBlank { "New update!" },
            "attachedGameId" to attachedGameId.take(128),
            "attachedGameName" to attachedGameName.trim().take(60),
            "attachedGameDimension" to safeDim,
            "likesCount" to 0L,
            "commentsCount" to 0L,
            "moderationApproved" to true,
            "moderationSummary" to moderationSummary.take(240).ifBlank { "Approved for community." },
            "createdAt" to serverCreatedAt,
            "updatedAt" to serverUpdatedAt
        )
    }
}

@Keep
@IgnoreExtraProperties
data class PostCommentData(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "Creator",
    val authorAvatarKey: String = "seal",
    val text: String = "",
    val moderationApproved: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String, serverCreatedAt: Any): Map<String, Any> =
        mapOf(
            "authorId" to ownerUid,
            "authorName" to authorName.trim().take(40).ifBlank { "Creator" },
            "authorAvatarKey" to CreatorProfileData.safeAvatarKey(authorAvatarKey),
            "text" to text.trim().take(300).ifBlank { "Nice!" },
            "moderationApproved" to true,
            "createdAt" to serverCreatedAt
        )
}

@Keep
@IgnoreExtraProperties
data class ChatMessageData(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "Creator",
    val authorAvatarKey: String = "seal",
    val text: String = "",
    val replyToAuthor: String = "",
    val moderationApproved: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String, serverCreatedAt: Any): Map<String, Any> =
        mapOf(
            "authorId" to ownerUid,
            "authorName" to authorName.trim().take(40).ifBlank { "Creator" },
            "authorAvatarKey" to CreatorProfileData.safeAvatarKey(authorAvatarKey),
            "text" to text.trim().take(300).ifBlank { "Hello!" },
            "replyToAuthor" to replyToAuthor.trim().take(40),
            "moderationApproved" to true,
            "createdAt" to serverCreatedAt
        )
}

data class HtmlTemplateSpec(
    val id: String,
    val title: String,
    val description: String,
    val code: String
)

object ProjectTemplates {

    val htmlTemplates: List<HtmlTemplateSpec> = listOf(
        HtmlTemplateSpec(
            id = "neon_catcher",
            title = "Neon Star Catcher",
            description = "Touch & drag paddle to catch falling neon orbs",
            code = """
<!doctype html>
<html>
<head>
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<style>
  *{box-sizing:border-box;margin:0;padding:0;user-select:none}
  body{background:radial-gradient(circle at top,#2b1c50,#0e091f);overflow:hidden;font-family:system-ui,sans-serif;color:#fff;height:100vh}
  #hud{position:fixed;top:14px;left:16px;right:16px;display:flex;justify-content:space-between;font-weight:800;font-size:18px;z-index:2;pointer-events:none}
  .pill{background:rgba(255,255,255,.12);padding:6px 14px;border-radius:99px;backdrop-filter:blur(6px)}
  canvas{display:block;width:100vw;height:100vh;touch-action:none}
</style>
</head>
<body>
<div id="hud"><span class="pill">SCORE: <span id="sc">0</span></span><span class="pill">BEST: <span id="best">0</span></span></div>
<canvas id="c"></canvas>
<script>
const c=document.getElementById('c'),x=c.getContext('2d');
let w,h,px=0,score=0,best=0,orbs=[];
function resize(){w=c.width=innerWidth;h=c.height=innerHeight;if(!px)px=w/2;}
resize();addEventListener('resize',resize);
function move(e){const t=e.touches?e.touches[0]:e;px=t.clientX;}
c.addEventListener('touchstart',move,{passive:true});
c.addEventListener('touchmove',move,{passive:true});
c.addEventListener('mousemove',e=>{if(e.buttons)move(e);});
function spawn(){orbs.push({x:24+Math.random()*(w-48),y:-20,vy:2.6+Math.random()*2.8,r:14+Math.random()*8,hue:Math.random()*360});}
setInterval(spawn,700);spawn();
function loop(){
  x.fillStyle='rgba(14,9,31,0.35)';x.fillRect(0,0,w,h);
  const py=h-84,pw=104,ph=18;
  x.fillStyle='#38bdf8';x.beginPath();x.roundRect(px-pw/2,py,pw,ph,9);x.fill();
  for(let i=orbs.length-1;i>=0;i--){
    const o=orbs[i];o.y+=o.vy;
    x.fillStyle='hsl('+o.hue+',90%,65%)';
    x.beginPath();x.arc(o.x,o.y,o.r,0,Math.PI*2);x.fill();
    if(o.y+o.r>=py&&o.y-o.r<=py+ph&&Math.abs(o.x-px)<pw/2+o.r){
      score+=10;if(score>best)best=score;
      document.getElementById('sc').textContent=score;
      document.getElementById('best').textContent=best;
      orbs.splice(i,1);continue;
    }
    if(o.y>h+40){score=Math.max(0,score-5);document.getElementById('sc').textContent=score;orbs.splice(i,1);}
  }
  requestAnimationFrame(loop);
}
loop();
</script>
</body>
</html>
            """.trimIndent()
        ),
        HtmlTemplateSpec(
            id = "cyber_tap",
            title = "Cyber Pulse Clicker",
            description = "Tap shrinking energy rings before they vanish",
            code = """
<!doctype html>
<html>
<head>
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<style>
  body{margin:0;background:#120b29;color:#fff;font-family:system-ui,sans-serif;overflow:hidden;touch-action:none}
  #bar{position:fixed;top:14px;left:16px;font-weight:800;font-size:20px;background:rgba(168,85,247,.3);padding:8px 16px;border-radius:16px}
  canvas{display:block;width:100vw;height:100vh}
</style>
</head>
<body>
<div id="bar">ENERGY: <span id="s">0</span></div>
<canvas id="c"></canvas>
<script>
const c=document.getElementById('c'),x=c.getContext('2d');
let w,h,s=0,t={x:160,y:240,r:48},sparks=[];
function rs(){w=c.width=innerWidth;h=c.height=innerHeight;}
rs();addEventListener('resize',rs);
function next(){t={x:50+Math.random()*(w-100),y:90+Math.random()*(h-180),r:54};}
c.addEventListener('pointerdown',e=>{
  const dx=e.clientX-t.x,dy=e.clientY-t.y;
  if(Math.hypot(dx,dy)<=t.r+12){
    s+=10;document.getElementById('s').textContent=s;
    for(let i=0;i<14;i++){const a=Math.random()*6.28,v=2+Math.random()*5;sparks.push({x:t.x,y:t.y,vx:Math.cos(a)*v,vy:Math.sin(a)*v,life:1});}
    next();
  }
});
function frame(){
  x.fillStyle='rgba(18,11,41,0.28)';x.fillRect(0,0,w,h);
  t.r-=0.25;if(t.r<14){s=Math.max(0,s-5);document.getElementById('s').textContent=s;next();}
  x.strokeStyle='#34d399';x.lineWidth=6;x.beginPath();x.arc(t.x,t.y,t.r,0,6.28);x.stroke();
  x.fillStyle='rgba(56,189,248,0.28)';x.fill();
  for(let i=sparks.length-1;i>=0;i--){
    const p=sparks[i];p.x+=p.vx;p.y+=p.vy;p.life-=0.04;
    if(p.life<=0){sparks.splice(i,1);continue;}
    x.fillStyle='rgba(250,204,21,'+p.life+')';
    x.beginPath();x.arc(p.x,p.y,4,0,6.28);x.fill();
  }
  requestAnimationFrame(frame);
}
frame();
</script>
</body>
</html>
            """.trimIndent()
        ),
        HtmlTemplateSpec(
            id = "bounce_breaker",
            title = "Neon Brick Breaker",
            description = "Classic HTML5 paddle & bouncing ball arcade",
            code = """
<!doctype html>
<html>
<head>
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<style>
  body{margin:0;background:#0f0a24;color:#fff;font-family:system-ui,sans-serif;overflow:hidden;touch-action:none}
  #hud{position:fixed;top:14px;left:16px;font-weight:800;font-size:18px;background:rgba(255,255,255,.12);padding:6px 14px;border-radius:99px}
  canvas{display:block;width:100vw;height:100vh}
</style>
</head>
<body>
<div id="hud">BRICKS: <span id="sc">0</span></div>
<canvas id="c"></canvas>
<script>
const c=document.getElementById('c'),x=c.getContext('2d');
let w,h,px,bx,by,vx=3.4,vy=-3.8,sc=0,bricks=[];
function init(){
  w=c.width=innerWidth;h=c.height=innerHeight;
  px=w/2;bx=w/2;by=h-120;bricks=[];
  const cols=5,bw=(w-48)/cols;
  for(let r=0;r<4;r++)for(let col=0;col<cols;col++)bricks.push({x:24+col*bw+3,y:76+r*28,w:bw-6,h:20,hue:190+r*35,ok:true});
}
init();addEventListener('resize',init);
c.addEventListener('pointermove',e=>{px=e.clientX;});
c.addEventListener('touchmove',e=>{px=e.touches[0].clientX;},{passive:true});
function loop(){
  x.fillStyle='#0f0a24';x.fillRect(0,0,w,h);
  const py=h-88,pw=100;
  bx+=vx;by+=vy;
  if(bx<10||bx>w-10)vx*=-1;
  if(by<10)vy*=-1;
  if(by>py-10&&by<py+16&&Math.abs(bx-px)<pw/2+8){vy=-Math.abs(vy);vx+=(bx-px)*0.06;}
  if(by>h+20){bx=w/2;by=h-120;vy=-3.8;}
  bricks.forEach(b=>{
    if(!b.ok)return;
    x.fillStyle='hsl('+b.hue+',85%,62%)';
    x.fillRect(b.x,b.y,b.w,b.h);
    if(bx>b.x&&bx<b.x+b.w&&by>b.y&&by<b.y+b.h){
      b.ok=false;vy*=-1;sc+=10;document.getElementById('sc').textContent=sc;
    }
  });
  x.fillStyle='#a855f7';x.beginPath();x.roundRect(px-pw/2,py,pw,14,7);x.fill();
  x.fillStyle='#facc15';x.beginPath();x.arc(bx,by,9,0,6.28);x.fill();
  requestAnimationFrame(loop);
}
loop();
</script>
</body>
</html>
            """.trimIndent()
        )
    )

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
            name = "Mardi Seal",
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

    fun createStarterHtmlProject(userId: String): ProjectData {
        return ProjectData(
            userId = userId,
            name = "Neon Catcher HTML5",
            dimension = ProjectDimension.DIM_HTML.label,
            thumbnailKey = "rocket",
            stageColorHex = 0xFF0E091F,
            sprites = emptyList(),
            htmlCode = htmlTemplates.first().code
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

        val htmlArcade = CommunityGameData(
            authorId = authorId,
            authorName = authorName,
            name = "Neon Star Catcher HTML",
            description = "Playable HTML5 Canvas game! Slide to catch falling neon stars.",
            dimension = "HTML",
            thumbnailKey = "star",
            stageColorHex = 0xFF0E091FL,
            sprites = emptyList(),
            htmlCode = htmlTemplates.first().code,
            moderationApproved = true,
            moderationSummary = "AI Verified: safe all-ages HTML5 arcade."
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
        return listOf(astroRocket, htmlArcade, gemChase)
    }

    fun createGuestSampleProfiles(): List<CreatorProfileData> = listOf(
        CreatorProfileData(
            id = "guest_showcase",
            userId = "guest_showcase",
            displayName = "MardiLian Creator",
            handle = "mardilian_dev",
            bio = "Building 2D visual scripts & HTML5 mini-games on mobile!",
            avatarKey = "rocket",
            followersCount = 128L,
            followingCount = 14L,
            totalLikesCount = 540L,
            publicProfile = true
        )
    )

    fun createGuestSamplePosts(): List<CommunityPostData> = listOf(
        CommunityPostData(
            id = "sample_post_1",
            authorId = "guest_showcase",
            authorName = "MardiLian Creator",
            authorAvatarKey = "rocket",
            text = "Just dropped Neon Star Catcher in HTML5 mode! Swipe over to the Play Feed or tap the card below to try it.",
            attachedGameId = "showcase_1",
            attachedGameName = "Neon Star Catcher HTML",
            attachedGameDimension = "HTML",
            likesCount = 12L,
            commentsCount = 1L,
            moderationApproved = true,
            moderationSummary = "Safe creator update."
        ),
        CommunityPostData(
            id = "sample_post_2",
            authorId = "guest_showcase",
            authorName = "MardiLian Creator",
            authorAvatarKey = "seal",
            text = "Tip: Use the <> button in the 2D Studio to stack Forever loops + Burst Particles for instant arcade juice!",
            attachedGameId = "showcase_0",
            attachedGameName = "Astro Rocket Tap",
            attachedGameDimension = "2D",
            likesCount = 8L,
            commentsCount = 0L,
            moderationApproved = true,
            moderationSummary = "Safe tip post."
        )
    )

    fun createGuestSampleComments(): Map<String, List<PostCommentData>> = mapOf(
        "sample_post_1" to listOf(
            PostCommentData(
                id = "c_sample_1",
                authorId = "guest_showcase",
                authorName = "MardiLian Creator",
                authorAvatarKey = "star",
                text = "Touch controls feel super smooth on mobile!",
                moderationApproved = true
            )
        )
    )

    fun createGuestSampleChat(): List<ChatMessageData> = listOf(
        ChatMessageData(
            id = "chat_sample_1",
            authorId = "guest_showcase",
            authorName = "MardiLian Creator",
            authorAvatarKey = "rocket",
            text = "Welcome to the MardiLian Creator Lounge! Share your 2D or HTML5 games here.",
            replyToAuthor = "",
            moderationApproved = true
        )
    )

    fun createBlankProject(userId: String, name: String, dimension: ProjectDimension, thumbnailKey: String): ProjectData {
        return when (dimension) {
            ProjectDimension.DIM_2D -> ProjectData(
                userId = userId,
                name = name.trim().take(60).ifBlank { "My 2D Game" },
                dimension = dimension.label,
                thumbnailKey = thumbnailKey,
                stageColorHex = 0xFF1A1230,
                sprites = listOf(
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
                )
            )

            ProjectDimension.DIM_3D -> ProjectData(
                userId = userId,
                name = name.trim().take(60).ifBlank { "My 3D Scene" },
                dimension = dimension.label,
                thumbnailKey = thumbnailKey,
                stageColorHex = 0xFF141129,
                sprites = listOf(
                    SpriteData(
                        id = UUID.randomUUID().toString().take(8),
                        name = "3D Cube",
                        shape = SpriteShape.BOX.name,
                        colorHex = 0xFFA855F7
                    )
                )
            )

            ProjectDimension.DIM_HTML -> ProjectData(
                userId = userId,
                name = name.trim().take(60).ifBlank { "My HTML5 Game" },
                dimension = dimension.label,
                thumbnailKey = thumbnailKey,
                stageColorHex = 0xFF0E091F,
                sprites = emptyList(),
                htmlCode = htmlTemplates.first().code
            )
        }
    }
}

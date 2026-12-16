package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.KlariArtifact
import com.example.ai.KlariChatMessage
import com.example.ai.KlariConfig
import com.example.ai.KlariOutputMode
import com.example.ai.OpenCodeModelInfo
import com.example.model.ProjectData
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.CardPurple
import com.example.ui.theme.DeepPlumBg
import com.example.ui.theme.DeepPlumDark
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutlinePurple
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextWhite

@Composable
fun KlariCloudCharacter(
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    animateBobbing: Boolean = true
) {
    val bobOffset = if (animateBobbing) {
        val transition = rememberInfiniteTransition(label = "klari_bob")
        val anim by transition.animateFloat(
            initialValue = -2.5f,
            targetValue = 2.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "klari_y"
        )
        anim
    } else {
        0f
    }

    Canvas(
        modifier = modifier
            .size(size)
            .offset(y = bobOffset.dp)
    ) {
        val w = this.size.width
        val h = this.size.height

        // Soft ambient glow
        drawCircle(
            color = AccentCyan.copy(alpha = 0.24f),
            radius = w * 0.48f,
            center = Offset(w * 0.5f, h * 0.54f)
        )

        // Fluffy cloud body
        val cloudBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFDFF5FF))
        )
        drawCircle(cloudBrush, radius = w * 0.22f, center = Offset(w * 0.27f, h * 0.58f))
        drawCircle(cloudBrush, radius = w * 0.27f, center = Offset(w * 0.50f, h * 0.44f))
        drawCircle(cloudBrush, radius = w * 0.22f, center = Offset(w * 0.73f, h * 0.58f))
        drawRoundRect(
            brush = cloudBrush,
            topLeft = Offset(w * 0.20f, h * 0.50f),
            size = Size(w * 0.60f, h * 0.30f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )

        // Cute eyes & cheeks
        drawCircle(Color(0xFF1F1638), radius = w * 0.042f, center = Offset(w * 0.41f, h * 0.58f))
        drawCircle(Color(0xFF1F1638), radius = w * 0.042f, center = Offset(w * 0.59f, h * 0.58f))
        drawCircle(Color.White, radius = w * 0.015f, center = Offset(w * 0.40f, h * 0.565f))
        drawCircle(Color.White, radius = w * 0.015f, center = Offset(w * 0.58f, h * 0.565f))

        drawCircle(Color(0xFFF472B6).copy(alpha = 0.55f), radius = w * 0.045f, center = Offset(w * 0.33f, h * 0.65f))
        drawCircle(Color(0xFFF472B6).copy(alpha = 0.55f), radius = w * 0.045f, center = Offset(w * 0.67f, h * 0.65f))

        // Happy smile
        val smile = Path().apply {
            moveTo(w * 0.45f, h * 0.65f)
            quadraticTo(w * 0.50f, h * 0.71f, w * 0.55f, h * 0.65f)
        }
        drawPath(
            path = smile,
            color = Color(0xFF1F1638),
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = w * 0.032f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        )

        // Top cyan sparkle
        val sx = w * 0.80f
        val sy = h * 0.24f
        val sr = w * 0.09f
        val star = Path().apply {
            moveTo(sx, sy - sr)
            lineTo(sx + sr * 0.32f, sy - sr * 0.32f)
            lineTo(sx + sr, sy)
            lineTo(sx + sr * 0.32f, sy + sr * 0.32f)
            lineTo(sx, sy + sr)
            lineTo(sx - sr * 0.32f, sy + sr * 0.32f)
            lineTo(sx - sr, sy)
            lineTo(sx - sr * 0.32f, sy - sr * 0.32f)
            close()
        }
        drawPath(star, color = AccentCyan)
    }
}

@Composable
fun KlariCloudFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = SurfaceElevated.copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, AccentCyan.copy(alpha = 0.65f)),
        shadowElevation = 8.dp,
        modifier = modifier
            .height(48.dp)
            .testTag("klari_cloud_fab")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(
                start = 8.dp,
                end = if (compact) 10.dp else 14.dp,
                top = 4.dp,
                bottom = 4.dp
            )
        ) {
            KlariCloudCharacter(size = 34.dp, animateBobbing = true)
            Text(
                text = "Клари",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = TextWhite
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KlariAssistantSheet(
    messages: List<KlariChatMessage>,
    isThinking: Boolean,
    config: KlariConfig,
    availableModels: List<OpenCodeModelInfo>,
    isLoadingModels: Boolean,
    activeProject: ProjectData?,
    onDismiss: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onClearChat: () -> Unit,
    onSetOutputMode: (KlariOutputMode) -> Unit,
    onRefreshModels: () -> Unit,
    onSaveSettings: (modelId: String, instruction: String, apiKey: String) -> Unit,
    onApplyHtmlCode: (String) -> Unit,
    onApplyNexttrobatProject: (ProjectData) -> Unit,
    onFeedback: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var promptText by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var previewHtmlCode by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(messages.size, isThinking) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepPlumDark,
        contentColor = TextWhite
    ) {
        if (showSettings) {
            KlariSettingsContent(
                config = config,
                availableModels = availableModels,
                isLoadingModels = isLoadingModels,
                onRefreshModels = onRefreshModels,
                onBack = { showSettings = false },
                onSave = { model, instruction, key ->
                    onSaveSettings(model, instruction, key)
                    showSettings = false
                }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 440.dp, max = 660.dp)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp)
                    .testTag("klari_assistant_sheet")
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        KlariCloudCharacter(size = 44.dp, animateBobbing = true)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Облачко Клари",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = TextWhite
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (config.hasCustomKey) CardPurple else AccentMint.copy(alpha = 0.20f)
                                ) {
                                    Text(
                                        text = if (config.hasCustomKey) "Свой ключ" else "OpenCode Free",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (config.hasCustomKey) TextWhite else AccentMint,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Модель: ${config.selectedModelId}" +
                                    if (config.customInstruction.isNotBlank()) " • Своя инструкция" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextLavender,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("klari_clear_chat_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Очистить чат", tint = TextLavender)
                        }
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier.testTag("klari_settings_button")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Настройки Клари", tint = AccentCyan)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Output Mode Switcher: Авто | HTML5 | .Nexttrobat
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KlariOutputMode.entries.forEach { mode ->
                        val selected = config.outputMode == mode
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) CardPurple else SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) AccentCyan else OutlinePurple.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSetOutputMode(mode) }
                                .testTag("klari_mode_${mode.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextWhite
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Quick prompts
                val quickPrompts = if (activeProject != null) {
                    listOf(
                        "Улучши игру «${activeProject.name.take(16)}»",
                        "Добавь счёт и частицы",
                        "Сделай HTML5 аркаду",
                        "Сгенерируй .nexttrobat игру"
                    )
                } else {
                    listOf(
                        "Создай HTML5 игру-ловушку",
                        "Создай .nexttrobat 2D игру",
                        "Напиши кликер на HTML5",
                        "Придумай 2D спрайты и блоки"
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPrompts.forEach { suggestion ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !isThinking) { onSendPrompt(suggestion) }
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelMedium,
                                color = AccentCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Conversation messages
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        KlariMessageBubble(
                            message = msg,
                            hasActiveProject = activeProject != null,
                            onCopyCode = { code ->
                                clipboard.setText(AnnotatedString(code))
                                onFeedback("Код скопирован")
                            },
                            onPreviewHtml = { previewHtmlCode = it },
                            onApplyHtml = onApplyHtmlCode,
                            onApplyNexttrobat = onApplyNexttrobatProject
                        )
                    }

                    if (isThinking) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = SurfaceElevated,
                                modifier = Modifier.fillMaxWidth(0.75f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = AccentCyan,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Клари пишет код (${config.selectedModelId})...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextLavender
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Prompt composer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { if (it.length <= 2000) promptText = it },
                        placeholder = { Text("Попроси Клари написать .nexttrobat или HTML...") },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = OutlinePurple,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedPlaceholderColor = TextLavender.copy(alpha = 0.7f),
                            unfocusedPlaceholderColor = TextLavender.copy(alpha = 0.7f)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("klari_prompt_input")
                    )

                    IconButton(
                        onClick = {
                            val clean = promptText.trim()
                            if (clean.isNotEmpty()) {
                                promptText = ""
                                onSendPrompt(clean)
                            }
                        },
                        enabled = promptText.isNotBlank() && !isThinking,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(if (promptText.isNotBlank() && !isThinking) AccentCyan else SurfaceElevated)
                            .testTag("klari_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Отправить Клари",
                            tint = if (promptText.isNotBlank() && !isThinking) DeepPlumDark else TextLavender
                        )
                    }
                }
            }
        }
    }

    if (previewHtmlCode != null) {
        Dialog(
            onDismissRequest = { previewHtmlCode = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DeepPlumDark)
            ) {
                HtmlGamePlayer(
                    htmlCode = previewHtmlCode!!,
                    interactive = true,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { previewHtmlCode = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть превью", tint = TextWhite)
                }
            }
        }
    }
}

@Composable
private fun KlariMessageBubble(
    message: KlariChatMessage,
    hasActiveProject: Boolean,
    onCopyCode: (String) -> Unit,
    onPreviewHtml: (String) -> Unit,
    onApplyHtml: (String) -> Unit,
    onApplyNexttrobat: (ProjectData) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 6.dp,
                bottomEnd = if (message.isUser) 6.dp else 18.dp
            ),
            color = when {
                message.isUser -> CardPurple
                message.isError -> ErrorCoral.copy(alpha = 0.22f)
                else -> SurfaceElevated
            },
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(
                modifier = Modifier.padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!message.isUser && message.modelUsed.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = AccentCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Клари • ${message.modelUsed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentCyan
                        )
                    }
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.isError) ErrorCoral else TextWhite
                )

                message.artifacts.forEach { artifact ->
                    when (artifact) {
                        is KlariArtifact.HtmlGame -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = DeepPlumBg,
                                border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Code, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "HTML5 Игра (${artifact.code.length} симв.)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = AccentCyan
                                        )
                                    }
                                    Text(
                                        text = artifact.code.take(180).replace("\n", " "),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = TextLavender,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Button(
                                            onClick = { onApplyHtml(artifact.code) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = AccentMint, contentColor = DeepPlumDark),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp)
                                                .testTag("klari_apply_html_button")
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (hasActiveProject) "Вставить HTML" else "Создать HTML",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onPreviewHtml(artifact.code) },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Запустить", tint = AccentCyan, modifier = Modifier.size(16.dp))
                                        }
                                        OutlinedButton(
                                            onClick = { onCopyCode(artifact.code) },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Копировать HTML", tint = TextWhite, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }

                        is KlariArtifact.NexttrobatProject -> {
                            val totalBlocks = artifact.project.sprites.sumOf { it.blocks.size }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = DeepPlumBg,
                                border = BorderStroke(1.dp, OutlinePurple.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Extension, contentDescription = null, tint = AccentMint, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = ".Nexttrobat • ${artifact.project.name} (${artifact.project.sprites.size} спр., $totalBlocks бл.)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = AccentMint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Button(
                                            onClick = { onApplyNexttrobat(artifact.project) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = CardPurple, contentColor = TextWhite),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp)
                                                .testTag("klari_apply_nexttrobat_button")
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (hasActiveProject) "Вставить .Nexttrobat" else "Создать .Nexttrobat",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onCopyCode(artifact.rawJson) },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Копировать .Nexttrobat", tint = TextWhite, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KlariSettingsContent(
    config: KlariConfig,
    availableModels: List<OpenCodeModelInfo>,
    isLoadingModels: Boolean,
    onRefreshModels: () -> Unit,
    onBack: (() -> Unit)? = null,
    onSave: (modelId: String, instruction: String, apiKey: String) -> Unit
) {
    var modelId by remember(config.selectedModelId) { mutableStateOf(config.selectedModelId) }
    var customInstruction by remember(config.customInstruction) { mutableStateOf(config.customInstruction) }
    var customApiKey by remember(config.customApiKey) { mutableStateOf(config.customApiKey) }
    var showApiKey by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .padding(bottom = 24.dp)
            .testTag("klari_settings_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KlariCloudCharacter(size = 38.dp, animateBobbing = false)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Настройки Клари (OpenCode)",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
            }
            if (onBack != null) {
                OutlinedButton(onClick = onBack, shape = RoundedCornerShape(14.dp)) {
                    Text("Назад", color = TextWhite)
                }
            }
        }

        // OpenCode models section
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Бесплатные модели OpenCode",
                style = MaterialTheme.typography.titleMedium,
                color = AccentCyan
            )
            OutlinedButton(
                onClick = onRefreshModels,
                enabled = !isLoadingModels,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("klari_refresh_models_button")
            ) {
                if (isLoadingModels) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = AccentCyan)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(4.dp))
                Text("Обновить", style = MaterialTheme.typography.labelMedium, color = TextWhite)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            availableModels.forEach { m ->
                val selected = modelId == m.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) CardPurple else SurfaceElevated,
                    border = BorderStroke(1.dp, if (selected) AccentCyan else OutlinePurple.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { modelId = m.id }
                ) {
                    Text(
                        text = m.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        OutlinedTextField(
            value = modelId,
            onValueChange = { if (it.length <= 120) modelId = it },
            label = { Text("ID модели OpenCode") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentCyan,
                unfocusedBorderColor = OutlinePurple,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("klari_model_input")
        )

        OutlinedTextField(
            value = customInstruction,
            onValueChange = { if (it.length <= 2000) customInstruction = it },
            label = { Text("Кастомная инструкция для Клари") },
            placeholder = { Text("Например: Всегда добавляй неоновую графику, звук и 3 уровня...") },
            minLines = 3,
            maxLines = 5,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentCyan,
                unfocusedBorderColor = OutlinePurple,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("klari_custom_instruction_input")
        )

        OutlinedTextField(
            value = customApiKey,
            onValueChange = { if (it.length <= 256) customApiKey = it },
            label = { Text("Свой API ключ OpenCode (необязательно)") },
            placeholder = { Text("Пусто = бесплатный доступ OpenCode Zen") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null, tint = AccentCyan) },
            trailingIcon = {
                IconButton(onClick = { showApiKey = !showApiKey }) {
                    Icon(
                        imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showApiKey) "Скрыть ключ" else "Показать ключ",
                        tint = TextLavender
                    )
                }
            },
            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentCyan,
                unfocusedBorderColor = OutlinePurple,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("klari_api_key_input")
        )

        Text(
            text = "По умолчанию Клари использует бесплатные модели OpenCode Zen без ключа. Ключ хранится только локально на вашем устройстве.",
            style = MaterialTheme.typography.bodySmall,
            color = TextLavender
        )

        Button(
            onClick = { onSave(modelId, customInstruction, customApiKey) },
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = DeepPlumDark),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("klari_save_settings_button")
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Сохранить настройки Клари", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

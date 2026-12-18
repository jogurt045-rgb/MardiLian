package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ProjectData
import com.example.model.ProjectTemplates
import com.example.ui.components.ExportProjectSheet
import com.example.ui.components.HtmlGamePlayer
import com.example.ui.components.KlariCloudFab
import com.example.ui.components.PublishGameSheet
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.CardPurple
import com.example.ui.theme.DeepPlumBg
import com.example.ui.theme.DeepPlumDark
import com.example.ui.theme.GoogleSansFontFamily
import com.example.ui.theme.OutlinePurple
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextWhite
import com.example.viewmodel.PublishUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HtmlGameEditorScreen(
    project: ProjectData,
    publishState: PublishUiState,
    isGuestMode: Boolean = false,
    onSignInWithGoogle: () -> Unit = {},
    onBack: () -> Unit,
    onSaveProject: (ProjectData) -> Unit,
    onPublishGame: (ProjectData, title: String, desc: String) -> Unit,
    onResetPublishState: () -> Unit,
    onFeedback: (String) -> Unit,
    onOpenKlari: () -> Unit = {}
) {
    var workingName by remember(project.id) { mutableStateOf(project.name) }
    var workingHtml by remember(project.id) {
        mutableStateOf(project.htmlCode.ifBlank { ProjectTemplates.htmlTemplates.first().code })
    }
    LaunchedEffect(project.htmlCode) {
        if (project.htmlCode.isNotBlank() && project.htmlCode != workingHtml) {
            workingHtml = project.htmlCode
        }
    }
    var showPreview by remember { mutableStateOf(false) }
    var reloadToken by remember { mutableIntStateOf(0) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showPublishSheet by remember { mutableStateOf(false) }

    fun currentSnapshot(): ProjectData = project.copy(
        name = workingName.trim().take(60).ifBlank { "HTML5 Game" },
        htmlCode = workingHtml.take(100_000)
    )

    BackHandler {
        onSaveProject(currentSnapshot())
        onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepPlumBg, DeepPlumDark)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = {
                        onSaveProject(currentSnapshot())
                        onBack()
                    },
                    modifier = Modifier.testTag("html_editor_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                OutlinedTextField(
                    value = workingName,
                    onValueChange = { if (it.length <= 60) workingName = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentCyan,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showTemplatesSheet = true },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .testTag("html_templates_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "HTML Templates", tint = AccentCyan)
                }
                IconButton(
                    onClick = {
                        onSaveProject(currentSnapshot())
                        showExportSheet = true
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .testTag("html_export_button")
                ) {
                    Icon(Icons.Rounded.Archive, contentDescription = "Export project", tint = AccentCyan)
                }
                IconButton(
                    onClick = {
                        onSaveProject(currentSnapshot())
                        onResetPublishState()
                        showPublishSheet = true
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .testTag("html_publish_button")
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = "Publish to community", tint = AccentMint)
                }
                IconButton(
                    onClick = {
                        onSaveProject(currentSnapshot())
                        onFeedback("Saved HTML5 project")
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(CardPurple)
                        .testTag("html_save_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = "Save", tint = Color.White)
                }
            }
        }

        // Mode switcher: Code vs Play Live Preview
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (!showPreview) CardPurple else SurfaceElevated,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showPreview = false }
                    .testTag("html_code_tab")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("HTML/CSS/JS", color = TextWhite, fontWeight = FontWeight.SemiBold)
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (showPreview) AccentMint else SurfaceElevated,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        onSaveProject(currentSnapshot())
                        reloadToken++
                        showPreview = true
                    }
                    .testTag("html_preview_tab")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (showPreview) DeepPlumDark else AccentMint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Play Live",
                        color = if (showPreview) DeepPlumDark else TextWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (showPreview) {
                IconButton(
                    onClick = { reloadToken++ },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Restart HTML game", tint = AccentCyan)
                }
            }

            KlariCloudFab(
                onClick = {
                    onSaveProject(currentSnapshot())
                    onOpenKlari()
                },
                compact = true
            )
        }

        Spacer(Modifier.height(8.dp))

        if (showPreview) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0E091F),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                HtmlGamePlayer(
                    htmlCode = workingHtml,
                    reloadToken = reloadToken,
                    interactive = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("html_live_player")
                )
            }
        } else {
            // Quick snippet chips for easy phone editing
            val snippets = listOf(
                "+ Canvas" to "\n<canvas id=\"c\"></canvas>",
                "+ Loop" to "\nfunction loop(){\n  requestAnimationFrame(loop);\n}\nloop();",
                "+ Touch" to "\naddEventListener('pointerdown', e => {\n  console.log(e.clientX, e.clientY);\n});",
                "+ Score HUD" to "\n<div style=\"position:fixed;top:12px;left:12px;color:#fff;font-weight:800\">SCORE: 0</div>"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                snippets.forEach { (label, code) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceContainerHigh,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (workingHtml.length + code.length <= 100_000) {
                                    workingHtml += code
                                }
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = AccentCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF120C27),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                val codeScroll = rememberScrollState()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(codeScroll)
                        .padding(14.dp)
                ) {
                    BasicTextField(
                        value = workingHtml,
                        onValueChange = { if (it.length <= 100_000) workingHtml = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = GoogleSansFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = Color(0xFFE2E8F0)
                        ),
                        cursorBrush = SolidColor(AccentCyan),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("html_code_editor_input")
                    )
                }
            }
        }
    }

    if (showTemplatesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTemplatesSheet = false },
            containerColor = SurfaceElevated,
            contentColor = TextWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("HTML5 Starter Games", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
                Text(
                    text = "Pick a ready-to-play HTML5 Canvas template and customize it!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextLavender
                )
                ProjectTemplates.htmlTemplates.forEach { tpl ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                workingHtml = tpl.code
                                showTemplatesSheet = false
                                onFeedback("Loaded \"${tpl.title}\"")
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(tpl.title, style = MaterialTheme.typography.titleMedium, color = TextWhite)
                            Text(
                                text = tpl.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextLavender,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showExportSheet) {
        ExportProjectSheet(
            project = currentSnapshot(),
            onDismiss = { showExportSheet = false },
            onFeedback = onFeedback
        )
    }

    if (showPublishSheet) {
        PublishGameSheet(
            project = currentSnapshot(),
            publishState = publishState,
            isGuestMode = isGuestMode,
            onSignInWithGoogle = onSignInWithGoogle,
            onDismiss = {
                showPublishSheet = false
                onResetPublishState()
            },
            onPublish = { title, desc ->
                val snap = currentSnapshot()
                onSaveProject(snap)
                onPublishGame(snap, title, desc)
            }
        )
    }
}

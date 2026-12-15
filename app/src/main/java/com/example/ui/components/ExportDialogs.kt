package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.export.ProjectPackager
import com.example.model.ProjectData
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.CardPurple
import com.example.ui.theme.DeepPlumDark
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportProjectSheet(
    project: ProjectData,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    var lastExportNote by remember { mutableStateOf<String?>(null) }

    val saveNexttrobatLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            runCatching {
                ProjectPackager.exportNexttrobatToUri(context, uri, project)
            }.onSuccess {
                val msg = "Saved ${ProjectPackager.safeFileSlug(project.name)}.Nexttrobat"
                lastExportNote = msg
                onFeedback(msg)
            }.onFailure { err ->
                onFeedback("Export failed: ${err.localizedMessage}")
            }
        }
    }

    val saveApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        if (uri != null) {
            runCatching {
                ProjectPackager.exportApkBundleToUri(context, uri, project)
            }.onSuccess {
                val msg = "Saved ${ProjectPackager.safeFileSlug(project.name)}.apk package"
                lastExportNote = msg
                onFeedback(msg)
            }.onFailure { err ->
                onFeedback("APK export failed: ${err.localizedMessage}")
            }
        }
    }

    fun shareFile(isApk: Boolean) {
        runCatching {
            val result = if (isApk) {
                ProjectPackager.exportApkBundleToCache(context, project)
            } else {
                ProjectPackager.exportNexttrobatToCache(context, project)
            }
            val file = requireNotNull(result.cacheFile)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val mime = if (isApk) "application/vnd.android.package-archive" else "application/octet-stream"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, result.fileName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share ${result.fileName}"))
            lastExportNote = "Ready: ${result.fileName} (${result.sizeBytes} bytes)"
        }.onFailure { err ->
            onFeedback("Share failed: ${err.localizedMessage}")
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        contentColor = TextWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Export \"${project.name}\"",
                style = MaterialTheme.typography.headlineMedium,
                color = TextWhite
            )
            Text(
                text = "Package your ${project.dimension} game as a Pocket Next studio file (.Nexttrobat) or an Android APK bundle.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextLavender
            )

            // .Nexttrobat Section
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Archive,
                            contentDescription = null,
                            tint = AccentCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ".Nexttrobat Project File",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            Text(
                                text = "Portable archive with sprites, scripts & scene data. Can be re-imported anytime.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextLavender
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val fileName = "${ProjectPackager.safeFileSlug(project.name)}.Nexttrobat"
                                saveNexttrobatLauncher.launch(fileName)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_nexttrobat_save")
                        ) {
                            Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save")
                        }
                        OutlinedButton(
                            onClick = { shareFile(isApk = false) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_nexttrobat_share")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share", color = TextWhite)
                        }
                    }
                }
            }

            // .APK Section
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Android,
                            contentDescription = null,
                            tint = AccentMint,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Android APK Package (.apk)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            Text(
                                text = "Generates an unsigned .apk game bundle (Manifest + assets/project.json) ready for signing with apksigner.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextLavender
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val fileName = "${ProjectPackager.safeFileSlug(project.name)}.apk"
                                saveApkLauncher.launch(fileName)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentMint, contentColor = DeepPlumDark),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_apk_save")
                        ) {
                            Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Build APK", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { shareFile(isApk = true) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_apk_share")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = AccentMint, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share", color = TextWhite)
                        }
                    }
                }
            }

            if (lastExportNote != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DeepPlumDark, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AccentMint, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = lastExportNote!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

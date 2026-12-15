package com.example.ui.components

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ProjectData
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.CardPurple
import com.example.ui.theme.DeepPlumDark
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.OutlinePurple
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextWhite
import com.example.viewmodel.PublishUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublishGameSheet(
    project: ProjectData,
    publishState: PublishUiState,
    isGuestMode: Boolean = false,
    onSignInWithGoogle: () -> Unit = {},
    onDismiss: () -> Unit,
    onPublish: (title: String, description: String) -> Unit
) {
    var title by remember(project.id) { mutableStateOf(project.name) }
    var description by remember(project.id) { mutableStateOf("") }
    val isBusy = publishState is PublishUiState.CheckingAi || publishState is PublishUiState.Publishing

    ModalBottomSheet(
        onDismissRequest = { if (!isBusy) onDismiss() },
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Publish to Community",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextWhite
                )
            }

            if (isGuestMode) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Guest Mode is Offline",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite
                        )
                        Text(
                            text = "Sign in with Google to run AI safety moderation and publish your game to the live Community feed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextLavender
                        )
                    }
                }
                Button(
                    onClick = {
                        onDismiss()
                        onSignInWithGoogle()
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("publish_guest_sign_in_button")
                ) {
                    Text("Sign in with Google", style = MaterialTheme.typography.titleMedium)
                }
                return@Column
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = AccentMint)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "AI Moderation checks title, sprites, and all text blocks for 18+, profanity, and insults before publishing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextLavender
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 60) title = it },
                label = { Text("Game title") },
                enabled = !isBusy,
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = OutlinePurple,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 200) description = it },
                label = { Text("Short description (optional)") },
                placeholder = { Text("Tap the sprite to earn points!") },
                enabled = !isBusy,
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = OutlinePurple,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_description_input")
            )

            when (publishState) {
                is PublishUiState.CheckingAi -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DeepPlumDark, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = AccentCyan, strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("AI Moderator is checking your game...", color = TextWhite)
                    }
                }

                is PublishUiState.Publishing -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DeepPlumDark, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = AccentMint, strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Approved! Publishing to Community feed...", color = AccentMint)
                    }
                }

                is PublishUiState.Rejected -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ErrorCoral.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Block, contentDescription = null, tint = ErrorCoral)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Blocked by AI Moderation",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ErrorCoral
                                )
                            }
                            if (publishState.categories.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = publishState.categories.joinToString(" • "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ErrorCoral
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = publishState.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextWhite
                            )
                        }
                    }
                }

                is PublishUiState.Error -> {
                    Text(
                        text = publishState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ErrorCoral
                    )
                }

                is PublishUiState.Success -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AccentMint.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AccentMint)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Published to Community!", color = AccentMint, fontWeight = FontWeight.Bold)
                                Text(publishState.summary, style = MaterialTheme.typography.bodyMedium, color = TextWhite)
                            }
                        }
                    }
                }

                PublishUiState.Idle -> Unit
            }

            if (publishState is PublishUiState.Success) {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentMint, contentColor = DeepPlumDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = { onPublish(title, description) },
                    enabled = !isBusy && title.isNotBlank(),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("confirm_publish_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Check with AI & Publish", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

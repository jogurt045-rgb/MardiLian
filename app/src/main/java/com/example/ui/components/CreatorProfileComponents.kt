package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CommunityGameData
import com.example.model.CommunityPostData
import com.example.model.CreatorProfileData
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

@Composable
fun TikTokCreatorProfileView(
    profile: CreatorProfileData,
    creatorGames: List<CommunityGameData>,
    creatorPosts: List<CommunityPostData>,
    localProjectsCount: Int?,
    isOwnProfile: Boolean,
    isGuestMode: Boolean,
    isFollowing: Boolean,
    onToggleFollow: () -> Unit,
    onEditProfile: () -> Unit,
    onPlayGame: (CommunityGameData) -> Unit,
    onSignInWithGoogle: () -> Unit = {},
    onExitGuestMode: () -> Unit = {},
    onSignOut: () -> Unit = {},
    bottomPadding: androidx.compose.ui.unit.Dp = 110.dp
) {
    var selectedSection by remember { mutableIntStateOf(0) }
    val totalLikes = creatorGames.sumOf { it.likesCount } + profile.totalLikesCount

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tiktok_creator_profile"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(3.dp, AccentCyan, CircleShape)
                        .padding(4.dp)
                ) {
                    ProjectThumbnail(
                        thumbnailKey = profile.avatarKey,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = profile.displayName,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = TextWhite,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "@${profile.handle}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AccentCyan
                )
                if (profile.bio.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextLavender,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(10.dp))

                // TikTok 3-stat row
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileStatColumn(count = profile.followingCount, label = "Following")
                        ProfileStatColumn(count = profile.followersCount, label = "Followers")
                        ProfileStatColumn(count = totalLikes, label = "Likes")
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (isOwnProfile) {
                    if (isGuestMode) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (localProjectsCount != null) {
                                Text(
                                    text = "Offline Local Mode • $localProjectsCount Local Projects",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AccentCyan,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Button(
                                onClick = onSignInWithGoogle,
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("profile_google_sign_in_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Sign in with Google", style = MaterialTheme.typography.titleMedium)
                            }
                            OutlinedButton(
                                onClick = onExitGuestMode,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("exit_guest_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = TextLavender)
                                Spacer(Modifier.width(8.dp))
                                Text("Exit Guest Mode", color = TextWhite, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onEditProfile,
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Profile")
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = ErrorCoral)
                                Spacer(Modifier.width(6.dp))
                                Text("Sign Out", color = ErrorCoral)
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFollowing) SurfaceElevated else Color(0xFFF43F5E),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("follow_creator_button")
                    ) {
                        if (!isFollowing) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isFollowing) "Following" else "Follow",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Section tabs: Games | Posts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selectedSection == 0) CardPurple else SurfaceElevated,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selectedSection = 0 }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Games (${creatorGames.size})", color = TextWhite, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selectedSection == 1) CardPurple else SurfaceElevated,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selectedSection = 1 }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Posts (${creatorPosts.size})", color = TextWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (selectedSection == 0) {
            if (creatorGames.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No published games yet.",
                            color = TextLavender,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(creatorGames, key = { it.id }) { game ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onPlayGame(game) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .padding(3.dp)
                            ) {
                                ProjectThumbnail(
                                    thumbnailKey = game.thumbnailKey,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = game.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${game.dimension} • ${game.playsCount} plays • ${game.likesCount} likes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AccentCyan
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(AccentMint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = DeepPlumDark)
                            }
                        }
                    }
                }
            }
        } else {
            if (creatorPosts.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No community posts yet.",
                            color = TextLavender,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(creatorPosts, key = { it.id }) { post ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(post.text, color = TextWhite, style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color(0xFFF43F5E), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${post.likesCount} • ${post.commentsCount} comments", style = MaterialTheme.typography.labelSmall, color = TextLavender)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatColumn(count: Long, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold),
            color = TextWhite
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextLavender
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileSheet(
    profile: CreatorProfileData,
    onDismiss: () -> Unit,
    onSave: (displayName: String, handle: String, bio: String, avatarKey: String) -> Unit
) {
    var displayName by remember(profile.userId) { mutableStateOf(profile.displayName) }
    var handle by remember(profile.userId) { mutableStateOf(profile.handle) }
    var bio by remember(profile.userId) { mutableStateOf(profile.bio) }
    var avatarKey by remember(profile.userId) { mutableStateOf(profile.avatarKey) }

    val avatars = listOf("seal", "rocket", "star", "gem", "guinea_pig", "cube")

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Edit Creator Profile", style = MaterialTheme.typography.headlineMedium, color = TextWhite)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                avatars.forEach { key ->
                    val selected = avatarKey == key
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) AccentCyan else OutlinePurple,
                                shape = CircleShape
                            )
                            .clickable { avatarKey = key }
                    ) {
                        ProjectThumbnail(thumbnailKey = key, modifier = Modifier.fillMaxSize())
                    }
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { if (it.length <= 40) displayName = it },
                label = { Text("Display name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = OutlinePurple,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = handle,
                onValueChange = { if (it.length <= 30) handle = it },
                label = { Text("@handle") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = OutlinePurple,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.length <= 200) bio = it },
                label = { Text("Bio") },
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = OutlinePurple,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onSave(displayName, handle, bio, avatarKey) },
                enabled = displayName.isNotBlank(),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Save Profile", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

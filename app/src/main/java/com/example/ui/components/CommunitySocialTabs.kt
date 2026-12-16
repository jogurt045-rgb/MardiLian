package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ChatMessageData
import com.example.model.CommunityGameData
import com.example.model.CommunityPostData
import com.example.model.PostCommentData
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
import com.example.viewmodel.UiState

@Composable
fun CommunityPostsTab(
    postsState: UiState<List<CommunityPostData>>,
    games: List<CommunityGameData>,
    likedPostIds: Set<String>,
    currentUserId: String,
    isGuestMode: Boolean,
    isBusy: Boolean,
    onSignInClick: () -> Unit,
    onOpenAuthor: (authorId: String, authorName: String, avatarKey: String) -> Unit,
    onTogglePostLike: (String) -> Unit,
    onOpenComments: (CommunityPostData) -> Unit,
    onPlayAttachedGame: (CommunityGameData) -> Unit,
    onDeletePost: (String) -> Unit,
    onCreatePost: (text: String, attachedGame: CommunityGameData?, onDone: () -> Unit) -> Unit
) {
    var showComposer by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 112.dp)
            .testTag("community_posts_tab")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = AccentMint, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("AI-Moderated Creator Posts", style = MaterialTheme.typography.titleMedium, color = TextWhite)
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardPurple,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        if (isGuestMode) onSignInClick() else showComposer = true
                    }
                    .testTag("new_post_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isGuestMode) "Sign in to Post" else "Post", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        when (postsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(postsState.message, color = ErrorCoral)
                }
            }

            is UiState.Success -> {
                val posts = postsState.data
                if (posts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No creator posts yet. Share an update or attach a playable game!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextLavender
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(posts, key = { it.id }) { post ->
                            val isLiked = post.id in likedPostIds
                            val linkedGame = remember(post.attachedGameId, games) {
                                if (post.attachedGameId.isBlank()) null
                                else games.firstOrNull { it.id == post.attachedGameId }
                            }
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = SurfaceElevated,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    onOpenAuthor(post.authorId, post.authorName, post.authorAvatarKey)
                                                }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White)
                                                    .padding(2.dp)
                                            ) {
                                                ProjectThumbnail(
                                                    thumbnailKey = post.authorAvatarKey,
                                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text(post.authorName, color = TextWhite, fontWeight = FontWeight.Bold)
                                                Text("View Creator Profile", style = MaterialTheme.typography.labelSmall, color = AccentCyan)
                                            }
                                        }

                                        if (!isGuestMode && post.authorId == currentUserId) {
                                            IconButton(onClick = { onDeletePost(post.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete post", tint = ErrorCoral)
                                            }
                                        }
                                    }

                                    Text(post.text, style = MaterialTheme.typography.bodyLarge, color = TextWhite)

                                    if (post.attachedGameName.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = SurfaceContainerHigh,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable(enabled = linkedGame != null) {
                                                    if (linkedGame != null) onPlayAttachedGame(linkedGame)
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                    Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = AccentCyan)
                                                    Spacer(Modifier.width(10.dp))
                                                    Column {
                                                        Text(
                                                            text = post.attachedGameName,
                                                            color = TextWhite,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${post.attachedGameDimension.ifBlank { "Game" }} • Tap to play",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = AccentMint
                                                        )
                                                    }
                                                }
                                                if (linkedGame != null) {
                                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play game", tint = AccentMint)
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onTogglePostLike(post.id) }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = "Like post",
                                                tint = if (isLiked) Color(0xFFF43F5E) else TextLavender,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("${post.likesCount}", color = TextWhite)
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onOpenComments(post) }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                                contentDescription = "Comments",
                                                tint = AccentCyan,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("${post.commentsCount} comments", color = TextWhite)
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

    if (showComposer) {
        CreatePostSheet(
            games = games,
            isBusy = isBusy,
            onDismiss = { showComposer = false },
            onSubmit = { text, attached ->
                onCreatePost(text, attached) {
                    showComposer = false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePostSheet(
    games: List<CommunityGameData>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, CommunityGameData?) -> Unit
) {
    var postText by remember { mutableStateOf("") }
    var selectedGame by remember { mutableStateOf<CommunityGameData?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Create Community Post", style = MaterialTheme.typography.headlineMedium, color = TextWhite)

            OutlinedTextField(
                value = postText,
                onValueChange = { if (it.length <= 500) postText = it },
                label = { Text("Share an idea, devlog, or challenge...") },
                maxLines = 4,
                enabled = !isBusy,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = OutlinePurple,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (games.isNotEmpty()) {
                Text("Attach a Playable Game (Optional)", style = MaterialTheme.typography.labelLarge, color = TextLavender)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    games.take(8).forEach { game ->
                        val chosen = selectedGame?.id == game.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (chosen) CardPurple else SurfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedGame = if (chosen) null else game }
                        ) {
                            Text(
                                text = "${game.name} (${game.dimension})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (chosen) Color.White else TextLavender,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onSubmit(postText, selectedGame) },
                enabled = !isBusy && postText.isNotBlank(),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Checking with AI...")
                } else {
                    Text("Check with AI & Publish Post")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostCommentsSheet(
    post: CommunityPostData,
    comments: List<PostCommentData>,
    isGuestMode: Boolean,
    isBusy: Boolean,
    onSignInClick: () -> Unit,
    onAddComment: (String, onDone: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf("") }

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
            Text("Comments on ${post.authorName}'s Post", style = MaterialTheme.typography.titleLarge, color = TextWhite)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (comments.isEmpty()) {
                    item {
                        Text("No comments yet. Be the first!", color = TextLavender)
                    }
                } else {
                    items(comments, key = { it.id }) { comment ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(comment.authorName, color = AccentCyan, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                Spacer(Modifier.height(2.dp))
                                Text(comment.text, color = TextWhite, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            if (isGuestMode) {
                Button(
                    onClick = {
                        onDismiss()
                        onSignInClick()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sign in with Google to comment")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 300) draft = it },
                        placeholder = { Text("Write a friendly comment...") },
                        singleLine = true,
                        enabled = !isBusy,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = OutlinePurple,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = !isBusy && draft.isNotBlank(),
                        onClick = {
                            onAddComment(draft) { draft = "" }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(CardPurple)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send comment", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun CommunityLoungeChatTab(
    chatState: UiState<List<ChatMessageData>>,
    currentUserId: String,
    isGuestMode: Boolean,
    isBusy: Boolean,
    onSignInClick: () -> Unit,
    onOpenAuthor: (authorId: String, authorName: String, avatarKey: String) -> Unit,
    onSendMessage: (text: String, replyToAuthor: String, onDone: () -> Unit) -> Unit,
    onDeleteMessage: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 112.dp, bottom = 104.dp)
            .testTag("community_chat_tab")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = AccentMint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Creator Lounge Chat (AI Moderated)", style = MaterialTheme.typography.titleMedium, color = TextWhite)
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (chatState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.align(Alignment.Center))
                }

                is UiState.Error -> {
                    Text(chatState.message, color = ErrorCoral, modifier = Modifier.align(Alignment.Center).padding(20.dp))
                }

                is UiState.Success -> {
                    val messages = chatState.data
                    if (messages.isEmpty()) {
                        Text(
                            text = "Say hello to other creators!",
                            color = TextLavender,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                val isSelf = !isGuestMode && msg.authorId == currentUserId
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isSelf) CardPurple.copy(alpha = 0.75f) else SurfaceElevated,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        onOpenAuthor(msg.authorId, msg.authorName, msg.authorAvatarKey)
                                                    }
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White)
                                                        .padding(2.dp)
                                                ) {
                                                    ProjectThumbnail(
                                                        thumbnailKey = msg.authorAvatarKey,
                                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Text(msg.authorName, color = AccentCyan, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                            }
                                            Row {
                                                IconButton(
                                                    onClick = { replyTarget = msg.authorName },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = "Reply", tint = TextLavender, modifier = Modifier.size(18.dp))
                                                }
                                                if (isSelf) {
                                                    IconButton(
                                                        onClick = { onDeleteMessage(msg.id) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete message", tint = ErrorCoral, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                        if (msg.replyToAuthor.isNotBlank()) {
                                            Text(
                                                text = "Replying to @${msg.replyToAuthor}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AccentMint
                                            )
                                        }
                                        Text(msg.text, color = TextWhite, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isGuestMode) {
            Button(
                onClick = onSignInClick,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(48.dp)
            ) {
                Text("Sign in with Google to Join Lounge Chat")
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                if (replyTarget.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceContainerHigh, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Replying to @$replyTarget", style = MaterialTheme.typography.labelMedium, color = AccentCyan)
                        IconButton(onClick = { replyTarget = "" }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel reply", tint = TextLavender, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 300) draft = it },
                        placeholder = { Text("Message MardiLian lounge...") },
                        singleLine = true,
                        enabled = !isBusy,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = OutlinePurple,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = !isBusy && draft.isNotBlank(),
                        onClick = {
                            onSendMessage(draft, replyTarget) {
                                draft = ""
                                replyTarget = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(CardPurple)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiModerationService
import com.example.ai.KlariChatMessage
import com.example.ai.KlariCodeExtractor
import com.example.ai.KlariConfig
import com.example.ai.KlariOpenCodeService
import com.example.ai.KlariOutputMode
import com.example.ai.KlariPreferencesStore
import com.example.ai.ModerationOutcome
import com.example.ai.OpenCodeModelInfo
import com.example.data.LocalGuestStore
import com.example.data.ProjectRepository
import com.example.model.ChatMessageData
import com.example.model.CommunityGameData
import com.example.model.CommunityPostData
import com.example.model.CreatorProfileData
import com.example.model.PostCommentData
import com.example.model.ProjectData
import com.example.model.ProjectDimension
import com.example.model.ProjectTemplates
import com.example.model.SpriteData
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface PublishUiState {
    data object Idle : PublishUiState
    data object CheckingAi : PublishUiState
    data object Publishing : PublishUiState
    data class Success(val summary: String) : PublishUiState
    data class Rejected(val reason: String, val categories: List<String>) : PublishUiState
    data class Error(val message: String) : PublishUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class PocketNextViewModel(
    private val repository: ProjectRepository?,
    private val currentUserId: String,
    val isGuestMode: Boolean = false,
    private val guestStore: LocalGuestStore? = null,
    private val moderationService: AiModerationService = AiModerationService(),
    private val klariPrefs: KlariPreferencesStore? = null,
    private val klariService: KlariOpenCodeService = KlariOpenCodeService()
) : ViewModel() {

    private var seedAttempted = false
    private var communitySeedAttempted = false
    private var profileEnsureAttempted = false

    val projectsState: StateFlow<UiState<List<ProjectData>>> =
        if (isGuestMode && guestStore != null) {
            guestStore.projects
                .map<List<ProjectData>, UiState<List<ProjectData>>> { UiState.Success(it) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Success(guestStore.projects.value)
                )
        } else if (repository != null) {
            repository.observeProjects(currentUserId)
                .map<List<ProjectData>, UiState<List<ProjectData>>> { list ->
                    if (list.isEmpty() && !seedAttempted) {
                        seedAttempted = true
                        viewModelScope.launch {
                            repository.seedStarterProjects(currentUserId)
                        }
                    }
                    UiState.Success(list)
                }
                .catch { error ->
                    val rootError = unwrapFirestoreError(error)
                    Log.w(TAG, "Error observing projects", rootError)
                    emit(UiState.Error(rootError.message ?: "Failed to load projects"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        } else {
            MutableStateFlow<UiState<List<ProjectData>>>(UiState.Error("Storage unavailable")).asStateFlow()
        }

    val communityGamesState: StateFlow<UiState<List<CommunityGameData>>> =
        if (isGuestMode && guestStore != null) {
            guestStore.showcaseGames
                .map<List<CommunityGameData>, UiState<List<CommunityGameData>>> { UiState.Success(it) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Success(guestStore.showcaseGames.value)
                )
        } else if (repository != null) {
            repository.observeCommunityGames()
                .map<List<CommunityGameData>, UiState<List<CommunityGameData>>> { list ->
                    if (list.isEmpty() && !communitySeedAttempted) {
                        communitySeedAttempted = true
                        val authorName = currentAuthDisplayName()
                        viewModelScope.launch {
                            repository.seedCommunityShowcaseIfEmpty(currentUserId, authorName)
                        }
                    }
                    UiState.Success(list)
                }
                .catch { error ->
                    val rootError = unwrapFirestoreError(error)
                    Log.w(TAG, "Error observing community games", rootError)
                    emit(UiState.Error(rootError.message ?: "Failed to load community feed"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        } else {
            MutableStateFlow<UiState<List<CommunityGameData>>>(UiState.Success(emptyList())).asStateFlow()
        }

    val creatorProfiles: StateFlow<List<CreatorProfileData>> =
        if (isGuestMode && guestStore != null) {
            guestStore.creatorProfiles
        } else if (repository != null) {
            repository.observeCreatorProfiles()
                .map { profiles ->
                    if (!profileEnsureAttempted && profiles.none { it.userId == currentUserId }) {
                        profileEnsureAttempted = true
                        viewModelScope.launch {
                            repository.ensureCreatorProfile(currentUserId, currentAuthDisplayName())
                        }
                    }
                    profiles
                }
                .catch { error ->
                    val rootError = unwrapFirestoreError(error)
                    Log.w(TAG, "Error observing creator profiles", rootError)
                    emit(emptyList())
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = emptyList()
                )
        } else {
            MutableStateFlow<List<CreatorProfileData>>(emptyList()).asStateFlow()
        }

    val communityPostsState: StateFlow<UiState<List<CommunityPostData>>> =
        if (isGuestMode && guestStore != null) {
            guestStore.posts
                .map<List<CommunityPostData>, UiState<List<CommunityPostData>>> { UiState.Success(it) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Success(guestStore.posts.value)
                )
        } else if (repository != null) {
            repository.observeCommunityPosts()
                .map<List<CommunityPostData>, UiState<List<CommunityPostData>>> { UiState.Success(it) }
                .catch { error ->
                    val rootError = unwrapFirestoreError(error)
                    Log.w(TAG, "Error observing community posts", rootError)
                    emit(UiState.Error(rootError.message ?: "Failed to load posts"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        } else {
            MutableStateFlow<UiState<List<CommunityPostData>>>(UiState.Success(emptyList())).asStateFlow()
        }

    val chatMessagesState: StateFlow<UiState<List<ChatMessageData>>> =
        if (isGuestMode && guestStore != null) {
            guestStore.chatMessages
                .map<List<ChatMessageData>, UiState<List<ChatMessageData>>> { UiState.Success(it) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Success(guestStore.chatMessages.value)
                )
        } else if (repository != null) {
            repository.observeCommunityChat()
                .map<List<ChatMessageData>, UiState<List<ChatMessageData>>> { UiState.Success(it) }
                .catch { error ->
                    val rootError = unwrapFirestoreError(error)
                    Log.w(TAG, "Error observing community chat", rootError)
                    emit(UiState.Error(rootError.message ?: "Failed to load chat"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        } else {
            MutableStateFlow<UiState<List<ChatMessageData>>>(UiState.Success(emptyList())).asStateFlow()
        }

    private val _activePostIdForComments = MutableStateFlow<String?>(null)
    val activePostIdForComments: StateFlow<String?> = _activePostIdForComments.asStateFlow()

    val activePostComments: StateFlow<List<PostCommentData>> =
        _activePostIdForComments
            .flatMapLatest { postId ->
                if (postId.isNullOrBlank()) {
                    flowOf(emptyList())
                } else if (isGuestMode && guestStore != null) {
                    guestStore.commentsByPost.map { it[postId].orEmpty() }
                } else if (repository != null) {
                    repository.observePostComments(postId).catch { error ->
                        val rootError = unwrapFirestoreError(error)
                        Log.w(TAG, "Error observing post comments", rootError)
                        emit(emptyList())
                    }
                } else {
                    flowOf(emptyList())
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val likedGameIds: StateFlow<Set<String>> =
        if (isGuestMode && guestStore != null) {
            guestStore.likedIds
        } else if (repository != null) {
            repository.observeLikedGameIds(currentUserId)
                .catch { error ->
                    unwrapFirestoreError(error)
                    emit(emptySet())
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())
        } else {
            MutableStateFlow<Set<String>>(emptySet()).asStateFlow()
        }

    val likedPostIds: StateFlow<Set<String>> =
        if (isGuestMode && guestStore != null) {
            guestStore.likedPostIds
        } else if (repository != null) {
            repository.observeLikedPostIds(currentUserId)
                .catch { error ->
                    unwrapFirestoreError(error)
                    emit(emptySet())
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())
        } else {
            MutableStateFlow<Set<String>>(emptySet()).asStateFlow()
        }

    val followingIds: StateFlow<Set<String>> =
        if (isGuestMode && guestStore != null) {
            guestStore.followingIds
        } else if (repository != null) {
            repository.observeFollowingIds(currentUserId)
                .catch { error ->
                    unwrapFirestoreError(error)
                    emit(emptySet())
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())
        } else {
            MutableStateFlow<Set<String>>(emptySet()).asStateFlow()
        }

    private val _publishState = MutableStateFlow<PublishUiState>(PublishUiState.Idle)
    val publishState: StateFlow<PublishUiState> = _publishState.asStateFlow()

    private val _socialActionBusy = MutableStateFlow(false)
    val socialActionBusy: StateFlow<Boolean> = _socialActionBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val fallbackKlariConfig = MutableStateFlow(KlariConfig())
    val klariConfig: StateFlow<KlariConfig> = klariPrefs?.config ?: fallbackKlariConfig.asStateFlow()

    private val _klariModels = MutableStateFlow(KlariOpenCodeService.DEFAULT_FREE_MODELS)
    val klariModels: StateFlow<List<OpenCodeModelInfo>> = _klariModels.asStateFlow()

    private val _klariModelsLoading = MutableStateFlow(false)
    val klariModelsLoading: StateFlow<Boolean> = _klariModelsLoading.asStateFlow()

    private val _klariThinking = MutableStateFlow(false)
    val klariThinking: StateFlow<Boolean> = _klariThinking.asStateFlow()

    private val _klariMessages = MutableStateFlow(
        listOf(
            KlariChatMessage(
                id = "klari_welcome",
                isUser = false,
                text = "Привет! Я Клари ☁️ Бесплатный ИИ-помощник на моделях OpenCode. Могу написать игру на HTML5 или собрать готовый проект .mardibat со спрайтами, джойстиком, кнопками и блоками! В настройках (⚙) можно добавить свою инструкцию и API ключ.",
                modelUsed = KlariConfig.DEFAULT_KLARI_MODEL
            )
        )
    )
    val klariMessages: StateFlow<List<KlariChatMessage>> = _klariMessages.asStateFlow()

    private fun unwrapFirestoreError(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    private fun currentAuthDisplayName(): String =
        Firebase.auth.currentUser?.displayName?.trim()?.take(40)?.ifBlank { null }
            ?: "MardiLian Creator"

    private fun currentProfileOrDefault(): CreatorProfileData? =
        creatorProfiles.value.firstOrNull { it.userId == currentUserId }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun postMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun resetPublishState() {
        _publishState.value = PublishUiState.Idle
    }

    fun openCommentsForPost(postId: String?) {
        _activePostIdForComments.value = postId
    }

    fun moderateAndPublishGame(
        project: ProjectData,
        title: String,
        description: String
    ) {
        if (isGuestMode || repository == null) {
            _publishState.value = PublishUiState.Error(
                "Sign in with Google to publish games to the live Community feed."
            )
            return
        }

        val cleanTitle = title.trim().take(60)
        val cleanDesc = description.trim().take(200)
        if (cleanTitle.isEmpty()) {
            _publishState.value = PublishUiState.Error("Enter a game title first.")
            return
        }

        viewModelScope.launch {
            _publishState.value = PublishUiState.CheckingAi
            when (val outcome = moderationService.moderateGame(cleanTitle, cleanDesc, project)) {
                is ModerationOutcome.Rejected -> {
                    _publishState.value = PublishUiState.Rejected(
                        reason = outcome.reason,
                        categories = outcome.flaggedCategories
                    )
                }

                is ModerationOutcome.Error -> {
                    _publishState.value = PublishUiState.Error(outcome.message)
                }

                is ModerationOutcome.Approved -> {
                    _publishState.value = PublishUiState.Publishing
                    val authorName = currentProfileOrDefault()?.displayName ?: currentAuthDisplayName()
                    val communityGame = CommunityGameData(
                        authorId = currentUserId,
                        authorName = authorName,
                        name = cleanTitle,
                        description = cleanDesc,
                        dimension = project.dimension,
                        thumbnailKey = project.thumbnailKey,
                        stageColorHex = project.stageColorHex,
                        sprites = project.sprites,
                        htmlCode = project.htmlCode,
                        moderationApproved = true,
                        moderationSummary = outcome.summary
                    )
                    repository.publishCommunityGame(communityGame)
                        .onSuccess {
                            _publishState.value = PublishUiState.Success(outcome.summary)
                            _statusMessage.value = "Published \"$cleanTitle\" to Community!"
                        }
                        .onFailure { err ->
                            _publishState.value = PublishUiState.Error(
                                err.localizedMessage ?: "Failed to publish game"
                            )
                        }
                }
            }
        }
    }

    fun moderateAndCreatePost(
        text: String,
        attachedGame: CommunityGameData?,
        onDone: () -> Unit = {}
    ) {
        if (isGuestMode || repository == null) {
            _statusMessage.value = "Sign in with Google to share community posts."
            return
        }
        val cleanText = text.trim().take(500)
        if (cleanText.isEmpty()) {
            _statusMessage.value = "Write something first."
            return
        }
        viewModelScope.launch {
            _socialActionBusy.value = true
            try {
                when (val outcome = moderationService.moderateTextContent("community post", cleanText)) {
                    is ModerationOutcome.Rejected -> {
                        _statusMessage.value = "Blocked by AI Moderation: ${outcome.reason}"
                    }

                    is ModerationOutcome.Error -> {
                        _statusMessage.value = outcome.message
                    }

                    is ModerationOutcome.Approved -> {
                        val profile = currentProfileOrDefault()
                        val post = CommunityPostData(
                            authorId = currentUserId,
                            authorName = profile?.displayName ?: currentAuthDisplayName(),
                            authorAvatarKey = profile?.avatarKey ?: "seal",
                            text = cleanText,
                            attachedGameId = attachedGame?.id.orEmpty(),
                            attachedGameName = attachedGame?.name.orEmpty(),
                            attachedGameDimension = attachedGame?.dimension.orEmpty(),
                            moderationApproved = true,
                            moderationSummary = outcome.summary
                        )
                        repository.createCommunityPost(post)
                            .onSuccess {
                                _statusMessage.value = "Post published!"
                                onDone()
                            }
                            .onFailure { err ->
                                _statusMessage.value = err.localizedMessage ?: "Failed to publish post"
                            }
                    }
                }
            } finally {
                _socialActionBusy.value = false
            }
        }
    }

    fun moderateAndAddComment(
        postId: String,
        text: String,
        onDone: () -> Unit = {}
    ) {
        if (isGuestMode || repository == null) {
            _statusMessage.value = "Sign in with Google to comment."
            return
        }
        val cleanText = text.trim().take(300)
        if (cleanText.isEmpty()) return
        viewModelScope.launch {
            _socialActionBusy.value = true
            try {
                when (val outcome = moderationService.moderateTextContent("comment", cleanText)) {
                    is ModerationOutcome.Rejected -> {
                        _statusMessage.value = "Comment blocked: ${outcome.reason}"
                    }

                    is ModerationOutcome.Error -> {
                        _statusMessage.value = outcome.message
                    }

                    is ModerationOutcome.Approved -> {
                        val profile = currentProfileOrDefault()
                        val comment = PostCommentData(
                            authorId = currentUserId,
                            authorName = profile?.displayName ?: currentAuthDisplayName(),
                            authorAvatarKey = profile?.avatarKey ?: "seal",
                            text = cleanText,
                            moderationApproved = true
                        )
                        repository.addPostComment(postId, comment)
                            .onSuccess { onDone() }
                            .onFailure { err ->
                                _statusMessage.value = err.localizedMessage ?: "Failed to post comment"
                            }
                    }
                }
            } finally {
                _socialActionBusy.value = false
            }
        }
    }

    fun moderateAndSendChat(
        text: String,
        replyToAuthor: String = "",
        onDone: () -> Unit = {}
    ) {
        if (isGuestMode || repository == null) {
            _statusMessage.value = "Sign in with Google to chat in the live Lounge."
            return
        }
        val cleanText = text.trim().take(300)
        if (cleanText.isEmpty()) return
        viewModelScope.launch {
            _socialActionBusy.value = true
            try {
                when (val outcome = moderationService.moderateTextContent("chat message", cleanText)) {
                    is ModerationOutcome.Rejected -> {
                        _statusMessage.value = "Message blocked: ${outcome.reason}"
                    }

                    is ModerationOutcome.Error -> {
                        _statusMessage.value = outcome.message
                    }

                    is ModerationOutcome.Approved -> {
                        val profile = currentProfileOrDefault()
                        val msg = ChatMessageData(
                            authorId = currentUserId,
                            authorName = profile?.displayName ?: currentAuthDisplayName(),
                            authorAvatarKey = profile?.avatarKey ?: "seal",
                            text = cleanText,
                            replyToAuthor = replyToAuthor.trim().take(40),
                            moderationApproved = true
                        )
                        repository.sendChatMessage(msg)
                            .onSuccess { onDone() }
                            .onFailure { err ->
                                _statusMessage.value = err.localizedMessage ?: "Failed to send message"
                            }
                    }
                }
            } finally {
                _socialActionBusy.value = false
            }
        }
    }

    fun updateOwnProfile(
        displayName: String,
        handle: String,
        bio: String,
        avatarKey: String,
        onDone: () -> Unit = {}
    ) {
        if (isGuestMode || repository == null) {
            _statusMessage.value = "Sign in with Google to save a public creator profile."
            return
        }
        viewModelScope.launch {
            repository.ensureCreatorProfile(currentUserId, displayName)
            repository.updateCreatorProfile(displayName, handle, bio, avatarKey)
                .onSuccess {
                    _statusMessage.value = "Profile updated!"
                    onDone()
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not update profile"
                }
        }
    }

    fun toggleFollowCreator(targetUserId: String) {
        if (targetUserId.isBlank() || targetUserId == currentUserId) return
        if (isGuestMode && guestStore != null) {
            guestStore.toggleFollow(targetUserId)
            return
        }
        val repo = repository ?: return
        val currentlyFollowing = targetUserId in followingIds.value
        viewModelScope.launch {
            repo.toggleFollowCreator(targetUserId, currentlyFollowing)
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not update follow"
                }
        }
    }

    fun toggleLike(gameId: String, authorId: String = "") {
        if (isGuestMode && guestStore != null) {
            guestStore.toggleLike(gameId)
            return
        }
        val repo = repository ?: return
        val alreadyLiked = gameId in likedGameIds.value
        viewModelScope.launch {
            repo.toggleCommunityLike(gameId, authorId, alreadyLiked)
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not update like"
                }
        }
    }

    fun togglePostLike(postId: String) {
        if (isGuestMode && guestStore != null) {
            guestStore.togglePostLike(postId)
            return
        }
        val repo = repository ?: return
        val alreadyLiked = postId in likedPostIds.value
        viewModelScope.launch {
            repo.togglePostLike(postId, alreadyLiked)
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not update post like"
                }
        }
    }

    fun deleteCommunityPost(postId: String) {
        if (isGuestMode || repository == null) return
        viewModelScope.launch {
            repository.deleteCommunityPost(postId)
                .onSuccess { _statusMessage.value = "Post deleted" }
                .onFailure { err -> _statusMessage.value = err.localizedMessage ?: "Delete failed" }
        }
    }

    fun deleteChatMessage(messageId: String) {
        if (isGuestMode || repository == null) return
        viewModelScope.launch {
            repository.deleteChatMessage(messageId)
                .onFailure { err -> _statusMessage.value = err.localizedMessage ?: "Delete failed" }
        }
    }

    fun recordCommunityPlay(gameId: String) {
        if (isGuestMode && guestStore != null) {
            guestStore.recordPlay(gameId)
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.recordCommunityPlay(gameId)
        }
    }

    fun remixCommunityGame(game: CommunityGameData, onRemixed: (String) -> Unit = {}) {
        viewModelScope.launch {
            val remixed = game.toProjectData().copy(
                id = "",
                userId = currentUserId,
                name = "${game.name.take(48)} (Remix)"
            )
            if (isGuestMode && guestStore != null) {
                val newId = guestStore.createProject(remixed)
                _statusMessage.value = "Saved \"${remixed.name}\" to Your Projects!"
                onRemixed(newId)
                return@launch
            }
            val repo = repository ?: return@launch
            repo.createProject(remixed)
                .onSuccess { newId ->
                    _statusMessage.value = "Saved \"${remixed.name}\" to Your Projects!"
                    onRemixed(newId)
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Remix failed"
                }
        }
    }

    fun deleteCommunityGame(gameId: String) {
        if (isGuestMode || repository == null) return
        viewModelScope.launch {
            repository.deleteCommunityGame(gameId)
                .onSuccess { _statusMessage.value = "Removed from Community" }
                .onFailure { err -> _statusMessage.value = err.localizedMessage ?: "Delete failed" }
        }
    }

    fun createProject(
        name: String,
        dimension: ProjectDimension,
        thumbnailKey: String,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val newProject = ProjectTemplates.createBlankProject(
                userId = currentUserId,
                name = name,
                dimension = dimension,
                thumbnailKey = thumbnailKey
            )
            if (isGuestMode && guestStore != null) {
                val newId = guestStore.createProject(newProject)
                onCreated(newId)
                return@launch
            }
            val repo = repository ?: return@launch
            repo.createProject(newProject)
                .onSuccess { newId ->
                    onCreated(newId)
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to create project"
                }
        }
    }

    fun importProject(project: ProjectData, onImported: (String) -> Unit = {}) {
        viewModelScope.launch {
            if (isGuestMode && guestStore != null) {
                val newId = guestStore.createProject(project.copy(userId = currentUserId))
                _statusMessage.value = "Imported \"${project.name}\""
                onImported(newId)
                return@launch
            }
            val repo = repository ?: return@launch
            repo.createProject(project.copy(userId = currentUserId))
                .onSuccess { newId ->
                    _statusMessage.value = "Imported \"${project.name}\""
                    onImported(newId)
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Import failed"
                }
        }
    }

    fun clone3DAs2D(source: ProjectData, onCloned: (String) -> Unit = {}) {
        viewModelScope.launch {
            val cloned = source.copy(
                id = "",
                userId = currentUserId,
                name = "${source.name.take(48)} (2D)",
                dimension = ProjectDimension.DIM_2D.label
            )
            if (isGuestMode && guestStore != null) {
                val newId = guestStore.createProject(cloned)
                _statusMessage.value = "Created 2D copy"
                onCloned(newId)
                return@launch
            }
            val repo = repository ?: return@launch
            repo.createProject(cloned)
                .onSuccess { newId ->
                    _statusMessage.value = "Created 2D copy"
                    onCloned(newId)
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Clone failed"
                }
        }
    }

    fun saveProjectChanges(
        project: ProjectData,
        newName: String = project.name,
        newSprites: List<SpriteData> = project.sprites,
        newStageColorHex: Long = project.stageColorHex,
        newHtmlCode: String = project.htmlCode
    ) {
        if (project.id.isBlank()) return
        viewModelScope.launch {
            if (isGuestMode && guestStore != null) {
                guestStore.updateProject(
                    projectId = project.id,
                    name = newName,
                    dimension = project.dimension,
                    thumbnailKey = project.thumbnailKey,
                    stageColorHex = newStageColorHex,
                    sprites = newSprites,
                    htmlCode = newHtmlCode
                )
                return@launch
            }
            val repo = repository ?: return@launch
            repo.updateProject(
                projectId = project.id,
                name = newName,
                dimension = project.dimension,
                thumbnailKey = project.thumbnailKey,
                stageColorHex = newStageColorHex,
                sprites = newSprites,
                htmlCode = newHtmlCode
            ).onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save changes"
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            if (isGuestMode && guestStore != null) {
                guestStore.deleteProject(projectId)
                _statusMessage.value = "Project deleted"
                return@launch
            }
            val repo = repository ?: return@launch
            repo.deleteProject(projectId)
                .onSuccess {
                    _statusMessage.value = "Project deleted"
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to delete project"
                }
        }
    }

    fun setKlariOutputMode(mode: KlariOutputMode) {
        if (klariPrefs != null) {
            klariPrefs.setOutputMode(mode)
        } else {
            fallbackKlariConfig.value = fallbackKlariConfig.value.copy(outputMode = mode)
        }
    }

    fun updateKlariSettings(modelId: String, customInstruction: String, customApiKey: String) {
        if (klariPrefs != null) {
            klariPrefs.updateConfig(
                selectedModelId = modelId,
                customInstruction = customInstruction,
                customApiKey = customApiKey
            )
        } else {
            fallbackKlariConfig.value = fallbackKlariConfig.value.copy(
                selectedModelId = modelId.trim().ifBlank { KlariConfig.DEFAULT_KLARI_MODEL },
                customInstruction = customInstruction.take(2000),
                customApiKey = customApiKey.trim().take(256)
            )
        }
        _statusMessage.value = "Настройки Клари сохранены"
    }

    fun refreshKlariFreeModels() {
        if (_klariModelsLoading.value) return
        viewModelScope.launch {
            _klariModelsLoading.value = true
            try {
                klariService.fetchFreeModels(klariConfig.value.customApiKey)
                    .onSuccess { models ->
                        _klariModels.value = models
                        _statusMessage.value = "Загружено ${models.size} моделей OpenCode"
                    }
                    .onFailure { err ->
                        _statusMessage.value = err.localizedMessage ?: "Не удалось обновить модели OpenCode"
                    }
            } finally {
                _klariModelsLoading.value = false
            }
        }
    }

    fun clearKlariChat() {
        _klariMessages.value = listOf(
            KlariChatMessage(
                id = "klari_welcome_${System.currentTimeMillis()}",
                isUser = false,
                text = "Чат очищен! Напиши, какую игру на .mardibat или HTML5 создадим ✨",
                modelUsed = klariConfig.value.selectedModelId
            )
        )
    }

    fun askKlari(prompt: String, activeProject: ProjectData? = null) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _klariThinking.value) return
        val currentCfg = klariConfig.value
        val historySnapshot = _klariMessages.value
        _klariMessages.value = historySnapshot + KlariChatMessage(isUser = true, text = clean)

        viewModelScope.launch {
            _klariThinking.value = true
            try {
                klariService.askKlari(
                    history = historySnapshot,
                    userPrompt = clean,
                    outputMode = currentCfg.outputMode,
                    customInstruction = currentCfg.customInstruction,
                    apiKey = currentCfg.customApiKey,
                    preferredModelId = currentCfg.selectedModelId,
                    activeProject = activeProject
                ).onSuccess { (reply, usedModel) ->
                    val artifacts = KlariCodeExtractor.extractArtifacts(reply, currentUserId)
                    _klariMessages.value = _klariMessages.value + KlariChatMessage(
                        isUser = false,
                        text = reply,
                        modelUsed = usedModel,
                        artifacts = artifacts
                    )
                }.onFailure { err ->
                    _klariMessages.value = _klariMessages.value + KlariChatMessage(
                        isUser = false,
                        text = "Не удалось связаться с OpenCode: ${err.localizedMessage ?: "проверьте интернет или выберите другую бесплатную модель"}",
                        isError = true
                    )
                }
            } finally {
                _klariThinking.value = false
            }
        }
    }

    fun createProjectFromKlariHtml(htmlCode: String, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            val newProject = ProjectData(
                userId = currentUserId,
                name = "Klari HTML5 Game",
                dimension = ProjectDimension.DIM_HTML.label,
                thumbnailKey = "star",
                stageColorHex = 0xFF0E091FL,
                sprites = emptyList(),
                htmlCode = htmlCode.take(100_000)
            )
            if (isGuestMode && guestStore != null) {
                val id = guestStore.createProject(newProject)
                _statusMessage.value = "Создан HTML5 проект от Клари!"
                onCreated(id)
                return@launch
            }
            val repo = repository ?: return@launch
            repo.createProject(newProject)
                .onSuccess { id ->
                    _statusMessage.value = "Создан HTML5 проект от Клари!"
                    onCreated(id)
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Не удалось создать HTML5 проект"
                }
        }
    }

    fun createProjectFromKlariMardibat(parsedProject: ProjectData, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            val prepared = parsedProject.copy(
                id = "",
                userId = currentUserId,
                dimension = ProjectDimension.DIM_2D.label
            )
            if (isGuestMode && guestStore != null) {
                val id = guestStore.createProject(prepared)
                _statusMessage.value = "Создан .mardibat проект «${prepared.name}»!"
                onCreated(id)
                return@launch
            }
            val repo = repository ?: return@launch
            repo.createProject(prepared)
                .onSuccess { id ->
                    _statusMessage.value = "Создан .mardibat проект «${prepared.name}»!"
                    onCreated(id)
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Не удалось создать .mardibat проект"
                }
        }
    }

    private companion object {
        const val TAG = "MardiLianVM"
    }
}

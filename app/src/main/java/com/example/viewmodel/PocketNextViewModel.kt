package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiModerationService
import com.example.ai.ModerationOutcome
import com.example.data.LocalGuestStore
import com.example.data.ProjectRepository
import com.example.model.CommunityGameData
import com.example.model.ProjectData
import com.example.model.ProjectDimension
import com.example.model.ProjectTemplates
import com.example.model.SpriteData
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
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

class PocketNextViewModel(
    private val repository: ProjectRepository?,
    private val currentUserId: String,
    val isGuestMode: Boolean = false,
    private val guestStore: LocalGuestStore? = null,
    private val moderationService: AiModerationService = AiModerationService()
) : ViewModel() {

    private var seedAttempted = false
    private var communitySeedAttempted = false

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
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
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
                        val authorName = Firebase.auth.currentUser?.displayName?.trim()?.take(40)?.ifBlank { null }
                            ?: "Pocket Creator"
                        viewModelScope.launch {
                            repository.seedCommunityShowcaseIfEmpty(currentUserId, authorName)
                        }
                    }
                    UiState.Success(list)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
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

    val likedGameIds: StateFlow<Set<String>> =
        if (isGuestMode && guestStore != null) {
            guestStore.likedIds
        } else if (repository != null) {
            repository.observeLikedGameIds(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing liked game IDs", firestoreError ?: error)
                    emit(emptySet())
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = emptySet()
                )
        } else {
            MutableStateFlow<Set<String>>(emptySet()).asStateFlow()
        }

    private val _publishState = MutableStateFlow<PublishUiState>(PublishUiState.Idle)
    val publishState: StateFlow<PublishUiState> = _publishState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun postMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun resetPublishState() {
        _publishState.value = PublishUiState.Idle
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
                    val authorName = Firebase.auth.currentUser?.displayName?.trim()?.take(40)?.ifBlank { null }
                        ?: "Pocket Creator"
                    val communityGame = CommunityGameData(
                        authorId = currentUserId,
                        authorName = authorName,
                        name = cleanTitle,
                        description = cleanDesc,
                        dimension = project.dimension,
                        thumbnailKey = project.thumbnailKey,
                        stageColorHex = project.stageColorHex,
                        sprites = project.sprites,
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

    fun toggleLike(gameId: String) {
        if (isGuestMode && guestStore != null) {
            guestStore.toggleLike(gameId)
            return
        }
        val repo = repository ?: return
        val alreadyLiked = gameId in likedGameIds.value
        viewModelScope.launch {
            repo.toggleCommunityLike(gameId, alreadyLiked)
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not update like"
                }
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
        newStageColorHex: Long = project.stageColorHex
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
                    sprites = newSprites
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
                sprites = newSprites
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

    private companion object {
        const val TAG = "PocketNextVM"
    }
}

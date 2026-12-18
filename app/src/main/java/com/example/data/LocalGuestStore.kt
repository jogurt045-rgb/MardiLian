package com.example.data

import android.content.Context
import android.util.Log
import com.example.export.ProjectPackager
import com.example.model.ChatMessageData
import com.example.model.CommunityGameData
import com.example.model.CommunityPostData
import com.example.model.CreatorProfileData
import com.example.model.PostCommentData
import com.example.model.ProjectData
import com.example.model.ProjectDimension
import com.example.model.ProjectTemplates
import com.example.model.SpriteData
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date
import java.util.UUID

class LocalGuestStore(context: Context) {

    private val appContext = context.applicationContext
    private val projectsFile = File(appContext.filesDir, "guest_projects.json")
    private val prefs = appContext.getSharedPreferences("mardilian_guest", Context.MODE_PRIVATE)
    private val legacyPrefs = appContext.getSharedPreferences("pocket_next_guest", Context.MODE_PRIVATE)

    private val _projects = MutableStateFlow<List<ProjectData>>(emptyList())
    val projects: StateFlow<List<ProjectData>> = _projects.asStateFlow()

    private val _showcaseGames = MutableStateFlow(
        ProjectTemplates.createCommunityShowcaseGames("guest_showcase", "MardiLian Creator")
            .mapIndexed { idx, g -> g.copy(id = "showcase_$idx") }
    )
    val showcaseGames: StateFlow<List<CommunityGameData>> = _showcaseGames.asStateFlow()

    private val _creatorProfiles = MutableStateFlow(ProjectTemplates.createGuestSampleProfiles())
    val creatorProfiles: StateFlow<List<CreatorProfileData>> = _creatorProfiles.asStateFlow()

    private val _posts = MutableStateFlow(ProjectTemplates.createGuestSamplePosts())
    val posts: StateFlow<List<CommunityPostData>> = _posts.asStateFlow()

    private val _commentsByPost = MutableStateFlow(ProjectTemplates.createGuestSampleComments())
    val commentsByPost: StateFlow<Map<String, List<PostCommentData>>> = _commentsByPost.asStateFlow()

    private val _chatMessages = MutableStateFlow(ProjectTemplates.createGuestSampleChat())
    val chatMessages: StateFlow<List<ChatMessageData>> = _chatMessages.asStateFlow()

    private val _likedIds = MutableStateFlow<Set<String>>(
        prefs.getStringSet(KEY_LIKED_IDS, emptySet())?.toSet().orEmpty()
    )
    val likedIds: StateFlow<Set<String>> = _likedIds.asStateFlow()

    private val _likedPostIds = MutableStateFlow<Set<String>>(
        prefs.getStringSet(KEY_LIKED_POST_IDS, emptySet())?.toSet().orEmpty()
    )
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _followingIds = MutableStateFlow<Set<String>>(
        prefs.getStringSet(KEY_FOLLOWING_IDS, emptySet())?.toSet().orEmpty()
    )
    val followingIds: StateFlow<Set<String>> = _followingIds.asStateFlow()

    init {
        if (!prefs.contains(KEY_GUEST_MODE_ACTIVE) && legacyPrefs.getBoolean(KEY_GUEST_MODE_ACTIVE, false)) {
            prefs.edit().putBoolean(KEY_GUEST_MODE_ACTIVE, true).apply()
        }

        val loaded = loadProjectsFromDisk()
        if (loaded == null) {
            val seeded = listOf(
                ProjectTemplates.createStarterHtmlProject(GUEST_UID).copy(
                    id = "guest_html_1",
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                ),
                ProjectTemplates.createStarter2DProject(GUEST_UID).copy(
                    id = "guest_2d_1",
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                ),
                ProjectTemplates.createStarter3DProject(GUEST_UID).copy(
                    id = "guest_3d_1",
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            )
            _projects.value = seeded
            saveProjectsToDiskSync(seeded)
        } else {
            _projects.value = loaded
        }
    }

    suspend fun createProject(project: ProjectData): String = withContext(Dispatchers.IO) {
        val id = "guest_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val now = Timestamp.now()
        val entry = project.copy(
            id = id,
            userId = GUEST_UID,
            createdAt = now,
            updatedAt = now
        )
        val updated = listOf(entry) + _projects.value
        _projects.value = updated
        saveProjectsToDiskSync(updated)
        id
    }

    suspend fun updateProject(
        projectId: String,
        name: String,
        dimension: String,
        thumbnailKey: String,
        stageColorHex: Long,
        sprites: List<SpriteData>,
        htmlCode: String = ""
    ) = withContext(Dispatchers.IO) {
        val now = Timestamp.now()
        val updated = _projects.value.map { proj ->
            if (proj.id == projectId) {
                proj.copy(
                    name = name.trim().take(60).ifBlank { "Untitled" },
                    dimension = ProjectDimension.fromRaw(dimension).label,
                    thumbnailKey = thumbnailKey.take(200).ifBlank { "seal" },
                    stageColorHex = stageColorHex,
                    sprites = sprites.take(30),
                    htmlCode = htmlCode.take(100_000),
                    updatedAt = now
                )
            } else {
                proj
            }
        }.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        _projects.value = updated
        saveProjectsToDiskSync(updated)
    }

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        val updated = _projects.value.filterNot { it.id == projectId }
        _projects.value = updated
        saveProjectsToDiskSync(updated)
    }

    fun toggleLike(gameId: String) {
        val currentLiked = _likedIds.value
        val wasLiked = gameId in currentLiked
        val nextLiked = if (wasLiked) currentLiked - gameId else currentLiked + gameId
        _likedIds.value = nextLiked
        prefs.edit().putStringSet(KEY_LIKED_IDS, nextLiked).apply()

        _showcaseGames.value = _showcaseGames.value.map { g ->
            if (g.id == gameId) {
                val delta = if (wasLiked) -1L else 1L
                g.copy(likesCount = (g.likesCount + delta).coerceAtLeast(0L))
            } else {
                g
            }
        }
    }

    fun togglePostLike(postId: String) {
        val current = _likedPostIds.value
        val wasLiked = postId in current
        val next = if (wasLiked) current - postId else current + postId
        _likedPostIds.value = next
        prefs.edit().putStringSet(KEY_LIKED_POST_IDS, next).apply()

        _posts.value = _posts.value.map { p ->
            if (p.id == postId) {
                val delta = if (wasLiked) -1L else 1L
                p.copy(likesCount = (p.likesCount + delta).coerceAtLeast(0L))
            } else {
                p
            }
        }
    }

    fun toggleFollow(targetUserId: String) {
        val current = _followingIds.value
        val wasFollowing = targetUserId in current
        val next = if (wasFollowing) current - targetUserId else current + targetUserId
        _followingIds.value = next
        prefs.edit().putStringSet(KEY_FOLLOWING_IDS, next).apply()

        _creatorProfiles.value = _creatorProfiles.value.map { prof ->
            if (prof.userId == targetUserId) {
                val delta = if (wasFollowing) -1L else 1L
                prof.copy(followersCount = (prof.followersCount + delta).coerceAtLeast(0L))
            } else {
                prof
            }
        }
    }

    fun recordPlay(gameId: String) {
        _showcaseGames.value = _showcaseGames.value.map { g ->
            if (g.id == gameId) g.copy(playsCount = g.playsCount + 1L) else g
        }
    }

    private fun loadProjectsFromDisk(): List<ProjectData>? {
        if (!projectsFile.exists()) return null
        return try {
            val raw = projectsFile.readText(Charsets.UTF_8)
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { "guest_${UUID.randomUUID().toString().take(8)}" }
                    val updatedMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
                    val createdMs = obj.optLong("createdAtMs", updatedMs)
                    val parsed = ProjectPackager.deserializeProjectJson(obj, GUEST_UID)
                    add(
                        parsed.copy(
                            id = id,
                            createdAt = Timestamp(Date(createdMs)),
                            updatedAt = Timestamp(Date(updatedMs))
                        )
                    )
                }
            }.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read local guest projects", e)
            null
        }
    }

    private fun saveProjectsToDiskSync(list: List<ProjectData>) {
        try {
            val arr = JSONArray()
            list.forEach { proj ->
                val obj: JSONObject = ProjectPackager.serializeProjectJson(proj)
                obj.put("id", proj.id)
                obj.put("createdAtMs", proj.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                obj.put("updatedAtMs", proj.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
                arr.put(obj)
            }
            projectsFile.writeText(arr.toString(), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist guest projects", e)
        }
    }

    companion object {
        const val GUEST_UID = "guest_local"
        private const val TAG = "LocalGuestStore"
        private const val KEY_LIKED_IDS = "liked_showcase_ids"
        private const val KEY_LIKED_POST_IDS = "liked_post_ids"
        private const val KEY_FOLLOWING_IDS = "following_ids"
        private const val KEY_GUEST_MODE_ACTIVE = "guest_mode_active"
        private const val KEY_SAVED_EMAIL = "saved_creator_email"
        private const val KEY_SAVED_NAME = "saved_creator_name"

        fun isGuestModeSaved(context: Context): Boolean {
            val appCtx = context.applicationContext
            return appCtx.getSharedPreferences("mardilian_guest", Context.MODE_PRIVATE)
                .getBoolean(KEY_GUEST_MODE_ACTIVE, false) ||
                appCtx.getSharedPreferences("pocket_next_guest", Context.MODE_PRIVATE)
                    .getBoolean(KEY_GUEST_MODE_ACTIVE, false)
        }

        fun setGuestModeSaved(context: Context, active: Boolean) {
            val appCtx = context.applicationContext
            appCtx.getSharedPreferences("mardilian_guest", Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_GUEST_MODE_ACTIVE, active)
                .apply()
            appCtx.getSharedPreferences("pocket_next_guest", Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_GUEST_MODE_ACTIVE, active)
                .apply()
        }

        fun saveEmailCreatorSession(context: Context, email: String, displayName: String) {
            val appCtx = context.applicationContext
            appCtx.getSharedPreferences("mardilian_guest", Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SAVED_EMAIL, email.trim())
                .putString(KEY_SAVED_NAME, displayName.trim().ifBlank { email.substringBefore("@") })
                .putBoolean(KEY_GUEST_MODE_ACTIVE, true)
                .apply()
        }

        fun getEmailCreatorSession(context: Context): Pair<String, String>? {
            val prefs = context.applicationContext.getSharedPreferences("mardilian_guest", Context.MODE_PRIVATE)
            val email = prefs.getString(KEY_SAVED_EMAIL, null)?.trim().orEmpty()
            if (email.isBlank()) return null
            val name = prefs.getString(KEY_SAVED_NAME, null)?.trim().orEmpty().ifBlank { email.substringBefore("@") }
            return email to name
        }

        fun clearEmailCreatorSession(context: Context) {
            context.applicationContext.getSharedPreferences("mardilian_guest", Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_SAVED_EMAIL)
                .remove(KEY_SAVED_NAME)
                .apply()
        }
    }
}

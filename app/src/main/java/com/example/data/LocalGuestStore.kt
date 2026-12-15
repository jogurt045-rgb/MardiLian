package com.example.data

import android.content.Context
import android.util.Log
import com.example.export.ProjectPackager
import com.example.model.CommunityGameData
import com.example.model.ProjectData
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
    private val prefs = appContext.getSharedPreferences("pocket_next_guest", Context.MODE_PRIVATE)

    private val _projects = MutableStateFlow<List<ProjectData>>(emptyList())
    val projects: StateFlow<List<ProjectData>> = _projects.asStateFlow()

    private val _showcaseGames = MutableStateFlow(
        ProjectTemplates.createCommunityShowcaseGames("guest_showcase", "Pocket Creator")
            .mapIndexed { idx, g -> g.copy(id = "showcase_$idx") }
    )
    val showcaseGames: StateFlow<List<CommunityGameData>> = _showcaseGames.asStateFlow()

    private val _likedIds = MutableStateFlow<Set<String>>(
        prefs.getStringSet(KEY_LIKED_IDS, emptySet())?.toSet().orEmpty()
    )
    val likedIds: StateFlow<Set<String>> = _likedIds.asStateFlow()

    init {
        val loaded = loadProjectsFromDisk()
        if (loaded == null) {
            val seeded = listOf(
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
        sprites: List<SpriteData>
    ) = withContext(Dispatchers.IO) {
        val now = Timestamp.now()
        val updated = _projects.value.map { proj ->
            if (proj.id == projectId) {
                proj.copy(
                    name = name.trim().take(60).ifBlank { "Untitled" },
                    dimension = if (dimension == "3D") "3D" else "2D",
                    thumbnailKey = thumbnailKey.take(200).ifBlank { "seal" },
                    stageColorHex = stageColorHex,
                    sprites = sprites.take(30),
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
        private const val KEY_GUEST_MODE_ACTIVE = "guest_mode_active"

        fun isGuestModeSaved(context: Context): Boolean =
            context.applicationContext
                .getSharedPreferences("pocket_next_guest", Context.MODE_PRIVATE)
                .getBoolean(KEY_GUEST_MODE_ACTIVE, false)

        fun setGuestModeSaved(context: Context, active: Boolean) {
            context.applicationContext
                .getSharedPreferences("pocket_next_guest", Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_GUEST_MODE_ACTIVE, active)
                .apply()
        }
    }
}

package com.example.data

import android.content.Context
import com.example.R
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
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ProjectRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProjects(userId: String): Flow<List<ProjectData>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user query." }
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProjectData::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCommunityGames(): Flow<List<CommunityGameData>> = flow {
        val uid = requireUserId()
        val path = "community_games"
        emitAll(
            db.collection("community_games")
                .whereEqualTo("moderationApproved", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CommunityGameData::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCreatorProfiles(): Flow<List<CreatorProfileData>> = flow {
        val uid = requireUserId()
        val path = "creator_profiles"
        emitAll(
            db.collection("creator_profiles")
                .whereEqualTo("publicProfile", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CreatorProfileData::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCommunityPosts(): Flow<List<CommunityPostData>> = flow {
        val uid = requireUserId()
        val path = "community_posts"
        emitAll(
            db.collection("community_posts")
                .whereEqualTo("moderationApproved", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CommunityPostData::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observePostComments(postId: String): Flow<List<PostCommentData>> = flow {
        val uid = requireUserId()
        val path = "community_posts/$postId/comments"
        emitAll(
            db.collection("community_posts").document(postId).collection("comments")
                .whereEqualTo("moderationApproved", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PostCommentData::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCommunityChat(): Flow<List<ChatMessageData>> = flow {
        val uid = requireUserId()
        val path = "community_chat"
        emitAll(
            db.collection("community_chat")
                .whereEqualTo("moderationApproved", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessageData::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeLikedGameIds(userId: String): Flow<Set<String>> =
        observeMarkerIds(userId, "liked_games")

    fun observeLikedPostIds(userId: String): Flow<Set<String>> =
        observeMarkerIds(userId, "liked_posts")

    fun observeFollowingIds(userId: String): Flow<Set<String>> =
        observeMarkerIds(userId, "following")

    private fun observeMarkerIds(userId: String, subcollection: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user query." }
        val path = "users/$uid/$subcollection"
        emitAll(
            db.collection("users").document(uid).collection(subcollection)
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun unwrapAndLog(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun seedStarterProjects(userId: String): Result<Unit> {
        var docPath = "users/$userId/projects"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val collectionRef = db.collection("users").document(uid).collection("projects")
            val existingSnap = collectionRef.limit(1).get().await()
            if (!existingSnap.isEmpty) {
                return Result.success(Unit)
            }

            val pHtml = ProjectTemplates.createStarterHtmlProject(uid)
            val p2d = ProjectTemplates.createStarter2DProject(uid)
            val p3d = ProjectTemplates.createStarter3DProject(uid)

            val docHtml = collectionRef.document("starter_html_${UUID.randomUUID().toString().take(6)}")
            docPath = docHtml.path
            docHtml.set(pHtml.toCreateMap(uid, FieldValue.serverTimestamp(), FieldValue.serverTimestamp())).await()

            val doc3d = collectionRef.document("starter_3d_${UUID.randomUUID().toString().take(6)}")
            docPath = doc3d.path
            doc3d.set(p3d.toCreateMap(uid, FieldValue.serverTimestamp(), FieldValue.serverTimestamp())).await()

            val doc2d = collectionRef.document("starter_2d_${UUID.randomUUID().toString().take(6)}")
            docPath = doc2d.path
            doc2d.set(p2d.toCreateMap(uid, FieldValue.serverTimestamp(), FieldValue.serverTimestamp())).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun ensureCreatorProfile(userId: String, fallbackDisplayName: String): Result<Unit> {
        val docPath = "creator_profiles/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("creator_profiles").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                return Result.success(Unit)
            }
            val safeDisplay = fallbackDisplayName.trim().take(40).ifBlank { "MardiLian Creator" }
            val profile = CreatorProfileData(
                userId = uid,
                displayName = safeDisplay,
                handle = CreatorProfileData.sanitizeHandle(safeDisplay, uid),
                bio = "Building 2D, 3D & HTML5 games on MardiLian",
                avatarKey = "seal"
            )
            docRef.set(
                profile.toCreateMap(
                    ownerUid = uid,
                    serverCreatedAt = FieldValue.serverTimestamp(),
                    serverUpdatedAt = FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCreatorProfile(
        displayName: String,
        handle: String,
        bio: String,
        avatarKey: String
    ): Result<Unit> {
        var docPath = "creator_profiles"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("creator_profiles").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to displayName.trim().take(40).ifBlank { "MardiLian Creator" },
                    "handle" to CreatorProfileData.sanitizeHandle(handle, uid),
                    "bio" to bio.trim().take(200),
                    "avatarKey" to CreatorProfileData.safeAvatarKey(avatarKey),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFollowCreator(targetUserId: String, currentlyFollowing: Boolean): Result<Unit> {
        var docPath = "creator_profiles/$targetUserId"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Invalid target creator." }
            val followRef = db.collection("users").document(uid).collection("following").document(targetUserId)
            val targetProfileRef = db.collection("creator_profiles").document(targetUserId)
            val selfProfileRef = db.collection("creator_profiles").document(uid)
            val delta = if (currentlyFollowing) -1L else 1L

            if (currentlyFollowing) {
                docPath = followRef.path
                followRef.delete().await()
            } else {
                docPath = followRef.path
                followRef.set(
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            runCatching {
                val targetSnap = targetProfileRef.get().await()
                if (targetSnap.exists()) {
                    targetProfileRef.update("followersCount", FieldValue.increment(delta)).await()
                }
            }
            runCatching {
                val selfSnap = selfProfileRef.get().await()
                if (selfSnap.exists()) {
                    selfProfileRef.update(
                        mapOf(
                            "followingCount" to FieldValue.increment(delta),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedCommunityShowcaseIfEmpty(userId: String, authorName: String): Result<Unit> {
        var docPath = "community_games"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val collectionRef = db.collection("community_games")
            val existingSnap = collectionRef
                .whereEqualTo("moderationApproved", true)
                .limit(1)
                .get()
                .await()
            if (!existingSnap.isEmpty) {
                return Result.success(Unit)
            }

            val samples = ProjectTemplates.createCommunityShowcaseGames(uid, authorName)
            samples.forEachIndexed { idx, game ->
                val docRef = collectionRef.document("showcase_${idx}_${UUID.randomUUID().toString().take(6)}")
                docPath = docRef.path
                docRef.set(
                    game.toCreateMap(
                        ownerUid = uid,
                        publicAuthorName = authorName,
                        serverCreatedAt = FieldValue.serverTimestamp(),
                        serverUpdatedAt = FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishCommunityGame(game: CommunityGameData): Result<String> {
        var docPath = "community_games"
        return try {
            val uid = requireUserId()
            val safeId = "game_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val docRef = db.collection("community_games").document(safeId)
            docPath = docRef.path
            val publicName = auth.currentUser?.displayName?.trim()?.take(40)?.ifBlank { null }
                ?: game.authorName.ifBlank { "Creator" }
            docRef.set(
                game.toCreateMap(
                    ownerUid = uid,
                    publicAuthorName = publicName,
                    serverCreatedAt = FieldValue.serverTimestamp(),
                    serverUpdatedAt = FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(safeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCommunityLike(gameId: String, authorId: String, currentlyLiked: Boolean): Result<Unit> {
        var docPath = "community_games/$gameId"
        return try {
            val uid = requireUserId()
            require(gameId.isNotBlank()) { "Game ID must not be blank" }
            val likeRef = db.collection("users").document(uid).collection("liked_games").document(gameId)
            val gameRef = db.collection("community_games").document(gameId)
            val delta = if (currentlyLiked) -1L else 1L
            if (currentlyLiked) {
                docPath = likeRef.path
                likeRef.delete().await()
                docPath = gameRef.path
                gameRef.update("likesCount", FieldValue.increment(-1L)).await()
            } else {
                docPath = likeRef.path
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                docPath = gameRef.path
                gameRef.update("likesCount", FieldValue.increment(1L)).await()
            }
            if (authorId.isNotBlank()) {
                runCatching {
                    val authorProfileRef = db.collection("creator_profiles").document(authorId)
                    if (authorProfileRef.get().await().exists()) {
                        authorProfileRef.update("totalLikesCount", FieldValue.increment(delta)).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordCommunityPlay(gameId: String): Result<Unit> {
        val docPath = "community_games/$gameId"
        return try {
            requireUserId()
            require(gameId.isNotBlank()) { "Game ID must not be blank" }
            db.collection("community_games").document(gameId)
                .update("playsCount", FieldValue.increment(1L))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityGame(gameId: String): Result<Unit> {
        val docPath = "community_games/$gameId"
        return try {
            requireUserId()
            require(gameId.isNotBlank()) { "Game ID must not be blank" }
            db.collection("community_games").document(gameId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createCommunityPost(post: CommunityPostData): Result<String> {
        var docPath = "community_posts"
        return try {
            val uid = requireUserId()
            val safeId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val docRef = db.collection("community_posts").document(safeId)
            docPath = docRef.path
            docRef.set(
                post.toCreateMap(
                    ownerUid = uid,
                    serverCreatedAt = FieldValue.serverTimestamp(),
                    serverUpdatedAt = FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(safeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePostLike(postId: String, currentlyLiked: Boolean): Result<Unit> {
        var docPath = "community_posts/$postId"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank" }
            val likeRef = db.collection("users").document(uid).collection("liked_posts").document(postId)
            val postRef = db.collection("community_posts").document(postId)
            if (currentlyLiked) {
                docPath = likeRef.path
                likeRef.delete().await()
                docPath = postRef.path
                postRef.update("likesCount", FieldValue.increment(-1L)).await()
            } else {
                docPath = likeRef.path
                likeRef.set(mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
                docPath = postRef.path
                postRef.update("likesCount", FieldValue.increment(1L)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> {
        val docPath = "community_posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank" }
            db.collection("community_posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPostComment(postId: String, comment: PostCommentData): Result<Unit> {
        var docPath = "community_posts/$postId/comments"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank" }
            val safeId = "cmt_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val commentRef = db.collection("community_posts").document(postId).collection("comments").document(safeId)
            val postRef = db.collection("community_posts").document(postId)
            docPath = commentRef.path
            commentRef.set(comment.toCreateMap(uid, FieldValue.serverTimestamp())).await()
            docPath = postRef.path
            postRef.update("commentsCount", FieldValue.increment(1L)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendChatMessage(message: ChatMessageData): Result<Unit> {
        var docPath = "community_chat"
        return try {
            val uid = requireUserId()
            val safeId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val docRef = db.collection("community_chat").document(safeId)
            docPath = docRef.path
            docRef.set(message.toCreateMap(uid, FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChatMessage(messageId: String): Result<Unit> {
        val docPath = "community_chat/$messageId"
        return try {
            requireUserId()
            require(messageId.isNotBlank()) { "Message ID must not be blank" }
            db.collection("community_chat").document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createProject(project: ProjectData): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val safeId = "proj_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val docRef = db.collection("users").document(uid).collection("projects").document(safeId)
            docPath = docRef.path
            val payload = project.toCreateMap(
                ownerUid = uid,
                serverCreatedAt = FieldValue.serverTimestamp(),
                serverUpdatedAt = FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(safeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProject(
        projectId: String,
        name: String,
        dimension: String,
        thumbnailKey: String,
        stageColorHex: Long,
        sprites: List<SpriteData>,
        htmlCode: String = ""
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            val safeName = name.trim().take(60).ifBlank { "Untitled" }
            val safeDim = ProjectDimension.fromRaw(dimension).label
            val safeThumb = thumbnailKey.take(200).ifBlank { "seal" }
            val updates = mutableMapOf<String, Any>(
                "name" to safeName,
                "dimension" to safeDim,
                "thumbnailKey" to safeThumb,
                "stageColorHex" to stageColorHex,
                "sprites" to sprites.take(30).map { it.toFirestoreMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (htmlCode.isNotEmpty() || safeDim == ProjectDimension.DIM_HTML.label) {
                updates["htmlCode"] = htmlCode.take(100_000)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}

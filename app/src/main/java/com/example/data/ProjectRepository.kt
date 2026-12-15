package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CommunityGameData
import com.example.model.ProjectData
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
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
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
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLikedGameIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user query." }
        val path = "users/$uid/liked_games"
        emitAll(
            db.collection("users").document(uid).collection("liked_games")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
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

            val p2d = ProjectTemplates.createStarter2DProject(uid)
            val p3d = ProjectTemplates.createStarter3DProject(uid)

            val doc3d = collectionRef.document("starter_3d_${UUID.randomUUID().toString().take(6)}")
            docPath = doc3d.path
            doc3d.set(
                p3d.toCreateMap(
                    ownerUid = uid,
                    serverCreatedAt = FieldValue.serverTimestamp(),
                    serverUpdatedAt = FieldValue.serverTimestamp()
                )
            ).await()

            val doc2d = collectionRef.document("starter_2d_${UUID.randomUUID().toString().take(6)}")
            docPath = doc2d.path
            doc2d.set(
                p2d.toCreateMap(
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

    suspend fun toggleCommunityLike(gameId: String, currentlyLiked: Boolean): Result<Unit> {
        var docPath = "community_games/$gameId"
        return try {
            val uid = requireUserId()
            require(gameId.isNotBlank()) { "Game ID must not be blank" }
            val likeRef = db.collection("users").document(uid).collection("liked_games").document(gameId)
            val gameRef = db.collection("community_games").document(gameId)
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
        sprites: List<SpriteData>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            val safeName = name.trim().take(60).ifBlank { "Untitled" }
            val safeDim = if (dimension == "3D") "3D" else "2D"
            val safeThumb = thumbnailKey.take(200).ifBlank { "seal" }
            docRef.update(
                mapOf(
                    "name" to safeName,
                    "dimension" to safeDim,
                    "thumbnailKey" to safeThumb,
                    "stageColorHex" to stageColorHex,
                    "sprites" to sprites.take(30).map { it.toFirestoreMap() },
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

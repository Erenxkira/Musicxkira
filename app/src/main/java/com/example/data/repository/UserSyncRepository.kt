package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.auth.firebaseAuthOrNull
import com.example.data.model.ArtistItem
import com.example.data.model.FavoriteArtistDoc
import com.example.data.model.UserProfileDoc
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = firebaseAuthOrNull()?.currentUser
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

data class CloudUserState(
    val exists: Boolean,
    val onboardingCompleted: Boolean,
    val favoriteArtists: List<ArtistItem>,
)

class UserSyncRepository(private val db: FirebaseFirestore?) {
    constructor(context: Context) : this(
        try {
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        } catch (_: Exception) {
            null
        }
    )

    private val auth get() = firebaseAuthOrNull()

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth?.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user Firestore operation." }
        return uid
    }

    private fun sanitizeArtistId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        if (cleaned.isNotEmpty() && cleaned.length <= 128) return cleaned
        return "artist_${raw.hashCode().toUInt().toString(16)}"
    }

    suspend fun loadCloudUserState(userId: String): Result<CloudUserState> {
        val firestore = db
            ?: return Result.failure(IllegalStateException("Cloud sync is not configured in this build."))
        val userDocPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val profileSnap = firestore.collection("users").document(uid).get().await()
            val profile = profileSnap.toObject(
                UserProfileDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )

            val artistsPath = "users/$uid/favoriteArtists"
            val artistDocs = try {
                firestore.collection("users")
                    .document(uid)
                    .collection("favoriteArtists")
                    .get()
                    .await()
                    .toObjects(
                        FavoriteArtistDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, artistsPath)
                emptyList()
            }

            Result.success(
                CloudUserState(
                    exists = profileSnap.exists(),
                    onboardingCompleted = profile?.onboardingCompleted == true,
                    favoriteArtists = artistDocs.mapNotNull { it.toArtistItem() },
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, userDocPath)
            Result.failure(e)
        }
    }

    suspend fun saveUserOnboarding(
        userId: String,
        displayName: String?,
        photoUrl: String?,
        onboardingCompleted: Boolean,
        artists: List<ArtistItem>,
    ): Result<Unit> {
        val firestore = db
            ?: return Result.failure(IllegalStateException("Cloud sync is not configured in this build."))
        val userDocPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val boundedArtists = artists
                .distinctBy { sanitizeArtistId(it.id) }
                .take(MAX_FAVORITE_ARTISTS)

            val userRef = firestore.collection("users").document(uid)
            val existingProfile = userRef.get().await()

            val cleanDisplayName = displayName?.trim()?.takeIf { it.isNotEmpty() }?.take(100)
            val cleanPhotoUrl = photoUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(500)

            if (existingProfile.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "onboardingCompleted" to onboardingCompleted,
                    "displayName" to cleanDisplayName,
                    "photoUrl" to cleanPhotoUrl,
                    "favoriteArtistCount" to boundedArtists.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                userRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "onboardingCompleted" to onboardingCompleted,
                    "displayName" to cleanDisplayName,
                    "photoUrl" to cleanPhotoUrl,
                    "favoriteArtistCount" to boundedArtists.size.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                userRef.set(payload).await()
            }

            // Sync favoriteArtists subcollection cleanly with exact rule parity
            val artistsCol = userRef.collection("favoriteArtists")
            val existingSnap = artistsCol.get().await()
            val existingIds = existingSnap.documents.map { it.id }.toSet()
            val desiredMap = boundedArtists.associateBy { sanitizeArtistId(it.id) }

            // Delete removed artists
            for (removedId in existingIds - desiredMap.keys) {
                try {
                    artistsCol.document(removedId).delete().await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.DELETE, "users/$uid/favoriteArtists/$removedId")
                }
            }

            // Create or partially update kept/new artists (preserving createdAt)
            for ((docId, artist) in desiredMap) {
                val artistPath = "users/$uid/favoriteArtists/$docId"
                val cleanName = artist.name.trim().take(120).ifEmpty { continue }
                val cleanHandle = artist.handle.trim().take(120)
                val cleanArtistPhoto = artist.photoUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(600)
                try {
                    val docRef = artistsCol.document(docId)
                    if (existingIds.contains(docId)) {
                        val updateMap = mutableMapOf<String, Any?>(
                            "name" to cleanName,
                            "handle" to cleanHandle,
                            "photoUrl" to cleanArtistPhoto,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ).filterValues { it != null }
                        docRef.update(updateMap).await()
                    } else {
                        val createMap = mutableMapOf<String, Any?>(
                            "userId" to uid,
                            "artistId" to docId,
                            "name" to cleanName,
                            "handle" to cleanHandle,
                            "photoUrl" to cleanArtistPhoto,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ).filterValues { it != null }
                        docRef.set(createMap).await()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.WRITE, artistPath)
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDocPath)
            Result.failure(e)
        }
    }

    private companion object {
        const val MAX_FAVORITE_ARTISTS = 50
    }
}

package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.squareup.moshi.JsonClass

enum class OnboardingStep {
    WELCOME,
    LOGIN,
    ARTISTS,
}

@Immutable
@JsonClass(generateAdapter = true)
data class ArtistItem(
    val id: String,
    val name: String,
    val handle: String = "",
    val photoUrl: String? = null,
    val followerCount: Long = 0L,
    val isVerified: Boolean = false,
)

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val onboardingCompleted: Boolean = false,
    val displayName: String? = null,
    val photoUrl: String? = null,
    val favoriteArtistCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FavoriteArtistDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val artistId: String = "",
    val name: String = "",
    val handle: String? = null,
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toArtistItem(): ArtistItem? {
        val cleanName = name.trim()
        if (artistId.isBlank() || cleanName.isEmpty()) return null
        return ArtistItem(
            id = artistId,
            name = cleanName,
            handle = handle.orEmpty(),
            photoUrl = photoUrl?.takeIf { it.isNotBlank() },
        )
    }
}

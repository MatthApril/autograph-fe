package com.example.autograph_fe.data.repository.profile

import com.example.autograph_fe.data.model.UserProfile
import com.example.autograph_fe.data.preferences.UserPreferences
import com.example.autograph_fe.models.User
import kotlinx.coroutines.flow.Flow

/** Offline-first DataStore-backed implementation used until the profile API is wired. */
class FakeProfileRepository(
    private val prefs: UserPreferences,
) : ProfileRepository {

    override val profile: Flow<UserProfile?> = prefs.profile

    override suspend fun saveLoggedInUser(user: User) {
        prefs.saveProfile(
            name = user.name,
            email = user.email,
            photoUri = user.pictureUrl,
        )
    }

    override suspend fun updateProfile(name: String, photoUri: String?) {
        prefs.updateProfile(name = name.trim(), photoUri = photoUri)
    }

    override suspend fun clearProfile() {
        prefs.clearAccountData()
    }
}

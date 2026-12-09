package com.example.autograph_fe.data.repository.profile

import com.example.autograph_fe.data.model.UserProfile
import com.example.autograph_fe.models.User
import kotlinx.coroutines.flow.Flow

/** Profile contract (Image 13): backed by [FakeProfileRepository] + DataStore until the API endpoint is ready. */
interface ProfileRepository {
    val profile: Flow<UserProfile?>
    suspend fun saveLoggedInUser(user: User)
    suspend fun updateProfile(name: String, photoUri: String?)
    suspend fun clearProfile()
}

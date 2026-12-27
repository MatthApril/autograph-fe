package com.example.autograph_fe.data.repository.profile

import android.content.Context
import android.net.Uri
import com.example.autograph_fe.data.local.AppDatabase
import com.example.autograph_fe.data.preferences.UserPreferences
import com.example.autograph_fe.data.remote.services.ProfileService
import com.example.autograph_fe.data.sync.SyncScheduler
import com.example.autograph_fe.data.sync.SyncRepository
import com.example.autograph_fe.models.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class RemoteProfileRepository(private val context: Context, private val prefs: UserPreferences,
    private val db: AppDatabase, private val api: ProfileService, private val mutex: Mutex,
    private val syncRepository: SyncRepository) : ProfileRepository {
    override val profile = prefs.profile
    override suspend fun saveLoggedInUser(user: User) {
        var mergeGuestData = false
        mutex.withLock {
            val previous = prefs.profile.first()
            if (previous?.email?.equals(user.email, true) != true) {
                val wasGuest = previous?.name.equals("Guest", ignoreCase = true) && previous?.email.isNullOrBlank()
                if (!wasGuest) {
                    // Do not mix cached rows from a different authenticated account.
                    withContext(Dispatchers.IO) { db.clearAllTables() }
                } else {
                    mergeGuestData = true
                }
                prefs.clearAccountData()
            }
            prefs.saveProfile(user.name, user.email, user.pictureUrl)
            if (mergeGuestData) {
                check(syncRepository.syncAccountSwitch()) { "Could not sync guest notes to the new account." }
            }
        }
        SyncScheduler.periodic(context)
        SyncScheduler.request(context, 0)
    }
    override suspend fun updateProfile(name: String, photoUri: String?) {
        mutex.withLock {
            val old = requireNotNull(prefs.profile.first()) { "Sign in first." }
            var updated = requireNotNull(api.update(mapOf("name" to name.trim())).data)
            prefs.saveProfile(updated.name.orEmpty(), updated.email, updated.picture)
            if (photoUri != old.photoUri) {
                updated = if (photoUri == null) requireNotNull(api.deletePicture().data)
                else {
                    val uri = Uri.parse(photoUri)
                    require(uri.scheme == "content" || uri.scheme == "file") { "Choose a local image." }
                    val (bytes, mime) = withContext(Dispatchers.IO) {
                        val resolver = context.contentResolver
                        val mime = resolver.getType(uri) ?: "image/jpeg"
                        require(mime in setOf("image/jpeg", "image/png", "image/webp")) { "Choose JPG, PNG or WebP." }
                        val bytes = requireNotNull(resolver.openInputStream(uri)).use { input ->
                            val out = java.io.ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            while (true) {
                                val count = input.read(buffer)
                                if (count == -1) break
                                require(out.size() + count <= 2 * 1024 * 1024) { "Image exceeds 2 MB." }
                                out.write(buffer, 0, count)
                            }
                            out.toByteArray()
                        }
                        bytes to mime
                    }
                    val part = MultipartBody.Part.createFormData("picture", "avatar",
                        bytes.toRequestBody(mime.toMediaType()))
                    requireNotNull(api.picture(part).data)
                }
                prefs.saveProfile(updated.name.orEmpty(), updated.email, updated.picture)
            }
        }
    }
    override suspend fun clearProfile() { prefs.clearAccountData() }
}

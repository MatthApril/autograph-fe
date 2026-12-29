package com.example.autograph_fe.data.sync

import android.content.Context
import androidx.work.*
import com.example.autograph_fe.AutographApp
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as AutographApp
        return app.sessionMutex.withLock {
            try {
                if (app.tokenManager.getRefreshToken() == null) return@withLock Result.success()
                val profile = app.userPreferences.profile.first() ?: return@withLock Result.success()
                // Verify the current remote account before touching or uploading cached rows.
                val remote = requireNotNull(app.profileApi.get().data)
                if (!remote.email.equals(profile.email, ignoreCase = true)) return@withLock Result.failure()
                // Some backends do not echo the Google picture URL from /profile.
                // Do not erase a valid local Google avatar in that case.
                val currentPhoto = app.userPreferences.profile.first()?.photoUri
                app.userPreferences.saveProfile(
                    remote.name.orEmpty(),
                    remote.email,
                    remote.picture ?: currentPhoto,
                )
                if (!app.userPreferences.initialDataLoaded.first()) {
                    app.syncRepository.loadInitialData()
                }
                if (app.syncRepository.sync()) Result.success()
                else Result.retry()
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                if (e.code() == 401 || e.code() == 403) Result.failure() else Result.retry()
            } catch (e: Exception) {
                android.util.Log.e("AutographSync", "Sync failed", e)
                Result.retry()
            }
        }
    }
}

object SyncScheduler {
    private val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    fun request(context: Context, delaySeconds: Long = 5) {
        val work = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(constraints)
            .setInitialDelay(delaySeconds, TimeUnit.SECONDS).build()
        WorkManager.getInstance(context).enqueueUniqueWork("autograph-sync-now", ExistingWorkPolicy.REPLACE, work)
    }
    fun periodic(context: Context) {
        val work = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("autograph-sync-periodic",
            ExistingPeriodicWorkPolicy.KEEP, work)
    }
    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork("autograph-sync-now")
        WorkManager.getInstance(context).cancelUniqueWork("autograph-sync-periodic")
    }
}

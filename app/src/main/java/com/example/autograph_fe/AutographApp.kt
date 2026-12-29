package com.example.autograph_fe

import android.app.Application
import androidx.room.Room
import com.example.autograph_fe.auth.SecureTokenStorage
import com.example.autograph_fe.auth.TokenManager
import com.example.autograph_fe.data.local.AppDatabase
import com.example.autograph_fe.data.local.mapper.toEntity
import com.example.autograph_fe.data.preferences.UserPreferences
import com.example.autograph_fe.data.remote.ApiErrorParser
import com.example.autograph_fe.data.remote.RetrofitClient
import com.example.autograph_fe.data.repository.auth.AuthRepository
import com.example.autograph_fe.data.repository.auth.FakeAuthRepository
import com.example.autograph_fe.data.repository.auth.RemoteAuthRepository
import com.example.autograph_fe.data.repository.folder.FakeFolderRepository
import com.example.autograph_fe.data.repository.folder.FolderRepository
import com.example.autograph_fe.data.repository.folder.RoomFolderRepository
import com.example.autograph_fe.data.repository.ink.InkRepository
import com.example.autograph_fe.data.repository.ink.RoomInkRepository
import com.example.autograph_fe.data.repository.note.FakeNoteRepository
import com.example.autograph_fe.data.repository.note.NoteRepository
import com.example.autograph_fe.data.repository.note.RoomNoteRepository
import com.example.autograph_fe.data.repository.profile.FakeProfileRepository
import com.example.autograph_fe.data.repository.profile.ProfileRepository
import com.example.autograph_fe.data.sample.SampleFolders
import com.example.autograph_fe.data.sample.SampleNotes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.runanywhere.sdk.core.onnx.ONNX
import ai.runanywhere.proto.v1.InferenceFramework
import ai.runanywhere.proto.v1.ModelCategory
import ai.runanywhere.proto.v1.SDKEnvironment
import com.runanywhere.sdk.public.RunAnywhere
import com.runanywhere.sdk.public.extensions.downloadModel
import com.runanywhere.sdk.public.extensions.registerModel
import com.runanywhere.sdk.public.extensions.loadModel
import com.example.autograph_fe.data.remote.services.ProfileService
import com.example.autograph_fe.data.remote.services.AuthService
import com.example.autograph_fe.data.remote.services.InitialDataService
import com.example.autograph_fe.data.remote.services.SyncService
import com.example.autograph_fe.data.repository.profile.RemoteProfileRepository
import com.example.autograph_fe.data.sync.SyncRepository
import com.example.autograph_fe.data.sync.SyncScheduler

/** Flip to true to work on screens without running the server. */
private const val USE_FAKE_BACKEND = false

/** Flip to true to use in-memory sample notes instead of the database. */
private const val USE_FAKE_NOTES = false
private const val DICTATION_MODEL_ID = "sherpa-onnx-whisper-tiny.en"

class AutographApp : Application() {

    /** Work that outlives any screen. */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dictationInitializationLock = Mutex()
    private var dictationInitialized = false
    private val dictationPreferences by lazy {
        getSharedPreferences("dictation_model", MODE_PRIVATE)
    }

    fun isDictationModelInstalled(): Boolean =
        dictationPreferences.getBoolean("model_installed", false)

    val sessionMutex = Mutex()
    val userPreferences by lazy { UserPreferences(this) }
    val secureTokenStorage by lazy { SecureTokenStorage(this) }
    val tokenManager by lazy { TokenManager(secureTokenStorage) }
    val authApi by lazy { RetrofitClient.retrofit.create(AuthService::class.java) }

    val authRepository: AuthRepository by lazy {
        if (USE_FAKE_BACKEND) {
            FakeAuthRepository()
        } else {
            RemoteAuthRepository(
                service = authApi,
                tokenManager = tokenManager,
                errorParser = ApiErrorParser(RetrofitClient.moshi),
            )
        }
    }

    val database by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "autograph.db").build()
    }

    val noteRepository: NoteRepository by lazy {
        if (USE_FAKE_NOTES) {
            FakeNoteRepository(SampleNotes.all)
        } else {
            RoomNoteRepository(database.noteDao(), onChanged = { SyncScheduler.request(this) })
        }
    }

    val inkRepository: InkRepository by lazy {
        RoomInkRepository(database.inkStrokeDao(), database.noteDao(), onChanged = { SyncScheduler.request(this) })
    }

    val folderRepository: FolderRepository by lazy {
        if (USE_FAKE_NOTES) {
            FakeFolderRepository(SampleFolders.all)
        } else {
            RoomFolderRepository(database, database.folderDao(), database.noteDao(), onChanged = { SyncScheduler.request(this) })
        }
    }

    val profileApi by lazy { RetrofitClient.authenticated.create(ProfileService::class.java) }
    val syncRepository by lazy { SyncRepository(database, userPreferences,
        RetrofitClient.authenticated.create(SyncService::class.java),
        RetrofitClient.authenticated.create(InitialDataService::class.java)) }
    val profileRepository: ProfileRepository by lazy {
        if (USE_FAKE_BACKEND) FakeProfileRepository(userPreferences)
        else RemoteProfileRepository(this, userPreferences, database, profileApi, sessionMutex, syncRepository)
    }

    override fun onCreate() {
        super.onCreate()
        RetrofitClient.initialize(this)

        if (BuildConfig.DEBUG && BuildConfig.START_AT_EDITOR) {
            seedSampleNotes()
        }
    }

    /** Initializes the bundled model only when dictation is used. */
    suspend fun ensureDictationReady(onProgress: (String) -> Unit): String? = dictationInitializationLock.withLock {
        if (dictationInitialized) return@withLock null

        val error = runCatching { initializeDictationSdk(onProgress) }.exceptionOrNull()
        if (error == null) {
            dictationInitialized = true
            null
        } else {
            android.util.Log.e("AutographDictation", "Speech model initialization failed", error)
            error.stackTraceToString()
        }
    }

    private suspend fun initializeDictationSdk(onProgress: (String) -> Unit) {
        ONNX.register()
        RunAnywhere.initialize(this, "", "", SDKEnvironment.SDK_ENVIRONMENT_PRODUCTION)
        val model = RunAnywhere.registerModel(
            id = "sherpa-onnx-whisper-tiny.en",
            name = "Whisper Tiny English (ONNX)",
            url = "https://huggingface.co/runanywhere/sherpa-onnx-whisper-tiny.en/resolve/main/sherpa-onnx-whisper-tiny.en.tar.gz",
            framework = InferenceFramework.INFERENCE_FRAMEWORK_ONNX,
            modality = ModelCategory.MODEL_CATEGORY_SPEECH_RECOGNITION,
            memoryRequirement = 75_000_000L,
            downloadSize = 152_777_070L,
        )

        if (!isDictationModelInstalled()) {
            onProgress(getString(R.string.dictation_downloading_model))
            RunAnywhere.downloadModel(model) { progress ->
                val percent = if (progress.total_bytes > 0L) {
                    (progress.bytes_downloaded * 100L / progress.total_bytes).toInt().coerceIn(0, 100)
                } else {
                    (progress.overall_progress * 100f).toInt().coerceIn(0, 100)
                }
                onProgress(getString(R.string.dictation_downloading_model_progress, percent))
            }
        }
        onProgress(getString(R.string.dictation_loading_model))
        val loadResult = RunAnywhere.loadModel(model)
        val loadError = loadResult.error
        check(loadError == null) {
            loadError?.message ?: "RunAnywhere failed to load the speech model"
        }
        dictationPreferences.edit().putBoolean("model_installed", true).apply()
    }

    /**
     * Debug "start at editor": puts the sample notes in the real database, once.
     * A note that already exists is never overwritten, so edits survive restarts.
     */
    private fun seedSampleNotes() {
        if (USE_FAKE_NOTES) return   // the fake repository already starts with them
        applicationScope.launch {
            val dao = database.noteDao()
            for (note in SampleNotes.all) {
                if (noteRepository.getNote(note.id) == null) {
                    // Sample data stays local: not marked for sync
                    dao.upsert(note.toEntity(pendingSync = false, deletedAt = null))
                }
            }
        }
    }

}

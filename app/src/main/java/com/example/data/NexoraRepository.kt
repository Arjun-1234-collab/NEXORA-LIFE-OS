package com.example.data

import com.example.model.AppSettings
import com.example.model.NexoraState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class NexoraRepository(
    private val dao: NexoraSnapshotDao,
    private val userId: String = "local_default",
    private val defaultUserName: String = "Commander"
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(NexoraState::class.java).indent("  ")
    private val compactAdapter = moshi.adapter(NexoraState::class.java)

    val stateFlow: Flow<NexoraState> = dao.observeSnapshot(userId).map { entity ->
        if (entity == null) {
            SampleData.createFreshZeroState(userName = defaultUserName)
        } else {
            runCatching { adapter.fromJson(entity.stateJson) }.getOrNull()
                ?: SampleData.createFreshZeroState(userName = defaultUserName)
        }
    }

    suspend fun getCachedState(): NexoraState? = withContext(Dispatchers.IO) {
        dao.getSnapshot(userId)?.let { runCatching { adapter.fromJson(it.stateJson) }.getOrNull() }
    }

    suspend fun ensureInitialized() = withContext(Dispatchers.IO) {
        val existing = dao.getSnapshot(userId)
        if (existing == null) {
            saveState(SampleData.createFreshZeroState(userName = defaultUserName))
        } else {
            val parsed = runCatching { adapter.fromJson(existing.stateJson) }.getOrNull() ?: return@withContext
            if (parsed.schemaVersion < 3) {
                val upgraded = SampleData.createFreshZeroState(
                    userName = parsed.settings.userName.ifBlank { defaultUserName },
                    existingSettings = parsed.settings.copy(
                        onboardingCompleted = true
                    )
                )
                saveState(upgraded)
            } else if (parsed.schemaVersion < 4) {
                saveState(parsed.copy(schemaVersion = 4))
            }
        }
    }

    suspend fun saveState(state: NexoraState) = withContext(Dispatchers.IO) {
        val json = adapter.toJson(state.copy(schemaVersion = 4))
        dao.saveSnapshot(NexoraSnapshotEntity(userId = userId, stateJson = json, updatedAt = System.currentTimeMillis()))
    }

    suspend fun exportJson(state: NexoraState): String = withContext(Dispatchers.Default) {
        adapter.toJson(state.copy(schemaVersion = 4))
    }

    suspend fun exportCompactJson(state: NexoraState): String = withContext(Dispatchers.Default) {
        compactAdapter.toJson(state.copy(schemaVersion = 4))
    }

    suspend fun compressSnapshot(state: NexoraState): CompressedSnapshotStats = withContext(Dispatchers.Default) {
        CloudCompression.compressUtf8ToGzipBase64(compactAdapter.toJson(state.copy(schemaVersion = 4)))
    }

    suspend fun decompressSnapshot(gzipBase64: String): Result<NexoraState> = withContext(Dispatchers.Default) {
        runCatching {
            val json = CloudCompression.decompressGzipBase64(gzipBase64)
            val parsed = compactAdapter.fromJson(json) ?: adapter.fromJson(json)
                ?: throw IllegalArgumentException("Invalid compressed Nexora backup.")
            parsed.copy(schemaVersion = 4)
        }
    }

    suspend fun importJson(json: String): Result<NexoraState> = withContext(Dispatchers.Default) {
        runCatching {
            val parsed = adapter.fromJson(json) ?: throw IllegalArgumentException("Invalid Nexora backup file.")
            val normalized = parsed.copy(schemaVersion = 4)
            saveState(normalized)
            normalized
        }
    }

    suspend fun resetToSampleData(): NexoraState {
        val sample = SampleData.createSampleState().let {
            it.copy(
                schemaVersion = 4,
                settings = it.settings.copy(
                    userName = defaultUserName,
                    onboardingCompleted = true
                )
            )
        }
        saveState(sample)
        return sample
    }

    suspend fun clearAllData(currentSettings: AppSettings): NexoraState {
        val blank = SampleData.createFreshZeroState(
            userName = currentSettings.userName.ifBlank { defaultUserName },
            existingSettings = currentSettings.copy(onboardingCompleted = true)
        )
        saveState(blank)
        return blank
    }
}

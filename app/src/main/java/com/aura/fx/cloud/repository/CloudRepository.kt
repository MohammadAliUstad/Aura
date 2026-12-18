package com.aura.fx.cloud.repository

import com.aura.fx.cloud.model.Preset
import com.aura.fx.cloud.model.StoreTheme
import com.aura.fx.settings.model.AuraSettings
import kotlinx.coroutines.flow.Flow

/**
 * Firestore keeps its own offline cache, so anything saved offline syncs when the phone is back
 * online. Nothing here is needed for the effects themselves.
 */
interface CloudRepository {
    val available: Boolean

    suspend fun backup(settings: AuraSettings): Result<Unit>
    suspend fun restore(): Result<AuraSettings?>

    fun presets(uid: String): Flow<List<Preset>>
    suspend fun savePreset(name: String, settings: AuraSettings): Result<Unit>
    suspend fun deletePreset(id: String): Result<Unit>

    fun storeThemes(): Flow<List<StoreTheme>>
    suspend fun publishTheme(name: String, settings: AuraSettings): Result<Unit>
    fun countDownload(id: String)
}

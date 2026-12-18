package com.aura.fx.cloud.repository

import com.aura.fx.auth.repository.AuthRepository
import com.aura.fx.cloud.model.Preset
import com.aura.fx.cloud.model.StoreTheme
import com.aura.fx.settings.datastore.SettingsDataStore
import com.aura.fx.settings.model.AuraSettings
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/**
 * Firestore layout:
 *   users/{uid}                 settings (JSON), updatedAt          backup
 *   users/{uid}/presets/{id}    name, settings, updatedAt           saved looks
 *   themes/{id}                 name, author, authorUid, settings,  the public store
 *                               downloads, createdAt
 */
class CloudRepositoryImpl(
    private val auth: AuthRepository
) : CloudRepository {

    override val available: Boolean get() = auth.available

    private val db: FirebaseFirestore? = if (auth.available) FirebaseFirestore.getInstance() else null

    private fun requireDb() = db ?: error("Cloud features aren't set up in this build yet.")
    private fun uid() = auth.user.value?.uid ?: error("Sign in first.")

    override suspend fun backup(settings: AuraSettings) = runCatching {
        requireDb().collection("users").document(uid()).set(
            mapOf("settings" to SettingsDataStore.encode(settings), "updatedAt" to Timestamp.now())
        ).await()
        Unit
    }.onFailure { Timber.w(it, "Backup failed") }

    override suspend fun restore() = runCatching {
        val doc = requireDb().collection("users").document(uid()).get().await()
        doc.getString("settings")?.let(SettingsDataStore::decode)
    }.onFailure { Timber.w(it, "Restore failed") }

    override fun presets(uid: String): Flow<List<Preset>> {
        val firestore = db ?: return flowOf(emptyList())
        return callbackFlow {
            val reg = firestore.collection("users").document(uid).collection("presets")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snap, e ->
                    if (e != null) Timber.w(e, "Presets listener failed")
                    trySend(snap?.documents.orEmpty().map {
                        Preset(it.id, it.getString("name").orEmpty(), it.getString("settings").orEmpty())
                    })
                }
            awaitClose { reg.remove() }
        }
    }

    override suspend fun savePreset(name: String, settings: AuraSettings) = runCatching {
        requireDb().collection("users").document(uid()).collection("presets").add(
            mapOf("name" to name, "settings" to SettingsDataStore.encode(settings), "updatedAt" to Timestamp.now())
        ).await()
        Unit
    }

    override suspend fun deletePreset(id: String) = runCatching {
        requireDb().collection("users").document(uid()).collection("presets").document(id).delete().await()
        Unit
    }

    override fun storeThemes(): Flow<List<StoreTheme>> {
        val firestore = db ?: return flowOf(emptyList())
        return callbackFlow {
            val reg = firestore.collection("themes")
                .orderBy("downloads", Query.Direction.DESCENDING)
                .limit(100)
                .addSnapshotListener { snap, e ->
                    if (e != null) Timber.w(e, "Store listener failed")
                    trySend(snap?.documents.orEmpty().map {
                        StoreTheme(
                            id = it.id,
                            name = it.getString("name").orEmpty(),
                            author = it.getString("author").orEmpty(),
                            settingsJson = it.getString("settings").orEmpty(),
                            downloads = it.getLong("downloads") ?: 0,
                        )
                    })
                }
            awaitClose { reg.remove() }
        }
    }

    override suspend fun publishTheme(name: String, settings: AuraSettings) = runCatching {
        val u = auth.user.value ?: error("Sign in first.")
        requireDb().collection("themes").add(
            mapOf(
                "name" to name.trim().take(40),
                "author" to (u.name ?: "Anonymous"),
                "authorUid" to u.uid,
                "settings" to SettingsDataStore.encode(settings),
                "downloads" to 0L,
                "createdAt" to Timestamp.now(),
            )
        ).await()
        Unit
    }

    override fun countDownload(id: String) {
        db?.collection("themes")?.document(id)?.update("downloads", FieldValue.increment(1))
    }
}

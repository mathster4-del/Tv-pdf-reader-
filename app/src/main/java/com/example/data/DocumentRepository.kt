package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AutoTurnInterval
import com.example.model.ReaderSettings
import com.example.model.ReadingMode
import com.example.model.RecentDocument
import com.example.model.ZoomMode
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.tvPdfDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tv_pdf_reader_prefs"
)

class DocumentRepository(private val context: Context) {

    private object Keys {
        val RECENT_DOCUMENTS_JSON = stringPreferencesKey("recent_documents_json")
        val READING_MODE = stringPreferencesKey("reading_mode")
        val ZOOM_MODE = stringPreferencesKey("zoom_mode")
        val AUTO_TURN_INTERVAL = stringPreferencesKey("auto_turn_interval")
    }

    val recentDocumentsFlow: Flow<List<RecentDocument>> =
        context.tvPdfDataStore.data.map { prefs ->
            decodeDocuments(prefs[Keys.RECENT_DOCUMENTS_JSON])
        }

    val readerSettingsFlow: Flow<ReaderSettings> =
        context.tvPdfDataStore.data.map { prefs ->
            ReaderSettings(
                readingMode = ReadingMode.fromName(prefs[Keys.READING_MODE]),
                zoomMode = ZoomMode.fromName(prefs[Keys.ZOOM_MODE]),
                autoTurnInterval = AutoTurnInterval.fromName(prefs[Keys.AUTO_TURN_INTERVAL])
            )
        }

    suspend fun getRecentDocument(uri: String): RecentDocument? {
        return recentDocumentsFlow.first().firstOrNull { it.uri == uri }
    }

    suspend fun upsertRecentDocument(document: RecentDocument) {
        context.tvPdfDataStore.edit { prefs ->
            val current = decodeDocuments(prefs[Keys.RECENT_DOCUMENTS_JSON]).toMutableList()
            current.removeAll { it.uri == document.uri }
            current.add(0, document)
            val trimmed = current.take(MAX_RECENT_DOCUMENTS)
            prefs[Keys.RECENT_DOCUMENTS_JSON] = encodeDocuments(trimmed)
        }
    }

    suspend fun updatePageProgress(uri: String, lastPage: Int, totalPages: Int) {
        context.tvPdfDataStore.edit { prefs ->
            val current = decodeDocuments(prefs[Keys.RECENT_DOCUMENTS_JSON]).toMutableList()
            val index = current.indexOfFirst { it.uri == uri }
            if (index >= 0) {
                val existing = current[index]
                current[index] = existing.copy(
                    lastPage = lastPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0)),
                    totalPages = totalPages,
                    lastOpenedAt = System.currentTimeMillis()
                )
                val updated = current.removeAt(index)
                current.add(0, updated)
                prefs[Keys.RECENT_DOCUMENTS_JSON] = encodeDocuments(current)
            }
        }
    }

    suspend fun removeRecentDocument(uri: String) {
        var thumbToDelete: String? = null
        context.tvPdfDataStore.edit { prefs ->
            val current = decodeDocuments(prefs[Keys.RECENT_DOCUMENTS_JSON]).toMutableList()
            val removed = current.firstOrNull { it.uri == uri }
            thumbToDelete = removed?.thumbnailPath
            current.removeAll { it.uri == uri }
            prefs[Keys.RECENT_DOCUMENTS_JSON] = encodeDocuments(current)
        }
        thumbToDelete?.let { path ->
            runCatching { File(path).delete() }
        }
    }

    suspend fun saveReadingMode(mode: ReadingMode) {
        context.tvPdfDataStore.edit { prefs ->
            prefs[Keys.READING_MODE] = mode.name
        }
    }

    suspend fun saveZoomMode(mode: ZoomMode) {
        context.tvPdfDataStore.edit { prefs ->
            prefs[Keys.ZOOM_MODE] = mode.name
        }
    }

    suspend fun saveAutoTurnInterval(interval: AutoTurnInterval) {
        context.tvPdfDataStore.edit { prefs ->
            prefs[Keys.AUTO_TURN_INTERVAL] = interval.name
        }
    }

    private fun encodeDocuments(documents: List<RecentDocument>): String {
        val array = JSONArray()
        documents.forEach { doc ->
            val obj = JSONObject().apply {
                put("uri", doc.uri)
                put("title", doc.title)
                put("lastPage", doc.lastPage)
                put("totalPages", doc.totalPages)
                put("lastOpenedAt", doc.lastOpenedAt)
                if (doc.thumbnailPath != null) {
                    put("thumbnailPath", doc.thumbnailPath)
                }
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeDocuments(json: String?): List<RecentDocument> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val uri = obj.optString("uri", "")
                    if (uri.isBlank()) continue
                    val thumb = obj.optString("thumbnailPath", "").ifBlank { null }
                    add(
                        RecentDocument(
                            uri = uri,
                            title = obj.optString("title", "Untitled PDF"),
                            lastPage = obj.optInt("lastPage", 0).coerceAtLeast(0),
                            totalPages = obj.optInt("totalPages", 1).coerceAtLeast(1),
                            lastOpenedAt = obj.optLong("lastOpenedAt", 0L),
                            thumbnailPath = thumb
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val MAX_RECENT_DOCUMENTS = 30
    }
}

package com.hibr.design.data

import android.content.Context
import com.hibr.design.model.Doc
import kotlinx.serialization.json.Json
import java.io.File

class ProjectStore(ctx: Context) {
    private val dir = File(ctx.filesDir, "projects").apply { mkdirs() }
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun save(doc: Doc) {
        try {
            val stamped = doc.copy(updatedAt = System.currentTimeMillis())
            val tmp = File(dir, "${doc.id}.tmp")
            tmp.writeText(json.encodeToString(Doc.serializer(), stamped))
            tmp.renameTo(File(dir, "${doc.id}.json"))
        } catch (_: Exception) {
        }
    }

    fun list(): List<Doc> =
        (dir.listFiles() ?: emptyArray())
            .filter { it.isFile && it.extension == "json" }
            .mapNotNull {
                try {
                    json.decodeFromString(Doc.serializer(), it.readText())
                } catch (_: Exception) {
                    null
                }
            }
            .sortedByDescending { it.updatedAt }

    fun delete(id: String) {
        File(dir, "$id.json").delete()
    }
}

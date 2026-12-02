package pe.perifonea.app
import android.content.Context
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import pe.perifonea.model.Project
import java.io.File

/** Atomic project catalog; the legacy preference is read only until first successful save. */
class ProjectStore(
    private val context: Context,
) {
    companion object {
        private val lock = Any()
    }

    private val catalog = AtomicFile(File(context.filesDir, "projects-v2.json"))
    private val prefs = context.getSharedPreferences("projects_v1", Context.MODE_PRIVATE)

    fun load(): List<Project> =
        synchronized(lock) {
            val rows = readRows()
            (0 until rows.length()).map { i ->
                val row = rows.getJSONObject(i)
                Project(
                    row.getString("id"),
                    row.getString("title").take(Project.MAX_TITLE),
                    row.getString("script").take(Project.MAX_SCRIPT),
                    row.getInt("seconds"),
                    offer = row.optString("offer"),
                    contact = row.optString("contact"),
                    slogan = row.optString("slogan"),
                    style = row.optString("style", "COMMERCIAL"),
                    clientId =
                        row.optString("clientId").takeIf {
                            it.isNotBlank() &&
                                it != "null"
                        },
                )
            }
        }

    private fun readRows(): JSONArray {
        val raw =
            try {
                catalog.readFully().toString(Charsets.UTF_8)
            } catch (
                e: java.io.FileNotFoundException,
            ) {
                if (catalog.baseFile.exists()) throw e
                prefs.getString("items", "[]")
                    ?: "[]"
            }
        return JSONArray(raw)
    }

    fun save(projects: List<Project>): Boolean =
        synchronized(lock) {
            val oldRows = readRows()
            val previous = (0 until oldRows.length()).map(oldRows::getJSONObject).associateBy { it.getString("id") }
            val rows = JSONArray()
            for (p in projects) {
                val old = previous[p.id]
                val row =
                    JSONObject()
                        .put("id", p.id)
                        .put("seconds", p.durationSeconds)
                        .put("offer", p.offer)
                        .put("contact", p.contact)
                        .put("slogan", p.slogan)
                        .put("style", p.style)
                        .put("clientId", p.clientId.orEmpty())
                writeTextField(row, old, "title", p.title, Project.MAX_TITLE)
                writeTextField(row, old, "script", p.script, Project.MAX_SCRIPT)
                rows.put(row)
            }
            val stream =
                try {
                    catalog.startWrite()
                } catch (e: java.io.IOException) {
                    android.util.Log.w("ProjectStore", "No se pudo iniciar el guardado", e)
                    return@synchronized false
                }
            val bytes = rows.toString().toByteArray(Charsets.UTF_8)
            try {
                stream.write(bytes)
                catalog.finishWrite(stream)
            } catch (e: java.io.IOException) {
                android.util.Log.w("ProjectStore", "No se pudo escribir el catálogo", e)
                catalog.failWrite(stream)
                return@synchronized false
            }
            runCatching { catalog.readFully().contentEquals(bytes) }.getOrDefault(false)
        }

    private fun writeTextField(
        row: JSONObject,
        old: JSONObject?,
        key: String,
        value: String,
        limit: Int,
    ) {
        val stored = old?.optString(key).orEmpty()
        val originalKey = "original_" + key
        if (old?.has(originalKey) == true) row.put(originalKey, old.getString(originalKey))
        if (stored.length > limit && stored.take(limit) == value) {
            row.put(key, stored)
        } else {
            if (stored.length > limit && !row.has(originalKey)) row.put(originalKey, stored)
            row.put(key, value)
        }
    }

    fun deleteProject(id: String): Pair<List<Project>, Boolean> =
        synchronized(lock) {
            val root = File(context.filesDir.canonicalFile, "studio")
            val folder = File(root, id)
            require(
                id.isNotBlank() && folder.name == id && folder.canonicalFile == folder.absoluteFile &&
                    folder.canonicalFile.parentFile == root.absoluteFile,
            )
            val current = load()
            require(current.any { it.id == id })
            val next = current.filterNot { it.id == id }
            check(save(next))
            val cleaned =
                runCatching {
                    // Delete symbolic links themselves, never descend into their targets.
                    fun remove(file: File): Boolean {
                        if (android.system.OsConstants.S_ISLNK(
                                android.system.Os
                                    .lstat(file.path)
                                    .st_mode,
                            )
                        ) {
                            return file.delete()
                        }
                        return (!file.isDirectory || file.listFiles()?.all(::remove) == true) && file.delete()
                    }
                    (!folder.exists() || remove(folder)) && StudioSettingsStore(context, id).clear()
                }.getOrDefault(false)
            next to cleaned
        }
}

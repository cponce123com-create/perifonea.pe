package pe.perifonea.app
import android.content.Context
import android.util.AtomicFile
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import pe.perifonea.model.Project

/** Atomic project catalog; the legacy preference is read only until first successful save. */
class ProjectStore(context: Context) {
    companion object { private val lock=Any() }
    private val catalog=AtomicFile(File(context.filesDir,"projects-v2.json"))
    private val prefs = context.getSharedPreferences("projects_v1", Context.MODE_PRIVATE)
    fun load(): List<Project> = synchronized(lock) {
        val raw=try{catalog.readFully().toString(Charsets.UTF_8)}catch(e:java.io.FileNotFoundException){if(catalog.baseFile.exists())throw e;prefs.getString("items","[]")?:"[]"}
        val rows = JSONArray(raw)
        (0 until rows.length()).map { i ->
            val row = rows.getJSONObject(i)
            Project(row.getString("id"), row.getString("title"), row.getString("script"), row.getInt("seconds"),offer=row.optString("offer"),contact=row.optString("contact"),slogan=row.optString("slogan"),style=row.optString("style","COMMERCIAL"),clientId=row.optString("clientId").takeIf{it.isNotBlank()&&it!="null"})
        }
    }
    fun save(projects: List<Project>): Boolean = synchronized(lock) {
        val rows = JSONArray()
        projects.forEach { p -> rows.put(JSONObject().put("id",p.id).put("title",p.title).put("script",p.script).put("seconds",p.durationSeconds).put("offer",p.offer).put("contact",p.contact).put("slogan",p.slogan).put("style",p.style).put("clientId",p.clientId.orEmpty())) }
        val stream=try{catalog.startWrite()}catch(e:java.io.IOException){return@synchronized false}
        val bytes=rows.toString().toByteArray(Charsets.UTF_8)
        try{stream.write(bytes);catalog.finishWrite(stream)}catch(e:Exception){catalog.failWrite(stream);return@synchronized false}
        runCatching{catalog.readFully().contentEquals(bytes)}.getOrDefault(false)
    }
}

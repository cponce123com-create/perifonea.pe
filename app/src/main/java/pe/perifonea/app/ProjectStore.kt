package pe.perifonea.app
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import pe.perifonea.model.Project

/** Initial metadata store. Timeline persistence will be added before editor integration. */
class ProjectStore(context: Context) {
    private val prefs = context.getSharedPreferences("projects_v1", Context.MODE_PRIVATE)
    fun load(): List<Project> {
        val rows = JSONArray(prefs.getString("items", "[]") ?: "[]")
        return (0 until rows.length()).map { i ->
            val row = rows.getJSONObject(i)
            Project(row.getString("id"), row.getString("title"), row.getString("script"), row.getInt("seconds"))
        }
    }
    fun save(projects: List<Project>): Boolean {
        val rows = JSONArray()
        projects.forEach { p -> rows.put(JSONObject().put("id",p.id).put("title",p.title).put("script",p.script).put("seconds",p.durationSeconds)) }
        return prefs.edit().putString("items",rows.toString()).commit()
    }
}

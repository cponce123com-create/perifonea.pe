package pe.perifonea.app

import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.perifonea.model.Project
import java.io.File
import java.util.UUID

class LegacyCatalogTest {
    @Test
    fun unrelatedAndExplicitEditsPreserveOriginalText() {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val root = File(base.cacheDir, UUID.randomUUID().toString()).apply { mkdirs() }
        val context =
            object : ContextWrapper(base) {
                override fun getFilesDir(): File = root
            }
        val file = File(root, "projects-v2.json")
        val title = "a".repeat(Project.MAX_TITLE) + " final"
        val script = "b".repeat(Project.MAX_SCRIPT) + " final"
        val other = Project("new", "Otro")
        try {
            val old =
                JSONObject()
                    .put("id", "old")
                    .put("title", title)
                    .put("script", script)
                    .put("seconds", 30)
            file.writeText(JSONArray().put(old).toString())
            val store = ProjectStore(context)
            val preview = store.load().single()
            assertTrue(store.save(listOf(other, preview)))

            fun saved() = JSONArray(file.readText()).getJSONObject(1)
            assertEquals(title, saved().getString("title"))
            assertEquals(script, saved().getString("script"))
            assertTrue(store.save(listOf(other, preview.copy(script = "Revisado"))))
            assertTrue(store.save(store.load()))
            assertEquals("Revisado", saved().getString("script"))
            assertEquals(script, saved().getString("original_script"))
            assertEquals(title, saved().getString("title"))
        } finally {
            root.deleteRecursively()
        }
    }
}

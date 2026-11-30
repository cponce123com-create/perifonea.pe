package pe.perifonea.app
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID
@RunWith(AndroidJUnit4::class)
class AtomicTextMigrationTest{
    @Test fun retainsLegacyAndReopensNewValue(){
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val namespace="migration_"+UUID.randomUUID().toString().replace("-","")
        val prefs=context.getSharedPreferences(namespace,Context.MODE_PRIVATE)
        try{
            assertTrue(prefs.edit().putString("items","[1]").commit())
            val store=AtomicTextStore(context,namespace,"items")
            assertEquals("[1]",store.read())
            assertTrue(store.write("[2]"))
            assertEquals("[2]",AtomicTextStore(context,namespace,"items").read())
            assertEquals("[1]",prefs.getString("items",null))
        }finally{
            context.deleteSharedPreferences(namespace)
            File(context.filesDir,"atomic-text/$namespace").deleteRecursively()
        }
    }
}

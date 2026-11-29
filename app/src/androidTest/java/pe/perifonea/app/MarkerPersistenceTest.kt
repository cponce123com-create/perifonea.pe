package pe.perifonea.app
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
@RunWith(AndroidJUnit4::class)
class MarkerPersistenceTest{
    @Test fun markersPersistAndOldProjectsStillLoad(){
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val store=StudioSettingsStore(context,UUID.randomUUID().toString())
        try{
            assertTrue(store.deserialize("{}").markers.isEmpty())
            val settings=StudioSettings(markers=listOf(0f,1.25f,8f,240f))
            assertTrue(store.write(settings))
            assertEquals(settings,store.read())
            assertTrue(runCatching{StudioSettings(markers=listOf(Float.NaN))}.isFailure)
            assertTrue(runCatching{StudioSettings(markers=listOf(1f,1f))}.isFailure)
        }finally{store.clear()}
    }
}

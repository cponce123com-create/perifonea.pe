package pe.perifonea.app

import android.content.ContextWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import pe.perifonea.model.Project

@RunWith(AndroidJUnit4::class)
class ProjectDeletionTest {
    private fun exercise(fail:Boolean){
        val base=InstrumentationRegistry.getInstrumentation().targetContext
        val root=File(base.cacheDir,UUID.randomUUID().toString()).apply{mkdirs()}
        val context=object:ContextWrapper(base){override fun getFilesDir()=root}
        val id=UUID.randomUUID().toString()
        val settings=StudioSettingsStore(context,id)
        val audio=File(root,"studio/$id/VOICE.wav").apply{parentFile!!.mkdirs();writeText("voz")}
        val store=ProjectStore(context)
        val other=Project("other","Otro")
        try{
            assertTrue(store.save(listOf(Project(id,"Spot"),other)))
            assertTrue(settings.write(StudioSettings(markers=listOf(1f))))
            if(fail){
                // Keep the catalog readable while rejecting both replacement and in-place writes.
                android.system.Os.chmod(File(root,"projects-v2.json").path,292) // 0444
                android.system.Os.chmod(root.path,365) // 0555
                assertTrue(runCatching{store.deleteProject(id)}.exceptionOrNull() is IllegalStateException)
                assertTrue(audio.exists())
                assertEquals(listOf(1f),settings.read().markers)
                assertEquals(2,store.load().size)
            }else{
                assertTrue(store.deleteProject(id).second)
                assertEquals(listOf(other),store.load())
                assertFalse(audio.parentFile!!.exists())
                assertTrue(settings.read().markers.isEmpty())
            }
        }finally{android.system.Os.chmod(root.path,448);settings.clear();root.deleteRecursively()}
    }
    @Test fun deletesOnlySelectedProject()=exercise(false)
    @Test fun failedCatalogWriteKeepsAudioAndMarkers()=exercise(true)
}

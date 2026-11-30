package pe.perifonea.app

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ProjectCatalogMigrationTest{
    @Test fun legacyProjectsSurviveFirstAtomicSaveAndReopen(){
        val base=InstrumentationRegistry.getInstrumentation().targetContext
        val suffix=UUID.randomUUID().toString()
        val isolated=File(base.cacheDir,"catalog-test-"+suffix).apply{mkdirs()}
        val context=object:ContextWrapper(base){
            override fun getFilesDir():File=isolated
            override fun getSharedPreferences(name:String,mode:Int):SharedPreferences=
                base.getSharedPreferences(name+"-"+suffix,mode)
        }
        val prefs=context.getSharedPreferences("projects_v1",Context.MODE_PRIVATE)
        try{
            val id=UUID.randomUUID().toString()
            val raw=JSONArray().put(JSONObject().put("id",id).put("title","Proyecto anterior").put("script","Guion original").put("seconds",30).put("offer","Oferta")).toString()
            assertTrue(prefs.edit().putString("items",raw).commit())
            val store=ProjectStore(context)
            val before=store.load()
            assertEquals(1,before.size)
            assertEquals(id,before.single().id)
            assertEquals("Guion original",before.single().script)
            assertEquals("Oferta",before.single().offer)
            val updated=before.map{it.copy(title="Proyecto actualizado")}
            assertTrue(store.save(updated))
            assertEquals(updated,ProjectStore(context).load())
            assertEquals(raw,prefs.getString("items",null))
            assertTrue(File(isolated,"projects-v2.json").isFile)
        }finally{
            base.deleteSharedPreferences("projects_v1-"+suffix)
            isolated.deleteRecursively()
        }
    }
}

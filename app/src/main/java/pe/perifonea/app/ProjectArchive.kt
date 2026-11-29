package pe.perifonea.app
import android.content.Context
import android.net.Uri
import pe.perifonea.audio.WaveSource
import pe.perifonea.model.Project
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.json.JSONObject

/** Versioned single-project backups. Restores as a new project, never overwrites existing data. */
class ProjectArchive(private val context:Context){
    companion object{
        private const val TOTAL_LIMIT=800_000_000L
        private const val AUDIO_LIMIT=50_000_000L
        private const val META_LIMIT=1_000_000L
        private val assetName=Regex("assets/[a-f0-9-]{36}\\.wav")
        private val primaryNames=StudioSlot.entries.map{it.name+".wav"}.toSet()
    }
    private fun safeId(id:String):String{require(id.matches(Regex("[A-Za-z0-9_-]{1,80}")));return id}
    private fun dir(id:String)=File(context.filesDir,"studio/"+safeId(id))
    private fun copyBounded(input:InputStream,output:OutputStream,limit:Long):Long{
        val buf=ByteArray(32768);var size=0L
        while(true){val n=input.read(buf);if(n<0)break;size+=n;require(size<=limit){"El respaldo supera el tamaño permitido"};output.write(buf,0,n)}
        return size
    }
    fun export(project:Project,uri:Uri){
        val source=dir(project.id)
        val store=StudioSettingsStore(context,project.id)
        val settings=store.read()
        val meta=JSONObject().put("schema",1).put("title",project.title).put("script",project.script).put("seconds",project.durationSeconds).put("offer",project.offer).put("contact",project.contact).put("slogan",project.slogan).put("style",project.style).put("settings",JSONObject(store.serialize(settings)))
        val items=primaryNames.filter{File(source,it).isFile}+settings.extras.map{"assets/"+it.assetId+".wav"}.distinct()
        // Validate before opening the user destination.
        val bytes=meta.toString().toByteArray(Charsets.UTF_8)
        require(bytes.size<=META_LIMIT)
        var expectedBytes=bytes.size.toLong()
        for(name in items){
            val f=File(source,name);require(f.isFile){"Falta un audio del proyecto"}
            require(f.length()<=AUDIO_LIMIT);WaveSource(f).use{}
            expectedBytes+=f.length();require(expectedBytes<=TOTAL_LIMIT){"Respaldo demasiado grande"}
        }
        var total=0L
        requireNotNull(context.contentResolver.openOutputStream(uri,"wt")).use{out->
            ZipOutputStream(out.buffered()).use{zip->
                zip.putNextEntry(ZipEntry("project.json"));zip.write(bytes);zip.closeEntry();total+=bytes.size
                for(name in items){
                    val f=File(source,name);require(f.isFile){"Falta un audio del proyecto"}
                    WaveSource(f).use{}
                    zip.putNextEntry(ZipEntry(name));total+=f.inputStream().use{copyBounded(it,zip,minOf(AUDIO_LIMIT,TOTAL_LIMIT-total))};zip.closeEntry()
                }
            }
        }
    }
    fun restore(uri:Uri):Project{
        val id=UUID.randomUUID().toString();val target=dir(id)
        require(!target.exists()&&target.mkdirs())
        val store=StudioSettingsStore(context,id)
        var success=false
        try{
            var total=0L;val seen=mutableSetOf<String>()
            requireNotNull(context.contentResolver.openInputStream(uri)).use{input->
                ZipInputStream(input.buffered()).use{zip->
                    while(true){
                        val entry=zip.nextEntry?:break;val name=entry.name
                        require(!entry.isDirectory && (name=="project.json"||name in primaryNames||assetName.matches(name))){"Entrada de respaldo no permitida"}
                        require(seen.add(name)&&seen.size<=33){"Entradas duplicadas o demasiados archivos"}
                        val file=File(target,name);file.parentFile?.mkdirs()
                        val limit=if(name=="project.json")META_LIMIT else AUDIO_LIMIT
                        total+=file.outputStream().use{copyBounded(zip,it,minOf(limit,TOTAL_LIMIT-total))}
                        zip.closeEntry()
                        if(name!="project.json")WaveSource(file).use{}
                    }
                }
            }
            require("project.json" in seen){"Respaldo sin metadatos"}
            val metadata=JSONObject(File(target,"project.json").readText())
            require(metadata.getInt("schema")==1){"Versión de respaldo no compatible"}
            val project=Project(id,metadata.getString("title"),metadata.getString("script"),metadata.getInt("seconds"),offer=metadata.optString("offer"),contact=metadata.optString("contact"),slogan=metadata.optString("slogan"),style=metadata.optString("style","COMMERCIAL"))
            val settings=store.deserialize(metadata.getJSONObject("settings").toString())
            val expected=settings.extras.map{"assets/"+it.assetId+".wav"}.toSet()
            require(expected==seen.filter{it.startsWith("assets/")}.toSet()){"Activos faltantes o inesperados"}
            check(store.write(settings)){"No se pudo guardar configuración"}
            File(target,"project.json").delete();success=true
            return project
        }finally{if(!success){target.deleteRecursively();store.clear()}}
    }
    /** Used only when a restored project cannot be committed to the project catalog. */
    fun discardRestored(project:Project){dir(project.id).deleteRecursively();StudioSettingsStore(context,project.id).clear()}
}

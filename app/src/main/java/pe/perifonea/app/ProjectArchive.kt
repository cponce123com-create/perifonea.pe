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
import java.util.zip.ZipFile
import java.util.zip.CRC32
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.ZipOutputStream
import org.json.JSONObject

/** Versioned single-project backups. Restores as a new project, never overwrites existing data. */
class ProjectArchive(private val context:Context,private val maxExpandedBytes:Long=800_000_000L){
    init{require(maxExpandedBytes in 1..TOTAL_LIMIT)}
    companion object{
        private const val ZIP_LIMIT=850_000_000L
        private const val MAX_RATIO=250L
        private const val TOTAL_LIMIT=800_000_000L
        private const val AUDIO_LIMIT=50_000_000L
        private const val META_LIMIT=1_000_000L
        private val assetName=Regex("assets/[a-f0-9-]{36}\\.wav")
        private val primaryNames=StudioSlot.entries.map{it.name+".wav"}.toSet()
    }
    private fun checkSpace(dir:File,bytes:Long){require(dir.usableSpace>=bytes){"Espacio insuficiente para copiar el respaldo."}}
    private fun safeId(id:String):String{require(id.matches(Regex("[A-Za-z0-9_-]{1,80}")));return id}
    private fun dir(id:String)=File(context.filesDir,"studio/"+safeId(id))
    private fun copyBounded(input:InputStream,output:OutputStream,limit:Long,checkpoint:()->Unit={},crc:CRC32?=null):Long{
        val buf=ByteArray(32768);var size=0L
        while(true){checkpoint();val n=input.read(buf);if(n<0)break;size+=n;require(size<=limit){"El respaldo supera el tamaño permitido"};crc?.update(buf,0,n);output.write(buf,0,n)}
        return size
    }
    fun export(project:Project,uri:Uri,checkpoint:()->Unit={}){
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
            checkpoint();val f=File(source,name);require(f.isFile){"Falta un audio del proyecto"}
            require(f.length()<=AUDIO_LIMIT);WaveSource(f).use{}
            expectedBytes+=f.length();require(expectedBytes<=maxExpandedBytes){"Respaldo demasiado grande"}
        }
        checkSpace(context.cacheDir,expectedBytes+expectedBytes/1000+65536)
        val tmp=File.createTempFile("export-",".zip",context.cacheDir)
        try{
            var total=0L
            ZipOutputStream(tmp.outputStream().buffered()).use{zip->
                zip.setLevel(0) // bound expansion, including legitimate long silent WAVs
                zip.putNextEntry(ZipEntry("project.json"));zip.write(bytes);zip.closeEntry();total+=bytes.size
                for(name in items){
                    checkpoint();val f=File(source,name)
                    zip.putNextEntry(ZipEntry(name))
                    total+=f.inputStream().use{copyBounded(it,zip,minOf(AUDIO_LIMIT,maxExpandedBytes-total),checkpoint)}
                    zip.closeEntry()
                }
            }
            checkpoint()
            if(uri.scheme=="file"){
                val dest=File(requireNotNull(uri.path)).canonicalFile
                require(!dest.path.startsWith(File(context.filesDir,"studio").canonicalPath+File.separator)){"No se permite sobrescribir audios del estudio"}
                checkSpace(requireNotNull(dest.parentFile),tmp.length())
                val sibling=File.createTempFile(".perifonea-",".tmp",requireNotNull(dest.parentFile))
                try{
                    sibling.outputStream().use{out->tmp.inputStream().use{copyBounded(it,out,ZIP_LIMIT,checkpoint)};out.fd.sync()}
                    checkpoint();Files.move(sibling.toPath(),dest.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)
                }finally{sibling.delete()}
            }else{
                // SAF providers do not promise atomic replacement; write only after a full private ZIP exists.
                requireNotNull(context.contentResolver.openOutputStream(uri,"wt")).use{out->tmp.inputStream().use{copyBounded(it,out,ZIP_LIMIT,checkpoint)}}
            }
        }finally{tmp.delete()}
    }
    fun restore(uri:Uri,checkpoint:()->Unit={}):Project{
        val id=UUID.randomUUID().toString();val target=dir(id)
        val root=File(context.filesDir,"studio").apply{mkdirs()}
        val stage=File(root,".restore-"+id)
        require(!target.exists()&&stage.mkdir())
        val store=StudioSettingsStore(context,id)
        var success=false;var published=false
        try{
            val incoming=File(stage,"incoming.zip")
            val length=context.contentResolver.openAssetFileDescriptor(uri,"r")?.use{it.length}?:-1L
            checkSpace(stage,length.coerceAtLeast(32768L))
            requireNotNull(context.contentResolver.openInputStream(uri)).use{input->
                incoming.outputStream().use{copyBounded(input,it,ZIP_LIMIT,{checkpoint();if(length<0)checkSpace(stage,32768L)})}
            }
            var total=0L;val seen=mutableSetOf<String>()
            ZipFile(incoming).use{zip->
                val entries=zip.entries()
                while(entries.hasMoreElements()){
                    checkpoint();val entry=entries.nextElement();val name=entry.name
                    require(!entry.isDirectory && (name=="project.json"||name in primaryNames||assetName.matches(name))){"Entrada de respaldo no permitida"}
                    require(seen.add(name)&&seen.size<=33){"Entradas duplicadas o demasiados archivos"}
                    val file=File(stage,name).canonicalFile
                    require(file.path.startsWith(stage.canonicalPath+File.separator)){"Ruta fuera del destino"}
                    val limit=if(name=="project.json")META_LIMIT else AUDIO_LIMIT
                    require(entry.size in 0..minOf(limit,maxExpandedBytes-total)&&entry.compressedSize in 0..ZIP_LIMIT){"Tamaño ZIP inválido"}
                    require(entry.size<=65536 || entry.size<=entry.compressedSize.coerceAtLeast(1)*MAX_RATIO){"Ratio de compresión excesivo"}
                    checkSpace(stage,entry.size)
                    file.parentFile?.mkdirs()
                    val crc=CRC32()
                    val written=zip.getInputStream(entry).use{input->file.outputStream().use{copyBounded(input,it,minOf(limit,entry.size),checkpoint,crc)}}
                    require(written==entry.size && crc.value==entry.crc){"ZIP truncado o CRC incorrecto"}
                    total+=written
                    if(name!="project.json")WaveSource(file).use{}
                }
            }
            check(incoming.delete())
            require("project.json" in seen){"Respaldo sin metadatos"}
            val metadata=JSONObject(File(stage,"project.json").readText())
            require(metadata.getInt("schema")==1){"Versión de respaldo no compatible"}
            val project=Project(id,metadata.getString("title"),metadata.getString("script"),metadata.getInt("seconds"),offer=metadata.optString("offer"),contact=metadata.optString("contact"),slogan=metadata.optString("slogan"),style=metadata.optString("style","COMMERCIAL"))
            val settings=store.deserialize(metadata.getJSONObject("settings").toString())
            val expected=settings.extras.map{"assets/"+it.assetId+".wav"}.toSet()
            require(expected==seen.filter{it.startsWith("assets/")}.toSet()){"Activos faltantes o inesperados"}
            checkpoint();check(store.write(settings)){"No se pudo guardar configuración"}
            check(File(stage,"project.json").delete())
            File(stage,".restore-pending").writeText(id)
            checkpoint();check(stage.renameTo(target)){"No se pudo publicar la copia"};published=true
            checkpoint();success=true
            return project
        }finally{if(!success){stage.deleteRecursively();if(published)target.deleteRecursively();store.clear()}}
    }
    fun confirmRestored(project:Project){File(dir(project.id),".restore-pending").delete()}
    /** Only a newly restored copy is eligible for cleanup. */
    fun discardRestored(project:Project){dir(project.id).deleteRecursively();StudioSettingsStore(context,project.id).clear()}
    /** Recover only explicitly marked, old uncommitted copies. Never scan/delete ordinary audio folders. */
    fun cleanupInterruptedRestores(catalogIds:Set<String>){
        val cutoff=System.currentTimeMillis()-86400000L
        File(context.filesDir,"studio").listFiles()?.forEach{d->
            if(!d.isDirectory||d.lastModified()>=cutoff)return@forEach
            if(d.name.matches(Regex("\\.restore-[a-f0-9-]{36}"))){if(d.deleteRecursively())StudioSettingsStore(context,d.name.removePrefix(".restore-")).clear();return@forEach}
            val marker=File(d,".restore-pending")
            if(marker.isFile && d.name.matches(Regex("[a-f0-9-]{36}")) && marker.readText()==d.name){
                if(d.name in catalogIds)marker.delete() else {d.deleteRecursively();StudioSettingsStore(context,d.name).clear()}
            }
        }
    }
}

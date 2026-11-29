package pe.perifonea.app
import android.content.Context
import android.net.Uri
import pe.perifonea.audio.*
import java.io.File
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

data class LibraryItem(val id:String,val title:String,val category:String,val favorite:Boolean=false){
    init{require(id.matches(Regex("[a-zA-Z0-9_-]{1,80}")) && title.isNotBlank())}
}
class AudioLibrary(context:Context){
    private val app=context.applicationContext
    private val dir=File(app.filesDir,"audio_library").apply{mkdirs()}
    private val prefs=app.getSharedPreferences("audio_library_v1",Context.MODE_PRIVATE)
    private val builtins=OriginalSound.entries.map{LibraryItem("fx_"+it.name,it.label,"Efectos")}+
        BedStyle.entries.map{LibraryItem("bed_"+it.name,it.label,"Música")}
    fun list():List<LibraryItem>{
        val favorites=prefs.getStringSet("favorites",emptySet()).orEmpty()
        val rows=JSONArray(prefs.getString("items","[]")?:"[]")
        return (builtins+(0 until rows.length()).map{i->val r=rows.getJSONObject(i);LibraryItem(r.getString("id"),r.getString("title"),r.getString("category"))}).map{it.copy(favorite=it.id in favorites)}
    }
    @Synchronized fun favorite(item:LibraryItem){
        val next=prefs.getStringSet("favorites",emptySet()).orEmpty().toMutableSet()
        if(item.id in next)next.remove(item.id)else next.add(item.id)
        check(prefs.edit().putStringSet("favorites",next).commit()){"No se pudo guardar favorito"}
    }
    @Synchronized fun materialize(item:LibraryItem):File{
        val f=File(dir,item.id+".wav")
        if(f.isFile)return f
        val temp=File.createTempFile("library",".wav",dir)
        try{
            temp.outputStream().buffered().use{out->
                when{
                    item.id.startsWith("fx_")->OriginalSounds.render(OriginalSound.valueOf(item.id.removePrefix("fx_")),out)
                    item.id.startsWith("bed_")->SpotBed.render(BedStyle.valueOf(item.id.removePrefix("bed_")),30,out)
                    else->error("Archivo no disponible")
                }
            }
            WaveSource(temp).use{}
            check(temp.renameTo(f)){"No se pudo guardar recurso"}
            return f
        }finally{temp.delete()}
    }
    @Synchronized fun rename(item:LibraryItem,title:String,category:String){
        require(!item.id.startsWith("fx_")&&!item.id.startsWith("bed_")&&title.isNotBlank())
        require(category in listOf("Música","Efectos","Locución"))
        val rows=JSONArray(prefs.getString("items","[]")?:"[]")
        val row=(0 until rows.length()).map{rows.getJSONObject(it)}.firstOrNull{it.getString("id")==item.id}?:error("Recurso no encontrado")
        row.put("title",title.trim().take(100)).put("category",category)
        check(prefs.edit().putString("items",rows.toString()).commit()){"No se pudo actualizar"}
    }
    @Synchronized fun remove(item:LibraryItem){
        require(!item.id.startsWith("fx_")&&!item.id.startsWith("bed_"))
        val rows=JSONArray(prefs.getString("items","[]")?:"[]")
        val next=JSONArray()
        for(i in 0 until rows.length()){val row=rows.getJSONObject(i);if(row.getString("id")!=item.id)next.put(row)}
        val favorites=prefs.getStringSet("favorites",emptySet()).orEmpty().toMutableSet().apply{remove(item.id)}
        check(prefs.edit().putString("items",next.toString()).putStringSet("favorites",favorites).commit()){"No se pudo actualizar"}
        File(dir,item.id+".wav").delete()
    }
    @Synchronized fun add(uri:Uri,title:String,category:String):LibraryItem{
        val rows=JSONArray(prefs.getString("items","[]")?:"[]")
        require(rows.length()<100){"Límite inicial: 100 audios importados"}
        val item=LibraryItem(UUID.randomUUID().toString(),title.trim().ifBlank{"Audio importado"}.take(100),category)
        val target=File(dir,item.id+".wav")
        try{
            AudioImport.convert(app,uri,target)
            rows.put(JSONObject().put("id",item.id).put("title",item.title).put("category",item.category))
            check(prefs.edit().putString("items",rows.toString()).commit()){"No se pudo guardar el catálogo"}
            return item
        }catch(e:Exception){target.delete();throw e}
    }
}

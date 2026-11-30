package pe.perifonea.app
import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException

/** Atomic migration of a single legacy string. Legacy preferences remain intact. */
class AtomicTextStore(context:Context,namespace:String,private val key:String){
    init{require(namespace.matches(Regex("[a-zA-Z0-9_]+"))&&key.matches(Regex("[a-zA-Z0-9_]+")))}
    private val prefs=context.getSharedPreferences(namespace,Context.MODE_PRIVATE)
    private val file=AtomicFile(File(context.filesDir,"atomic-text/$namespace/$key.json"))
    companion object{private val lock=Any()}
    fun read(default:String?=null):String?=synchronized(lock){
        try{file.readFully().toString(Charsets.UTF_8)}
        catch(e:FileNotFoundException){
            if(file.baseFile.exists()||File(file.baseFile.path+".bak").exists())throw e
            prefs.getString(key,default)
        }
    }
    fun write(value:String):Boolean=synchronized(lock){
        val bytes=value.toByteArray(Charsets.UTF_8)
        val stream=try{file.startWrite()}catch(e:java.io.IOException){return@synchronized false}
        try{stream.write(bytes);file.finishWrite(stream)}
        catch(e:Exception){file.failWrite(stream);return@synchronized false}
        runCatching{file.readFully().contentEquals(bytes)}.getOrDefault(false)
    }
}

package pe.perifonea.app
import android.content.Context
import org.json.JSONObject

/** Local explicit replacement dictionary for brand names and regional pronunciation. */
class PronunciationStore(context:Context){
    private val prefs=context.getSharedPreferences("pronunciation_v1",0)
    fun read():Map<String,String>{
        val o=JSONObject(prefs.getString("items","{}")?:"{}")
        return o.keys().asSequence().associateWith{o.getString(it)}
    }
    fun write(items:Map<String,String>):Boolean{
        require(items.size<=100 && items.all{(key,value)->key.isNotBlank()&&value.isNotBlank()&&key.length<=80&&value.length<=160})
        val o=JSONObject();items.forEach{(k,v)->o.put(k,v)}
        return prefs.edit().putString("items",o.toString()).commit()
    }
    fun apply(text:String):String{
        val items=read()
        if(items.isEmpty())return text
        val keys=items.keys.sortedByDescending{it.length}
        val pattern=Regex("(?<![\\p{L}\\p{N}])(?:"+keys.joinToString("|"){Regex.escape(it)}+")(?![\\p{L}\\p{N}])",RegexOption.IGNORE_CASE)
        return pattern.replace(text){m->items.entries.firstOrNull{it.key.equals(m.value,true)}?.value?:m.value}
    }
}

package pe.perifonea.app

import android.content.Context
import pe.perifonea.audio.TrackEdit
import pe.perifonea.audio.MasterPreset
import pe.perifonea.audio.VoiceFx
import org.json.JSONObject
import org.json.JSONArray

data class ExtraClip(val id:String,val assetId:String,val slot:StudioSlot,val label:String,val edit:TrackEdit) {
    init { require(id.matches(Regex("[a-f0-9-]{36}")) && assetId.matches(Regex("[a-f0-9-]{36}")) && label.isNotBlank()) }
}
data class StudioSettings(val tracks: Map<StudioSlot,TrackEdit> = StudioSlot.entries.associateWith { TrackEdit(gain=it.defaultGain) },
    val ducking:Boolean=false,val enhance:Boolean=false,val exactDuration:Boolean=false,val extras:List<ExtraClip> = emptyList(),val preset:MasterPreset=MasterPreset.ORIGINAL,val noiseGate:Boolean=false,val voiceFx:VoiceFx=VoiceFx(),val intersampleProtection:Boolean=false,val loudnessTarget:Float?=null,val markers:List<Float> = emptyList()) {
    init { require(extras.size<=29 && extras.map{it.id}.distinct().size==extras.size);require(loudnessTarget==null||loudnessTarget in -24f..-12f);require(markers.size<=20&&markers.all{it.isFinite()&&it in 0f..240f}&&markers.distinct()==markers) }
}
class StudioSettingsStore(context:Context,private val projectId:String){
    private val prefs=context.getSharedPreferences("studio_settings_v1",Context.MODE_PRIVATE)
    private fun decode(t:JSONObject,defaultGain:Float)=TrackEdit(
        t.optDouble("gain",defaultGain.toDouble()).toFloat(),t.optDouble("offset",0.0).toFloat(),
        t.optDouble("start",0.0).toFloat(),t.optDouble("end",1.0).toFloat(),
        t.optDouble("fadeIn",0.0).toFloat(),t.optDouble("fadeOut",0.0).toFloat(),
        t.optDouble("pan",0.0).toFloat(),t.optBoolean("mute"),t.optBoolean("solo"))
    private fun encode(t:TrackEdit)=JSONObject().put("gain",t.gain.toDouble()).put("offset",t.offsetSeconds.toDouble())
        .put("start",t.trimStart.toDouble()).put("end",t.trimEnd.toDouble()).put("fadeIn",t.fadeIn.toDouble())
        .put("fadeOut",t.fadeOut.toDouble()).put("pan",t.pan.toDouble()).put("mute",t.muted).put("solo",t.solo)
    fun read():StudioSettings{
        val raw=prefs.getString(projectId,null)?:return StudioSettings()
        return deserialize(raw)
    }
    fun deserialize(raw:String):StudioSettings{
        val root=JSONObject(raw)
        val tracks=StudioSlot.entries.associateWith{slot->root.optJSONObject(slot.name)?.let{decode(it,slot.defaultGain)}?:TrackEdit(gain=slot.defaultGain)}
        val rows=root.optJSONArray("extras")?:JSONArray()
        require(rows.length()<=29)
        val extras=(0 until rows.length()).map{i->
            val row=rows.getJSONObject(i);val slot=StudioSlot.valueOf(row.getString("slot"))
            ExtraClip(row.getString("id"),row.getString("asset"),slot,row.getString("label"),decode(row.getJSONObject("edit"),slot.defaultGain))
        }
        return StudioSettings(tracks,root.optBoolean("duck"),root.optBoolean("enhance"),root.optBoolean("exact"),extras,MasterPreset.valueOf(root.optString("preset","ORIGINAL")),root.optBoolean("gate"),VoiceFx(root.optDouble("eqLow",0.0).toFloat(),root.optDouble("eqMid",0.0).toFloat(),root.optDouble("eqHigh",0.0).toFloat(),root.optDouble("echo",0.0).toFloat(),root.optDouble("deEss",0.0).toFloat()),root.optBoolean("intersample"),if(root.has("lufsTarget")&&!root.isNull("lufsTarget"))root.getDouble("lufsTarget").toFloat()else null,root.optJSONArray("markers")?.let{a->require(a.length()<=20);(0 until a.length()).map{a.getDouble(it).toFloat()}}?:emptyList())
    }
    fun serialize(s:StudioSettings):String{
        val root=JSONObject().put("duck",s.ducking).put("enhance",s.enhance).put("exact",s.exactDuration).put("preset",s.preset.name).put("gate",s.noiseGate).put("eqLow",s.voiceFx.lowDb.toDouble()).put("eqMid",s.voiceFx.midDb.toDouble()).put("eqHigh",s.voiceFx.highDb.toDouble()).put("echo",s.voiceFx.echo.toDouble()).put("deEss",s.voiceFx.deEss.toDouble()).put("intersample",s.intersampleProtection).put("lufsTarget",s.loudnessTarget?.toDouble()?:JSONObject.NULL)
        s.tracks.forEach{(slot,t)->root.put(slot.name,encode(t))}
        val rows=JSONArray()
        s.extras.forEach{c->rows.put(JSONObject().put("id",c.id).put("asset",c.assetId).put("slot",c.slot.name).put("label",c.label).put("edit",encode(c.edit)))}
        root.put("extras",rows)
        val markers=JSONArray();s.markers.forEach{markers.put(it.toDouble())};root.put("markers",markers)
        return root.toString()
    }
    companion object{private val writeLock=Any()}
    fun queue(s:StudioSettings)=synchronized(writeLock){prefs.edit().putString(projectId,serialize(s)).apply()}
    fun confirmIfCurrent(s:StudioSettings):Boolean=synchronized(writeLock){val value=serialize(s);if(prefs.getString(projectId,null)!=value)false else prefs.edit().putString(projectId,value).commit()}
    fun write(s:StudioSettings):Boolean=synchronized(writeLock){prefs.edit().putString(projectId,serialize(s)).commit()}
    fun clear():Boolean=synchronized(writeLock){prefs.edit().remove(projectId).commit()}
}

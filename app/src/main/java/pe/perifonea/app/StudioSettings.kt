package pe.perifonea.app

import android.content.Context
import pe.perifonea.audio.TrackEdit
import org.json.JSONObject

data class StudioSettings(val tracks: Map<StudioSlot,TrackEdit> = StudioSlot.entries.associateWith { TrackEdit(gain=it.defaultGain) },
    val ducking: Boolean=false,val enhance: Boolean=false,val exactDuration: Boolean=false)
class StudioSettingsStore(context: Context,private val projectId: String) {
    private val prefs=context.getSharedPreferences("studio_settings_v1",Context.MODE_PRIVATE)
    fun read(): StudioSettings {
        val raw=prefs.getString(projectId,null) ?: return StudioSettings()
        val root=JSONObject(raw)
        val tracks=StudioSlot.entries.associateWith { slot ->
            val t=root.optJSONObject(slot.name)
            if(t==null) TrackEdit(gain=slot.defaultGain) else TrackEdit(
                t.optDouble("gain",slot.defaultGain.toDouble()).toFloat(),t.optDouble("offset",0.0).toFloat(),
                t.optDouble("start",0.0).toFloat(),t.optDouble("end",1.0).toFloat(),
                t.optDouble("fadeIn",0.0).toFloat(),t.optDouble("fadeOut",0.0).toFloat(),
                t.optDouble("pan",0.0).toFloat(),t.optBoolean("mute"),t.optBoolean("solo"))
        }
        return StudioSettings(tracks,root.optBoolean("duck"),root.optBoolean("enhance"),root.optBoolean("exact"))
    }
    fun write(s: StudioSettings): Boolean {
        val root=JSONObject().put("duck",s.ducking).put("enhance",s.enhance).put("exact",s.exactDuration)
        s.tracks.forEach { (slot,t) -> root.put(slot.name,JSONObject().put("gain",t.gain.toDouble()).put("offset",t.offsetSeconds.toDouble())
            .put("start",t.trimStart.toDouble()).put("end",t.trimEnd.toDouble()).put("fadeIn",t.fadeIn.toDouble()).put("fadeOut",t.fadeOut.toDouble())
            .put("pan",t.pan.toDouble()).put("mute",t.muted).put("solo",t.solo)) }
        return prefs.edit().putString(projectId,root.toString()).commit()
    }
}

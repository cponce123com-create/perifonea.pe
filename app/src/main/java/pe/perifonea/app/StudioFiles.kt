package pe.perifonea.app

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.Uri
import pe.perifonea.audio.WaveSource
import pe.perifonea.audio.LayerRole
import pe.perifonea.audio.MixOptions
import pe.perifonea.audio.WaveLayer
import pe.perifonea.audio.WaveMix
import pe.perifonea.audio.WavWriter
import pe.perifonea.audio.OriginalSound
import pe.perifonea.audio.OriginalSounds
import pe.perifonea.audio.BedStyle
import pe.perifonea.audio.SpotBed
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.atomic.AtomicBoolean
import java.util.UUID
import pe.perifonea.audio.TrackEdit

enum class StudioSlot(val title: String, val defaultGain: Float) { VOICE("Locución",1f), MUSIC("Música",.25f), EFFECT("Efectos",.55f) }
data class SlotInfo(val seconds: Double, val peaks: List<Float>)
class StudioFiles(private val context: Context, projectId: String) {
    init { require(projectId.matches(Regex("[A-Za-z0-9_-]{1,80}"))) }
    private val dir = File(context.filesDir,"studio/$projectId").apply { mkdirs() }
    fun file(slot: StudioSlot) = File(dir,"${slot.name}.wav")
    private fun replace(from: File,to: File) { Files.move(from.toPath(),to.toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE) }
    fun inspect(): Map<StudioSlot,SlotInfo> = StudioSlot.entries.mapNotNull { slot ->
        val f = file(slot)
        if(!f.isFile) null else slot to WaveSource(f).use { SlotInfo(it.frames.toDouble()/it.rate,it.peaks()) }
    }.toMap()
    private val assets=File(dir,"assets").apply{mkdirs()}
    private fun asset(id:String):File { require(id.matches(Regex("[a-f0-9-]{36}")));return File(assets,"$id.wav") }
    fun inspectExtra(clips:List<ExtraClip>):Map<String,SlotInfo> = clips.map{it.assetId}.distinct().associateWith{id->
        WaveSource(asset(id)).use{SlotInfo(it.frames.toDouble()/it.rate,it.peaks())}
    }
    private fun addAsset(slot:StudioSlot,label:String,writer:(File)->Unit):ExtraClip{
        val id=UUID.randomUUID().toString()
        val temp=File.createTempFile("asset",".wav",assets)
        try{
            writer(temp)
            WaveSource(temp).use{}
            replace(temp,asset(id))
            return ExtraClip(id,id,slot,label,TrackEdit(gain=slot.defaultGain))
        }finally{temp.delete()}
    }
    fun addImported(slot:StudioSlot,uri:Uri):ExtraClip=addAsset(slot,"Audio importado"){temp->copyImport(uri,temp)}
    fun addLibrary(slot:StudioSlot,item:LibraryItem,source:File):ExtraClip=addAsset(slot,item.title){temp->source.copyTo(temp,overwrite=true)}
    fun addEffect(kind:OriginalSound):ExtraClip=addAsset(StudioSlot.EFFECT,kind.label){temp->temp.outputStream().buffered().use{OriginalSounds.render(kind,it)}}
    fun transformClip(clip:ExtraClip,speed:Float,pitch:Float):ExtraClip=addAsset(clip.slot,clip.label+" · procesado"){temp->SonicTransform.render(asset(clip.assetId),temp,speed,pitch)}
    fun addNarration(source:File):ExtraClip=addAsset(StudioSlot.VOICE,"Locución sintetizada"){temp->source.copyTo(temp,overwrite=true)}
    fun addBed(style:BedStyle,seconds:Int):ExtraClip=addAsset(StudioSlot.MUSIC,style.label){temp->temp.outputStream().buffered().use{SpotBed.render(style,seconds,it)}}
    fun copyPrimary(slot:StudioSlot):ExtraClip=addAsset(slot,slot.title+" · copia"){temp->file(slot).copyTo(temp,overwrite=true)}
    private fun copyImport(uri:Uri,temp:File){AudioImport.convert(context,uri,temp)}
    fun temporaryVoice(): File = File.createTempFile("tts",".wav",dir)
    fun installVoice(temp: File) {
        WaveSource(temp).use { }
        replace(temp,file(StudioSlot.VOICE))
    }
    fun synthesizeEffect(kind:OriginalSound) {
        val temp=File.createTempFile("effect",".wav",dir)
        try {
            temp.outputStream().buffered().use { OriginalSounds.render(kind,it) }
            WaveSource(temp).use { }
            replace(temp,file(StudioSlot.EFFECT))
        } finally { temp.delete() }
    }
    fun import(slot:StudioSlot,uri:Uri){
        val temp=File.createTempFile("import",".wav",dir)
        try{AudioImport.convert(context,uri,temp);replace(temp,file(slot))}finally{temp.delete()}
    }
    @SuppressLint("MissingPermission")
    fun record(capture:CaptureState):ExtraClip {
        val running=capture.running
        val rate = 48000
        val minimum = AudioRecord.getMinBufferSize(rate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT)
        require(minimum > 0) { "Micrófono incompatible con 48 kHz" }
        val recorder = AudioRecord(MediaRecorder.AudioSource.MIC,rate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,maxOf(minimum,8192))
        try {
            require(recorder.state == AudioRecord.STATE_INITIALIZED) { "No se pudo iniciar el micrófono" }
            val raw = File.createTempFile("mic",".pcm",dir)
            try {
                val buffer = ShortArray(2048); var frames = 0;var clipped=0L
                check(running.get()){"Grabación cancelada"}
                recorder.startRecording()
                require(recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING)
                try {
                    raw.outputStream().buffered().use { out ->
                        val bytes = ByteArray(buffer.size*2)
                        while(running.get() && frames < rate*120) {
                            val count = recorder.read(buffer,0,minOf(buffer.size,rate*120-frames))
                            require(count >= 0) { "Error de lectura del micrófono" }
                            if(count == 0) continue
                            if(capture.paused.get()){capture.meter.set(CaptureMeter(frames/48000f,0f,clipped));continue}
                            var peak=0
                            for(i in 0 until count) {
                                val sample=buffer[i].toInt();val magnitude=kotlin.math.abs(sample)
                                peak=maxOf(peak,magnitude);if(magnitude>=32767)clipped++
                                bytes[i*2]=sample.toByte();bytes[i*2+1]=(sample shr 8).toByte()
                            }
                            out.write(bytes,0,count*2);frames+=count
                            capture.meter.set(CaptureMeter(frames/48000f,peak/32768f,clipped))
                        }
                    }
                } finally { if(recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) recorder.stop() }
                require(frames > 0) { "No se capturó audio" }
                val wav = File.createTempFile("voice",".wav",dir)
                try {
                    RandomAccessFile(raw,"r").use { input ->
                        wav.outputStream().buffered().use { out -> WavWriter.write(out,rate,frames) { _,count ->
                            FloatArray(count*2).also { data ->
                                repeat(count) { i -> val sample = ((input.readUnsignedByte() or (input.readUnsignedByte() shl 8)).toShort()/32768f); data[i*2]=sample; data[i*2+1]=sample }
                            }
                        } }
                    }
                    return addAsset(StudioSlot.VOICE,"Toma de voz"){temp->wav.copyTo(temp,overwrite=true)}
                } finally { wav.delete() }
            } finally { raw.delete() }
        } finally { capture.stop(); recorder.release() }
    }
    fun mix(settings: StudioSettings, targetSeconds: Int, checkpoint:()->Unit={}): File {
        val primary=StudioSlot.entries.filter{file(it).isFile}.map{Triple(it,file(it),settings.tracks.getValue(it))}
        val extra=settings.extras.map{Triple(it.slot,asset(it.assetId),it.edit)}
        val present=primary+extra
        val solo=present.any{(_,_,t)->t.solo && !t.muted}
        val layers=present.map{(slot,source,t)->
            val gain=if(t.muted || (solo && !t.solo))0f else t.gain
            WaveLayer(source,gain,(t.offsetSeconds*48000).toInt(),t.trimStart,t.trimEnd,t.fadeIn,t.fadeOut,t.pan,LayerRole.valueOf(slot.name))
        }
        val target=File(dir,"preview.wav")
        val temp=File.createTempFile("mix",".wav",dir)
        try {
            val options=MixOptions(settings.ducking,settings.enhance,if(settings.exactDuration) targetSeconds.coerceIn(1,240)*48000 else null,settings.preset,settings.noiseGate,settings.voiceFx,settings.intersampleProtection,settings.loudnessTarget)
            temp.outputStream().buffered().use { WaveMix.render(layers,it,options,checkpoint) }
            replace(temp,target); return target
        } finally { temp.delete() }
    }
    fun export(settings: StudioSettings,targetSeconds: Int,uri: Uri,checkpoint:()->Unit={}) {
        val rendered=mix(settings,targetSeconds,checkpoint)
        requireNotNull(context.contentResolver.openOutputStream(uri,"wt")) { "No se pudo abrir el destino" }.use { out ->
            rendered.inputStream().use { it.copyTo(out) }
        }
    }
    fun exportAac(settings:StudioSettings,targetSeconds:Int,uri:Uri,bitrate:Int,checkpoint:()->Unit={}){
        val rendered=mix(settings,targetSeconds,checkpoint)
        val temp=File.createTempFile("export",".m4a",dir)
        try{
            AacExport.encode(rendered,temp,bitrate)
            requireNotNull(context.contentResolver.openOutputStream(uri,"wt")){"No se pudo abrir destino"}.use{out->temp.inputStream().use{it.copyTo(out)}}
        }finally{temp.delete()}
    }
    /** Aligned dry stems: preserve clip edits, do not independently master or apply bus effects. */
    fun exportStems(settings:StudioSettings,targetSeconds:Int,uri:Uri,checkpoint:()->Unit={}){
        val all=StudioSlot.entries.flatMap{slot->
            val primary=if(file(slot).isFile)listOf(Triple(slot,file(slot),settings.tracks.getValue(slot)))else emptyList()
            primary+settings.extras.filter{it.slot==slot}.map{Triple(slot,asset(it.assetId),it.edit)}
        }
        require(all.isNotEmpty())
        val frames=if(settings.exactDuration)targetSeconds.coerceIn(1,240)*48000 else all.maxOf{(_,source,t)->
            WaveSource(source).use{w->
                val from=(w.outputFrames*t.trimStart).toInt().coerceIn(0,w.outputFrames-1)
                val to=(w.outputFrames*t.trimEnd).toInt().coerceIn(from+1,w.outputFrames)
                (t.offsetSeconds*48000).toInt()+to-from
            }
        }.coerceAtMost(11520000)
        val temp=File.createTempFile("stems",".zip",dir)
        try{
            java.util.zip.ZipOutputStream(temp.outputStream().buffered()).use{zip->
                for(slot in StudioSlot.entries){
                    checkpoint()
                    val layers=all.filter{it.first==slot}.map{(_,source,t)->WaveLayer(source,if(t.muted)0f else t.gain,(t.offsetSeconds*48000).toInt(),t.trimStart,t.trimEnd,t.fadeIn,t.fadeOut,t.pan,LayerRole.valueOf(slot.name))}
                    zip.putNextEntry(java.util.zip.ZipEntry(slot.name.lowercase()+".wav"))
                    if(layers.isEmpty())WavWriter.write(zip,48000,frames){_,n->checkpoint();FloatArray(n*2)}
                    else WaveMix.render(layers,zip,MixOptions(targetFrames=frames),checkpoint)
                    zip.closeEntry()
                }
            }
            requireNotNull(context.contentResolver.openOutputStream(uri,"wt")).use{out->temp.inputStream().use{it.copyTo(out)}}
        }finally{temp.delete()}
    }
    fun shareAac(settings:StudioSettings,targetSeconds:Int,bitrate:Int,checkpoint:()->Unit={}):File{
        val preview=mix(settings,targetSeconds,checkpoint)
        val dir=File(context.cacheDir,"shared_spots").apply{mkdirs()}
        val now=System.currentTimeMillis()
        dir.listFiles()?.filter{it.isFile&&it.lastModified()<now-86400000L}?.forEach{it.delete()}
        val target=File.createTempFile("Perifonea-",".m4a",dir)
        try{AacExport.encode(preview,target,bitrate);return target}catch(e:Exception){target.delete();throw e}
    }
}

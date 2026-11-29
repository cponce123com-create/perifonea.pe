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
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.atomic.AtomicBoolean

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
    fun import(slot: StudioSlot, uri: Uri) {
        val temp = File.createTempFile("import",".wav",dir)
        try {
            val source = requireNotNull(context.contentResolver.openInputStream(uri)) { "No se pudo abrir el archivo" }
            source.use { input -> temp.outputStream().use { out ->
                val buf = ByteArray(32768); var total = 0L
                while(true) {
                    val n = input.read(buf); if(n == -1) break
                    total += n; require(total <= 50_000_000) { "Archivo demasiado grande" }; out.write(buf,0,n)
                }
            } }
            WaveSource(temp).use { }
            replace(temp,file(slot))
        } finally { temp.delete() }
    }
    @SuppressLint("MissingPermission")
    fun record(running: AtomicBoolean) {
        val rate = 48000
        val minimum = AudioRecord.getMinBufferSize(rate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT)
        require(minimum > 0) { "Micrófono incompatible con 48 kHz" }
        val recorder = AudioRecord(MediaRecorder.AudioSource.MIC,rate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,maxOf(minimum,8192))
        try {
            require(recorder.state == AudioRecord.STATE_INITIALIZED) { "No se pudo iniciar el micrófono" }
            val raw = File.createTempFile("mic",".pcm",dir)
            try {
                val buffer = ShortArray(2048); var frames = 0
                if(!running.get()) return
                recorder.startRecording()
                require(recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING)
                try {
                    raw.outputStream().buffered().use { out ->
                        val bytes = ByteArray(buffer.size*2)
                        while(running.get() && frames < rate*120) {
                            val count = recorder.read(buffer,0,minOf(buffer.size,rate*120-frames))
                            require(count >= 0) { "Error de lectura del micrófono" }
                            if(count == 0) continue
                            for(i in 0 until count) { bytes[i*2] = buffer[i].toByte(); bytes[i*2+1] = (buffer[i].toInt() shr 8).toByte() }
                            out.write(bytes,0,count*2); frames += count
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
                    replace(wav,file(StudioSlot.VOICE))
                } finally { wav.delete() }
            } finally { raw.delete() }
        } finally { running.set(false); recorder.release() }
    }
    fun mix(settings: StudioSettings, targetSeconds: Int): File {
        val present=StudioSlot.entries.filter { file(it).isFile }
        val solo=present.any { settings.tracks.getValue(it).solo && !settings.tracks.getValue(it).muted }
        val layers=present.map { slot ->
            val t=settings.tracks.getValue(slot)
            val gain=if(t.muted || (solo && !t.solo)) 0f else t.gain
            WaveLayer(file(slot),gain,(t.offsetSeconds*48000).toInt(),t.trimStart,t.trimEnd,t.fadeIn,t.fadeOut,t.pan,LayerRole.valueOf(slot.name))
        }
        val target=File(dir,"preview.wav")
        val temp=File.createTempFile("mix",".wav",dir)
        try {
            val options=MixOptions(settings.ducking,settings.enhance,if(settings.exactDuration) targetSeconds.coerceIn(1,240)*48000 else null)
            temp.outputStream().buffered().use { WaveMix.render(layers,it,options) }
            replace(temp,target); return target
        } finally { temp.delete() }
    }
    fun export(settings: StudioSettings,targetSeconds: Int,uri: Uri) {
        val rendered=mix(settings,targetSeconds)
        requireNotNull(context.contentResolver.openOutputStream(uri,"wt")) { "No se pudo abrir el destino" }.use { out ->
            rendered.inputStream().use { it.copyTo(out) }
        }
    }
}

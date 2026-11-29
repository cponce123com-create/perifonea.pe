package pe.perifonea.audio

import java.io.File
import java.io.OutputStream
import kotlin.math.abs
import kotlin.math.sqrt

data class TrackEdit(val gain: Float = 1f, val offsetSeconds: Float = 0f, val trimStart: Float = 0f,
    val trimEnd: Float = 1f, val fadeIn: Float = 0f, val fadeOut: Float = 0f,
    val pan: Float = 0f, val muted: Boolean = false, val solo: Boolean = false) {
    init {
        require(gain in 0f..2f && offsetSeconds in 0f..120f && trimStart in 0f..0.99f && trimEnd in 0.01f..1f && trimEnd-trimStart >= .0099f)
        require(fadeIn in 0f..10f && fadeOut in 0f..10f && pan in -1f..1f)
    }
}
data class MixOptions(val ducking: Boolean = false, val voiceEnhance: Boolean = false, val targetFrames: Int? = null, val preset:MasterPreset=MasterPreset.ORIGINAL,val noiseGate:Boolean=false,val voiceFx:VoiceFx=VoiceFx(),val intersampleProtection:Boolean=false,val loudnessTarget:Float?=null) {
    init { require(targetFrames == null || targetFrames in 1..11520000);require(loudnessTarget==null||loudnessTarget in -24f..-12f) }
}
enum class LayerRole { VOICE, MUSIC, EFFECT }
data class WaveLayer(val file: File, val gain: Float = 1f, val startFrame: Int = 0,
    val trimStart: Float = 0f, val trimEnd: Float = 1f, val fadeIn: Float = 0f, val fadeOut: Float = 0f,
    val pan: Float = 0f, val role: LayerRole = LayerRole.EFFECT) {
    init {
        require(startFrame in 0..5760000)
        TrackEdit(gain,startFrame/48000f,trimStart,trimEnd,fadeIn,fadeOut,pan)
    }
}
object WaveMix {
    private data class OpenLayer(val layer: WaveLayer,val source: WaveSource) {
        val from = (source.outputFrames*layer.trimStart).toInt().coerceIn(0,source.outputFrames-1)
        val to = (source.outputFrames*layer.trimEnd).toInt().coerceIn(from+1,source.outputFrames)
        val length = to-from
    }
    private class Processor(val layers: List<OpenLayer>,val options: MixOptions) {
        private val lastInput = FloatArray(2)
        private val lastOutput = FloatArray(2)
        private var envelope = 0f
        private val gate=NoiseGate()
        private val voiceFx=if(options.voiceFx==VoiceFx())null else VoiceProcessor(options.voiceFx)
        fun raw(first: Int,count: Int): FloatArray {
            val voice = FloatArray(count*2); val music = FloatArray(count*2); val other = FloatArray(count*2)
            for (open in layers) {
                val l = open.layer
                val start = maxOf(first,l.startFrame)
                val end = minOf(first+count,l.startFrame+open.length)
                if(end <= start) continue
                val data = open.source.block(open.from+start-l.startFrame,end-start)
                val target = when(l.role) { LayerRole.VOICE -> voice; LayerRole.MUSIC -> music; LayerRole.EFFECT -> other }
                val left = if(l.pan>0) sqrt(1f-l.pan) else 1f
                val right = if(l.pan<0) sqrt(1f+l.pan) else 1f
                for(i in 0 until end-start) {
                    val pos = start-l.startFrame+i
                    val f = fadeGain(pos,open.length,l.fadeIn,l.fadeOut)*l.gain
                    val dst = (start-first+i)*2
                    target[dst] += data[i*2]*f*left
                    target[dst+1] += data[i*2+1]*f*right
                }
            }
            for(i in 0 until count) {
                val idx=i*2
                if(options.noiseGate)gate.process(voice,idx)
                if(options.voiceEnhance) for(c in 0..1) {
                    val x=voice[idx+c]
                    val y=.9896f*(lastOutput[c]+x-lastInput[c])
                    lastInput[c]=x; lastOutput[c]=y
                    voice[idx+c]=compress(y)
                }
                voiceFx?.process(voice,idx)
                val level=maxOf(abs(voice[idx]),abs(voice[idx+1]))
                val target=if(level>.025f) 1f else 0f
                envelope += (target-envelope)*(if(target>envelope) .001f else .00010f)
                val duck=if(options.ducking) 1f-.72f*envelope else 1f
                for(c in 0..1) other[idx+c] += voice[idx+c]+music[idx+c]*duck
            }
            if(options.preset.mono)Mastering.mono(other)
            return other
        }
    }
    fun fadeGain(position: Int,length: Int,fadeIn: Float,fadeOut: Float): Float {
        require(position in 0 until length)
        val up=if(fadeIn==0f) 1f else (position/(fadeIn*48000)).coerceIn(0f,1f)
        val down=if(fadeOut==0f) 1f else ((length-1-position)/(fadeOut*48000)).coerceIn(0f,1f)
        return minOf(up,down)
    }
    fun compress(x: Float): Float {
        val a=abs(x); val result=if(a<=.25f) a else .25f+(a-.25f)/3f
        return if(x<0) -result else result
    }
    /** Two deterministic passes, resetting DSP state before rendering. */
    fun render(layers: List<WaveLayer>, output: OutputStream, options: MixOptions = MixOptions(), checkpoint:()->Unit={}) {
        require(layers.isNotEmpty() && layers.size <= 32)
        val opened=mutableListOf<OpenLayer>()
        try {
            layers.forEach { l -> val source=WaveSource(l.file); opened.add(OpenLayer(l,source)) }
            val frames=options.targetFrames ?: opened.maxOf { it.layer.startFrame+it.length }
            val analysis=Processor(opened,options)
            val meter=AudioMeter();val peak=if(options.intersampleProtection)PeakEstimate()else null;val loudness=if(options.loudnessTarget!=null)LoudnessMeter()else null;var first=0
            while(first<frames) {
                checkpoint()
                val n=minOf(4096,frames-first)
                val x=analysis.raw(first,n);meter.push(x);peak?.push(x);loudness?.push(x)
                first+=n
            }
            val metrics=meter.result()
            val measured=loudness?.integrated()
            val scale=Mastering.gainWithTargets(metrics,options.preset,peak?.peak,measured,options.loudnessTarget)
            val render=Processor(opened,options)
            WavWriter.write(output,48000,frames) { offset,count -> checkpoint();render.raw(offset,count).also { for(i in it.indices) it[i]*=scale } }
        } finally { opened.forEach { runCatching { it.source.close() } } }
    }
}

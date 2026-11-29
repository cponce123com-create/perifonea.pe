package pe.perifonea.audio
import kotlin.math.*

enum class MasterPreset(val label:String,val rmsDb:Float?,val ceilingDb:Float,val mono:Boolean){
    ORIGINAL("Original",null,-.18f,false),
    RADIO("Radio",-17f,-1f,false),
    WHATSAPP("WhatsApp",-18f,-1f,false),
    PERIFONEO("Perifoneo",-15f,-2f,true)
}
data class AudioMetrics(val frames:Long,val peak:Float,val rms:Float,val clippedSamples:Long){
    val peakDb:Double get()=amplitudeDb(peak.toDouble())
    val rmsDb:Double get()=amplitudeDb(rms.toDouble())
}
fun amplitudeDb(a:Double):Double = if(a<=0.0) Double.NEGATIVE_INFINITY else 20*log10(a)
class AudioMeter {
    private var count=0L;private var peak=0f;private var sum=0.0;private var clips=0L
    fun push(samples:FloatArray){
        require(samples.size%2==0)
        for(x in samples){
            require(x.isFinite())
            val v=abs(x);peak=maxOf(peak,v);sum+=x.toDouble()*x;count++
            if(v>=1f)clips++
        }
    }
    fun result()=AudioMetrics(count/2,peak,if(count==0L)0f else sqrt(sum/count).toFloat(),clips)
}
object Mastering {
    fun gain(metrics:AudioMetrics,preset:MasterPreset):Float{
        if(metrics.peak<=0f)return 1f
        val ceiling=10.0.pow(preset.ceilingDb/20.0).toFloat()
        val desired=preset.rmsDb?.let{if(metrics.rms>0f)(10.0.pow(it/20.0)/metrics.rms).toFloat().coerceAtMost(4f)else 1f}?:1f
        return minOf(desired,ceiling/metrics.peak)
    }
    fun gainWithTargets(metrics:AudioMetrics,preset:MasterPreset,estimatedPeak:Double?,measuredLufs:Double?,targetLufs:Float?):Float {
        val peak=maxOf(metrics.peak.toDouble(),estimatedPeak?:0.0)
        if(peak<=0.0)return 1f
        val ceiling=10.0.pow(preset.ceilingDb/20.0)
        val desired=if(measuredLufs!=null&&targetLufs!=null)10.0.pow((targetLufs-measuredLufs)/20.0).coerceAtMost(4.0) else gain(metrics,preset).toDouble()
        return minOf(desired,ceiling/peak).toFloat()
    }
    fun mono(samples:FloatArray){for(i in samples.indices step 2){val v=(samples[i]+samples[i+1])*.5f;samples[i]=v;samples[i+1]=v}}
}
/** Gentle downward expander, not a neural noise remover. */
class NoiseGate{
    private var gain=1f
    fun process(stereo:FloatArray,index:Int){
        val level=maxOf(abs(stereo[index]),abs(stereo[index+1]))
        val target=if(level<.012f).18f else 1f
        gain+=(target-gain)*(if(target>gain).006f else .0005f)
        stereo[index]*=gain;stereo[index+1]*=gain
    }
}

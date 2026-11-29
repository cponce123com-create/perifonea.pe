package pe.perifonea.audio

import kotlin.math.*

/** Integrated stereo K-weighted loudness at 48kHz, 400ms blocks/75% overlap.
 * Algorithm follows BS.1770-style absolute and relative gates. Not a certified meter.
 * Clips shorter than 400ms have no integrated measurement.
 */
class LoudnessMeter{
    private val shelf=Array(2){Biquad(1.53512485958697,-2.69169618940638,1.19839281085285,-1.69065929318241,.73248077421585)}
    private val highPass=Array(2){Biquad(1.0,-2.0,1.0,-1.99004745483398,.99007225036621)}
    private val recent=DoubleArray(4)
    private var count=0;private var blocks=0;private var energy=0.0
    private val windows=ArrayList<Double>()
    fun push(stereo:FloatArray){
        require(stereo.size%2==0)
        for(i in stereo.indices step 2){
            var e=0.0
            for(c in 0..1){val x=stereo[i+c];require(x.isFinite());val y=highPass[c].process(shelf[c].process(x.toDouble()));e+=y*y}
            energy+=e;count++
            if(count==4800){
                recent[blocks%4]=energy/4800;blocks++;count=0;energy=0.0
                if(blocks>=4)windows.add(recent.average())
            }
        }
    }
    private fun lufs(e:Double)=if(e<=0.0)Double.NEGATIVE_INFINITY else -.691+10*log10(e)
    fun integrated():Double?{
        if(windows.isEmpty())return null
        val absolute=windows.filter{lufs(it)>=-70.0}
        if(absolute.isEmpty())return null
        val relative=lufs(absolute.average())-10
        val gated=absolute.filter{lufs(it)>=relative}
        return if(gated.isEmpty())null else lufs(gated.average())
    }
}
data class DetailedMetrics(val signal:AudioMetrics,val integratedLufs:Double?,val estimatedPeakDb:Double?=null)

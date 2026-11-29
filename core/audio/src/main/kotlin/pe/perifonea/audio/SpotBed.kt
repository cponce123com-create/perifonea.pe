package pe.perifonea.audio
import java.io.OutputStream
import kotlin.math.*

enum class BedStyle(val label:String,val bpm:Double){ BRIGHT("Comercial alegre",116.0), TROPICAL("Tropical",124.0), CALM("Institucional",88.0), RETRO("Retro comercial",108.0), ENERGY("Enérgico",136.0), SOFT("Suave",76.0) }
/** Original synthesized instrumental accompaniment; no external samples. */
object SpotBed{
    fun render(style:BedStyle,seconds:Int,output:OutputStream){
        require(seconds in 1..120)
        val beat=60/style.bpm
        val chords=arrayOf(doubleArrayOf(261.63,329.63,392.0),doubleArrayOf(220.0,261.63,329.63),doubleArrayOf(174.61,220.0,261.63),doubleArrayOf(196.0,246.94,293.66))
        WavWriter.write(output,48000,seconds*48000){first,count->
            FloatArray(count*2).also{samples->
                for(i in 0 until count){
                    val t=(first+i)/48000.0;val b=t/beat;val phase=(b-floor(b))*beat
                    val chord=chords[(floor(b/4).toInt())%chords.size]
                    val note=chord[(floor(b*2).toInt())%3]
                    val q=(b*2-floor(b*2))*beat/2
                    val pluck=(sin(2*PI*note*q)+.18*sin(4*PI*note*q))*exp(-9*q)*minOf(1.0,q/.008)
                    val bass=sin(PI*chord[0]*phase)*exp(-4*phase)*minOf(1.0,phase/.01)
                    val kick=sin(2*PI*(48*phase+2*(1-exp(-35*phase))))*exp(-25*phase)
                    val percussion=when(style){BedStyle.CALM,BedStyle.SOFT->.025;BedStyle.ENERGY->.10;else->.075}
                    val fade=minOf(1.0,t/.2,(seconds-t)/.45).coerceAtLeast(0.0)
                    val lead=if(style==BedStyle.RETRO) .055*sin(2*PI*note*q)+.05*pluck else .105*pluck
                    val v=((lead+.10*bass+percussion*kick)*fade).toFloat()
                    samples[i*2]=v;samples[i*2+1]=v
                }
            }
        }
    }
}

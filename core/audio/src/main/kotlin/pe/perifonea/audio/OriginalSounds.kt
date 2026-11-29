package pe.perifonea.audio

import java.io.OutputStream
import kotlin.math.*
enum class OriginalSound(val label:String,val seconds:Float){
    CHIME("Campanilla",1.2f), IMPACT("Impacto",.8f), SWEEP("Transición",1.0f),
    BELL("Campana",1.5f), DOUBLE_BEEP("Doble aviso",.8f), JINGLE("Jingle breve",2.4f)
}
/** Original synthesized signals. No external recordings or copyrighted melodies. */
object OriginalSounds {
    fun render(kind:OriginalSound,output:OutputStream){
        val frames=(kind.seconds*48000).toInt()
        WavWriter.write(output,48000,frames){first,count->
            FloatArray(count*2).also{data->
                for(i in 0 until count){
                    val t=(first+i)/48000.0
                    fun tone(f:Double,time:Double)=sin(2*PI*f*time)
                    val y=when(kind){
                        OriginalSound.CHIME -> (tone(880.0,t)+.45*tone(1320.0,t))*exp(-4*t)
                        OriginalSound.IMPACT -> (sin(2*PI*(55*t+6*(1-exp(-25*t))))+.2*tone(130.0,t))*exp(-8*t)
                        OriginalSound.SWEEP -> sin(2*PI*(150*t+900*t*t))*sin(PI*t).pow(2)
                        OriginalSound.BELL -> (tone(660.0,t)+.38*tone(1544.0,t)+.18*tone(2475.0,t))*exp(-3*t)
                        OriginalSound.DOUBLE_BEEP -> {val q=t% .4;if(q<.18)tone(740.0,q)*sin(PI*q/.18).pow(2) else 0.0}
                        OriginalSound.JINGLE -> {
                            val notes=doubleArrayOf(392.0,523.25,587.33,783.99,659.25,523.25)
                            val n=(t/.4).toInt().coerceIn(0,notes.lastIndex); val q=t-n*.4
                            (tone(notes[n],q)+.2*tone(notes[n]*2,q))*sin(PI*(q/.4).coerceIn(0.0,1.0)).pow(2)
                        }
                    }
                    val edge=minOf(1.0,t/.01,(kind.seconds.toDouble()-t)/.025).coerceAtLeast(0.0)
                    val v=(y*.42*edge).toFloat().coerceIn(-.95f,.95f)
                    data[i*2]=v;data[i*2+1]=v
                }
            }
        }
    }
}

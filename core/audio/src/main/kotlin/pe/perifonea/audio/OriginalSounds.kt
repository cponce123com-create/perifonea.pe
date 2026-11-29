package pe.perifonea.audio

import java.io.OutputStream
import kotlin.math.*
enum class OriginalSound(val label:String,val seconds:Float){
    CHIME("Campanilla",1.2f), IMPACT("Impacto",.8f), SWEEP("Transición",1.0f),
    BELL("Campana",1.5f), DOUBLE_BEEP("Doble aviso",.8f), JINGLE("Jingle breve",2.4f),
    RISER("Ascenso",1.8f), DROP("Descenso",1.2f), POP("Burbuja",.35f), CLICK("Clic digital",.2f),
    SPARKLE("Destello",1.1f), DRUM("Golpe de tambor",.55f), ROLL("Redoble",1.4f),
    SUCCESS("Confirmación",.9f), ALERT("Alerta",1.1f), WHOOSH("Barrido",.7f),
    BOUNCE("Rebote",.8f), STINGER("Cortina de cierre",2f)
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
                        OriginalSound.RISER -> sin(2*PI*(160*t+380*t*t))*sin(PI*t/1.8).pow(2)
                        OriginalSound.DROP -> sin(2*PI*(500*t+8*(1-exp(-9*t))))*exp(-4*t)
                        OriginalSound.POP -> sin(2*PI*(180*t+1.7*(1-exp(-50*t))))*exp(-16*t)
                        OriginalSound.CLICK -> (tone(1300.0,t)+.3*tone(2600.0,t))*exp(-55*t)
                        OriginalSound.SPARKLE -> (tone(1400.0,t)+.4*tone(2100.0,t)+.2*tone(3150.0,t))*exp(-5*t)
                        OriginalSound.DRUM -> sin(2*PI*(65*t+2.8*(1-exp(-35*t))))*exp(-10*t)
                        OriginalSound.ROLL -> {val q=t% .1;sin(2*PI*(100*q+1.5*(1-exp(-60*q))))*exp(-28*q)*(.4+.5*t/1.4)}
                        OriginalSound.SUCCESS -> {val q=t% .3;val f=if(t<.3)523.25 else if(t<.6)659.25 else 783.99;tone(f,q)*sin(PI*q/.3).pow(2)}
                        OriginalSound.ALERT -> {val q=t% .36;tone(if(q<.18)660.0 else 880.0,q)*sin(PI*(q%.18)/.18).pow(2)}
                        OriginalSound.WHOOSH -> (tone(290.0+1200*t,t)+.4*tone(570.0+1800*t,t))*sin(PI*t/.7).pow(2)
                        OriginalSound.BOUNCE -> {val q=t% .2;sin(2*PI*(270*q+2*(1-exp(-30*q))))*exp(-15*q)*exp(-2*t)}
                        OriginalSound.STINGER -> {val q=t% .5;val n=(t/.5).toInt().coerceIn(0,3);val f=doubleArrayOf(392.0,493.88,587.33,783.99)[n];(tone(f,q)+.25*tone(f*2,q))*sin(PI*q/.5).pow(2)}
                    }
                    val edge=minOf(1.0,t/.01,(kind.seconds.toDouble()-t)/.025).coerceAtLeast(0.0)
                    val v=(y*.42*edge).toFloat().coerceIn(-.95f,.95f)
                    data[i*2]=v;data[i*2+1]=v
                }
            }
        }
    }
}

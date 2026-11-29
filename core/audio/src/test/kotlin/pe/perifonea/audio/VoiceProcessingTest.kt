package pe.perifonea.audio
import kotlin.test.*
import kotlin.math.*
class VoiceProcessingTest{
    @Test fun neutralFilterIsTransparent(){
        val processor=VoiceProcessor(VoiceFx())
        val x=FloatArray(9600){sin(it*.04).toFloat()*.2f};val original=x.copyOf()
        for(i in x.indices step 2)processor.process(x,i)
        x.indices.forEach{assertEquals(original[it],x[it],.0001f)}
    }
    @Test fun eqBoostsTargetFrequency(){
        val p=VoiceProcessor(VoiceFx(midDb=6f))
        val x=FloatArray(96000){i->(.1*sin(2*PI*1800*(i/2)/48000)).toFloat()}
        for(i in x.indices step 2)p.process(x,i)
        val rms=sqrt(x.drop(4800).map{it.toDouble()*it}.average())
        assertTrue(rms in 0.13..0.15)
    }
    @Test fun echoIsDelayedAndBounded(){
        val p=VoiceProcessor(VoiceFx(echo=.5f))
        val x=FloatArray(18000);x[0]=.5f;x[1]=.5f
        for(i in x.indices step 2)p.process(x,i)
        assertEquals(.25f,x[17280],.001f)
    }
    @Test fun loudnessTracksGainAndSilence(){
        fun measure(gain:Float):Double?{val m=LoudnessMeter();m.push(FloatArray(96000){i->gain*sin(2*PI*1000*(i/2)/48000).toFloat()});return m.integrated()}
        assertNull(measure(0f))
        val a=requireNotNull(measure(.1f));val b=requireNotNull(measure(.2f))
        assertEquals(6.0206,b-a,.02)
        assertNull(LoudnessMeter().integrated())
    }
}

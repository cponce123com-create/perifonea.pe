package pe.perifonea.audio
import kotlin.test.*
class MeterRegressionTest {
    @Test fun clipsAndSilence(){
        val m=AudioMeter()
        assertEquals(0L,m.result().frames)
        m.push(floatArrayOf(1f,-1.1f,.4f,0f))
        assertEquals(2L,m.result().clippedSamples)
        assertFailsWith<IllegalArgumentException>{m.push(floatArrayOf(Float.NaN,0f))}
    }
    @Test fun gateAttenuatesQuietInput(){
        val gate=NoiseGate();val x=FloatArray(48000){.001f}
        for(i in x.indices step 2)gate.process(x,i)
        assertTrue(x.last()<.0002f)
    }
}

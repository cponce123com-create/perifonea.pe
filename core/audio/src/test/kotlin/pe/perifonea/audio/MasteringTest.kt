package pe.perifonea.audio
import kotlin.test.*
import java.io.File
class MasteringTest{
    @Test fun measuresPeakAndRms(){
        val meter=AudioMeter();meter.push(floatArrayOf(.5f,-.5f,.5f,-.5f))
        val m=meter.result();assertEquals(2L,m.frames);assertEquals(.5f,m.peak);assertEquals(.5f,m.rms);assertEquals(-6.0206,m.rmsDb,.001)
    }
    @Test fun peakCeilingAndMono(){
        val m=AudioMetrics(2,2f,.1f,1)
        assertTrue(Mastering.gain(m,MasterPreset.RADIO)*m.peak<=.892f)
        val s=floatArrayOf(.4f,.2f,1f,-1f);Mastering.mono(s)
        assertEquals(.3f,s[0],.0001f);assertEquals(s[0],s[1]);assertEquals(0f,s[2])
    }
    @Test fun trimsSilenceAndPreservesSource(){
        val f=File.createTempFile("silence",".wav")
        try{f.outputStream().use{WavWriter.write(it,48000,480){_,n->FloatArray(n*2){i->if(i/2 in 100..199).2f else 0f}}}
            assertEquals(100..199,AudioTools.silenceBounds(f,paddingMs=0))
            assertEquals(480L,AudioTools.metrics(f).frames)
        }finally{f.delete()}
    }
}

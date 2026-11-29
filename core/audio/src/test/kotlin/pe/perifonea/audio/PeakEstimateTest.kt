package pe.perifonea.audio
import kotlin.test.*
class PeakEstimateTest{
    @Test fun detectsBetweenSampleOvershoot(){
        val p=PeakEstimate()
        p.push(floatArrayOf(-1f,-1f,1f,1f,1f,1f,-1f,-1f))
        assertEquals(1.25,p.peak,.00001)
    }
    @Test fun invariantAcrossBlocks(){
        val x=floatArrayOf(-1f,-1f,1f,1f,1f,1f,-1f,-1f)
        val a=PeakEstimate();a.push(x)
        val b=PeakEstimate();b.push(x.copyOfRange(0,4));b.push(x.copyOfRange(4,8))
        assertEquals(a.peak,b.peak)
    }
    @Test fun gainRespectsCeiling(){
        val m=AudioMetrics(4,1f,.25f,2)
        val gain=Mastering.gainWithTargets(m,MasterPreset.RADIO,1.25,-24.0,-16f)
        assertTrue(gain*1.25<.892)
    }
}

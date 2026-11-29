package pe.perifonea.audio
import kotlin.test.*
import java.io.ByteArrayOutputStream
class AudioTest {
    @Test fun overlapAndClipping() {
        val a = PcmLayer(floatArrayOf(.8f,.8f,.5f,.5f))
        val b = PcmLayer(floatArrayOf(.8f,-.8f),1)
        val mixed = PcmMixer.mixBlock(listOf(a,b),0,2)
        floatArrayOf(.8f,.8f,1f,-.3f).forEachIndexed { i, expected -> assertEquals(expected, mixed[i], 0.00001f) }
    }
    @Test fun wavHeaderAndSize() {
        val out = ByteArrayOutputStream()
        WavWriter.write(out,48000,2) { _, count -> FloatArray(count*2) }
        val data = out.toByteArray()
        assertEquals(52,data.size)
        assertEquals("RIFF",String(data,0,4,Charsets.US_ASCII))
        assertEquals("data",String(data,36,4,Charsets.US_ASCII))
        assertEquals(8,data[40].toInt())
    }
}

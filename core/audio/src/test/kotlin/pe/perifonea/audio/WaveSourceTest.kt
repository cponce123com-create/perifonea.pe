package pe.perifonea.audio
import kotlin.test.*
import java.io.File
import java.io.ByteArrayOutputStream

class WaveSourceTest {
    @Test fun roundTripAndResample() {
        val file = File.createTempFile("perifonea",".wav")
        try {
            file.outputStream().use { WavWriter.write(it,24000,2) { _,_ -> floatArrayOf(0f,0f,.5f,-.5f) } }
            WaveSource(file).use { s ->
                assertEquals(4,s.outputFrames)
                val data = s.block(0,4)
                assertEquals(.25f,data[2],.001f)
                assertEquals(-.5f,data[5],.001f)
                assertEquals(0f,s.block(4,1)[0])
                assertEquals(8,s.peaks(8).size)
            }
        } finally { file.delete() }
    }
    @Test fun offsetAndPeakProtection() {
        val file = File.createTempFile("perifonea",".wav")
        val mixed = File.createTempFile("mix",".wav")
        try {
            file.outputStream().use { WavWriter.write(it,48000,2) { _,_ -> FloatArray(4){.8f} } }
            mixed.outputStream().use { WaveMix.render(listOf(WaveLayer(file,1f,0),WaveLayer(file,1f,1)),it) }
            WaveSource(mixed).use { s ->
                assertEquals(3,s.frames)
                assertEquals(.49f,s.block(0,3)[0],.002f)
                assertEquals(.98f,s.block(0,3)[2],.002f)
            }
        } finally { file.delete(); mixed.delete() }
    }
    @Test fun malformedRejected() {
        val file = File.createTempFile("bad",".wav")
        try { file.writeText("not audio"); assertFails { WaveSource(file) } } finally { file.delete() }
    }
}

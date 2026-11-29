package pe.perifonea.app
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class NeuralRuntimeTest{
    @Test fun nativeRuntimeLoads(){
        assertNotNull(Class.forName("com.k2fsa.sherpa.onnx.OfflineTts"))
    }
    @Test fun catalogContainsOnlyLatinSpanish(){
        assertEquals(3,NeuralVoice.entries.size)
        for(v in NeuralVoice.entries){
            assertTrue(v.model.startsWith("es_MX-")||v.model.startsWith("es_AR-"))
            assertEquals(64,v.sha.length)
            assertTrue(v.url.startsWith("https://github.com/k2-fsa/sherpa-onnx/releases/"))
        }
    }
}

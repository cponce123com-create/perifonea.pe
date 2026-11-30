package pe.perifonea.app
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import pe.perifonea.audio.WaveSource
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class NeuralRuntimeTest{
    @Test fun nativeRuntimeLoads(){
        assertNotNull(Class.forName(NeuralBackend.runtimeClass))
        if(NeuralBackend.direct)assertTrue("Direct variant must not package Sherpa",runCatching{Class.forName("com.k2fsa.sherpa.onnx.OfflineTts")}.isFailure)
    }
    @Test fun catalogContainsOnlyLatinSpanish(){
        assertEquals(3,NeuralVoice.entries.size)
        for(v in NeuralVoice.entries){
            assertTrue(v.model.startsWith("es_MX-")||v.model.startsWith("es_AR-"))
            assertEquals(64,v.sha.length)
            assertTrue(v.url.startsWith("https://github.com/k2-fsa/sherpa-onnx/releases/"))
        }
    }
    @Test fun downloadInstallAndSynthesizeAld()=verifyVoice(NeuralVoice.ALD)
    @Test fun downloadInstallAndSynthesizeClaude()=verifyVoice(NeuralVoice.CLAUDE)
    @Test fun downloadInstallAndSynthesizeDaniela()=verifyVoice(NeuralVoice.DANIELA)
    private fun verifyVoice(voice:NeuralVoice){
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val store=NeuralVoices(context)
        val wav=File.createTempFile("neural_test",".wav",context.cacheDir)
        val alreadyInstalled=store.installed(voice)
        try{
            runBlocking{
                withTimeout(420000){
                    store.install(voice){_,_->}
                    assertTrue("Voice must be installed after verified download",store.installed(voice))
                    store.generate(voice,"Hola, bienvenidos a Perifonea.",1f,1f,wav)
                }
            }
            WaveSource(wav).use{source->
                assertTrue("${voice.name}: expected >24000 frames at 48 kHz, actual ${source.outputFrames}",source.outputFrames>24000)
                assertTrue("${voice.name}: expected peak >0.01, actual ${source.peaks().max()}",source.peaks().max()>.01f)
            }
        }finally{wav.delete();if(!alreadyInstalled&&store.installed(voice))runBlocking{store.remove(voice)}}
        if(NeuralBackend.legacy){
            val shared=File(context.filesDir,"neural_voices_v1/shared-espeak-v1/espeak-ng-data")
            assertTrue("Removing a model must not remove process-wide pronunciation data",File(shared,"phondata").isFile)
        }else assertFalse(File(context.filesDir,if(NeuralBackend.direct)"neural_voices_direct_v1/shared-espeak-v1" else "neural_voices_route_a_v1/shared-espeak-v1").exists())
    }
}

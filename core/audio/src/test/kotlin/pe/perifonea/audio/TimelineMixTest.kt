package pe.perifonea.audio
import kotlin.test.*
import java.io.File
class TimelineMixTest {
    @Test fun fadesAndCompression(){
        assertEquals(0f,WaveMix.fadeGain(0,48001,1f,0f))
        assertEquals(.5f,WaveMix.fadeGain(24000,48001,1f,0f),.001f)
        assertEquals(0f,WaveMix.fadeGain(48000,48001,0f,1f))
        assertEquals(.5f,WaveMix.compress(1f),.001f)
        assertEquals(-.5f,WaveMix.compress(-1f),.001f)
    }
    @Test fun trimPanOffsetAndDuration(){
        val source=File.createTempFile("source",".wav")
        val target=File.createTempFile("target",".wav")
        try{
            source.outputStream().use{WavWriter.write(it,48000,4){_,_->FloatArray(8){.4f}}}
            target.outputStream().use{WaveMix.render(listOf(WaveLayer(source,startFrame=2,trimStart=.5f,pan=1f)),it,MixOptions(targetFrames=6))}
            WaveSource(target).use{w->val x=w.block(0,6);assertEquals(6,w.frames);assertEquals(0f,x[3]);assertEquals(0f,x[4]);assertEquals(.4f,x[5],.002f);assertEquals(0f,x[9])}
        }finally{source.delete();target.delete()}
    }
    @Test fun duckingReducesMusic(){
        val voice=File.createTempFile("voice",".wav");val music=File.createTempFile("music",".wav")
        val output=File.createTempFile("output",".wav")
        try{
            voice.outputStream().use{WavWriter.write(it,48000,4800){_,n->FloatArray(n*2){.1f}}}
            music.outputStream().use{WavWriter.write(it,48000,4800){_,n->FloatArray(n*2){.2f}}}
            output.outputStream().use{WaveMix.render(listOf(WaveLayer(voice,role=LayerRole.VOICE),WaveLayer(music,role=LayerRole.MUSIC)),it,MixOptions(ducking=true))}
            WaveSource(output).use{assertTrue(it.block(4799,1)[0] < .20f)}
        }finally{voice.delete();music.delete();output.delete()}
    }
}

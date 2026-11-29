package pe.perifonea.audio
import kotlin.test.*
import java.io.File
class OriginalSoundsTest{
    @Test fun allSoundsProduceBoundedNonSilentWav(){
        OriginalSound.entries.forEach{kind->
            val file=File.createTempFile("sound",".wav")
            try{
                file.outputStream().use{OriginalSounds.render(kind,it)}
                WaveSource(file).use{s->
                    assertEquals((kind.seconds*48000).toInt(),s.frames)
                    val peak=s.peaks().max()
                    assertTrue(peak in 0.05f..0.96f)
                }
            }finally{file.delete()}
        }
    }
}

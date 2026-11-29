package pe.perifonea.audio
import java.io.File
import kotlin.test.*
class SpotBedTest{
    @Test fun generatedBedsHaveExactLengthAndSignal(){
        BedStyle.entries.forEach{style->
            val f=File.createTempFile("bed",".wav")
            try{f.outputStream().use{SpotBed.render(style,2,it)}
                WaveSource(f).use{s->assertEquals(96000,s.frames);assertTrue(s.peaks().max() in .03f..0.4f)}
            }finally{f.delete()}
        }
    }
}

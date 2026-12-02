package pe.perifonea.model
import kotlin.test.*
class ProjectTest {
    @Test fun textLimits(){
        val title="a".repeat(200);val script="b".repeat(20000)
        Project("1",title,script)
        assertFailsWith<IllegalArgumentException>{Project("1",title+"a",script)}
        assertFailsWith<IllegalArgumentException>{Project("1",title,script+"b")}
    }
    @Test fun durationUsesFrames() { assertEquals(1440000L, Project("1", "Spot").targetFrames) }
    @Test fun negativeClipRejected() { assertFailsWith<IllegalArgumentException> { Clip("1","a",-1,0,10) } }
}

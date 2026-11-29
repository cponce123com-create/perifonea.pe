package pe.perifonea.model
import kotlin.test.*
class ProjectTest {
    @Test fun durationUsesFrames() { assertEquals(1440000L, Project("1", "Spot").targetFrames) }
    @Test fun negativeClipRejected() { assertFailsWith<IllegalArgumentException> { Clip("1","a",-1,0,10) } }
}

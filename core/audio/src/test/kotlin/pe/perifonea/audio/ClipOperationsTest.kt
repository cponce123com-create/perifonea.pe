package pe.perifonea.audio
import kotlin.test.*
class ClipOperationsTest{
    @Test fun splitPreservesSourceAndPositions(){
        val e=TrackEdit(offsetSeconds=2f,trimStart=.2f,trimEnd=.8f,fadeIn=.1f,fadeOut=.2f)
        val (left,right)=ClipOperations.split(e,10f)
        assertEquals(.5f,left.trimEnd,.0001f)
        assertEquals(.5f,right.trimStart,.0001f)
        assertEquals(5f,right.offsetSeconds,.0001f)
        assertEquals(0f,left.fadeOut)
        assertEquals(0f,right.fadeIn)
        assertEquals(e.trimEnd,right.trimEnd)
    }
    @Test fun moveClampsAndSplitRejectsInvalid(){
        assertEquals(0f,ClipOperations.move(TrackEdit(offsetSeconds=2f),-4f).offsetSeconds)
        assertEquals(120f,ClipOperations.move(TrackEdit(),200f).offsetSeconds)
        assertFailsWith<IllegalArgumentException>{ClipOperations.split(TrackEdit(trimEnd=.01f),2f)}
    }
}

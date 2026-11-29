package pe.perifonea.audio
import kotlin.test.*
class TimelinePrecisionTest {
    @Test fun snappingAndBounds(){
        assertEquals(1.25f,TimelinePrecision.snap(1.23f,.25f))
        assertEquals(1.23f,TimelinePrecision.snap(1.23f,0f))
        assertEquals(120f,TimelinePrecision.snap(130f,.1f))
        assertFailsWith<IllegalArgumentException>{TimelinePrecision.snap(Float.NaN,.1f)}
    }
    @Test fun splitAtRealTime(){
        val e=TrackEdit(offsetSeconds=3f,trimStart=.2f,trimEnd=.8f)
        val (l,r)=ClipOperations.splitAt(e,10f,5f)
        assertEquals(.4f,l.trimEnd,.0001f)
        assertEquals(.4f,r.trimStart,.0001f)
        assertEquals(5f,r.offsetSeconds,.0001f)
        assertEquals(9f,TimelinePrecision.end(r,10f),.0001f)
        assertFailsWith<IllegalArgumentException>{ClipOperations.splitAt(e,10f,2f)}
    }
}

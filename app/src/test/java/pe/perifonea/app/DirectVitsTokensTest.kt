package pe.perifonea.app
import org.junit.Assert.*
import org.junit.Test
class DirectVitsTokensTest{
    private val lines=listOf("_ 0","^ 1","$ 2","a 3","  4","b 5")
    @Test fun boundaryAndBlankIds(){
        assertArrayEquals(longArrayOf(1,0,3,0,4,0,5,0,2),DirectVitsTokens(lines).encode(intArrayOf(97,32,98)))
    }
    @Test fun missingTokenFails(){
        assertTrue(runCatching{DirectVitsTokens(lines).encode(intArrayOf(241))}.isFailure)
    }
    @Test fun invalidTokenTableFails(){
        assertTrue(runCatching{DirectVitsTokens(lines+"a 6")}.isFailure)
    }
}

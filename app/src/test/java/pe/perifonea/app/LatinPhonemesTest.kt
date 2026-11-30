package pe.perifonea.app
import org.junit.Assert.*
import org.junit.Test
class LatinPhonemesTest {
    private fun ipa(s:String,ar:Boolean=false)=LatinPhonemes.encode(s,ar).joinToString(" / "){String(it,0,it.size)}
    @Test fun seseoAndRegionalYeismo(){
        assertEquals("s",ipa("casa").filter{it=='s'})
        assertTrue(ipa("llama").startsWith("ʝ"))
        assertTrue(ipa("llama",true).startsWith("ʃ"))
        assertTrue(ipa("niño").contains("ɲ"))
        assertTrue(ipa("queso").startsWith("k"))
    }
    @Test fun numbersAndUnknownBrandsAreNotDropped(){
        assertTrue(ipa("Perifonea 2").contains("dos"))
        assertTrue(ipa("Chanchamayo").contains("tʃ"))
        assertTrue(ipa("¡Hola! ¿Qué tal?").contains(" / "))
        assertTrue(runCatching{ipa("hola ☀")}.isFailure)
    }
    @Test fun unsupportedTokensFailInsteadOfSkipping(){
        assertTrue(runCatching{LatinPhonemes.requireSupported(arrayOf(intArrayOf(97,98)),listOf("a 1"))}.isFailure)
        LatinPhonemes.requireSupported(arrayOf(intArrayOf(97,32,98)),listOf("a 1","  2","b 3"))
    }
}

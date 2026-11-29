package pe.perifonea.app
import java.util.Locale
import org.junit.Test
import org.junit.Assert.*
class LatinVoiceLocaleTest{
    @Test fun acceptsLatinAndGenericSpanish(){
        assertTrue(isLatinSpanish(Locale("es","PE")))
        assertTrue(isLatinSpanish(Locale("es","MX")))
        assertTrue(isLatinSpanish(Locale("es","AR")))
        assertTrue(isLatinSpanish(Locale("es","419")))
        assertTrue(isLatinSpanish(Locale("es")))
        assertTrue(isLatinSpanish(Locale("spa")))
        assertFalse(isLatinSpanish(Locale("es","ES")))
        assertFalse(isLatinSpanish(Locale("en","US")))
    }
}

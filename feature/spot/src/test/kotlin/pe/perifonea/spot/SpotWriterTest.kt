package pe.perifonea.spot
import kotlin.test.*
class SpotWriterTest {
    @Test fun includesUserOffer() {
        val result = SpotWriter.draft(SpotBrief("Marcianos Gómez","Marcianos de fruta a S/ 2.50",30))
        assertTrue(result.contains("Marcianos Gómez"))
        assertTrue(result.contains("S/ 2.50"))
    }
    @Test fun blankRejected() { assertFailsWith<IllegalArgumentException> { SpotWriter.draft(SpotBrief("","Oferta",30)) } }
}

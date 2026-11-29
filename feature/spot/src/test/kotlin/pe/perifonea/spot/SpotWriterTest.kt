package pe.perifonea.spot
import kotlin.test.*
class SpotWriterTest{
    @Test fun preservesOfferAndContact(){
        val text=SpotWriter.draft(SpotBrief("Marcianos Gómez","Fruta a S/ 2.50",30,SpotStyle.COMMERCIAL,"WhatsApp: 910 223 412","Sabor de otro planeta"))
        assertTrue(text.contains("S/ 2.50"));assertTrue(text.contains("910 223 412"));assertTrue(text.contains("Sabor de otro planeta"))
    }
    @Test fun rejectsBlankAndUnsupportedDuration(){
        assertFailsWith<IllegalArgumentException>{SpotWriter.draft(SpotBrief("","Oferta",30))}
        assertFailsWith<IllegalArgumentException>{SpotWriter.draft(SpotBrief("Tienda","Oferta",20))}
    }
    @Test fun normalizesPeruvianMoneyAndTaggedPhones(){
        assertEquals("2 soles con 50 céntimos",SpanishSpeech.normalize("S/ 2.50"))
        assertEquals("un sol",SpanishSpeech.normalize("S/1.00"))
        assertEquals("2 soles con 50 céntimos.",SpanishSpeech.normalize("S/ 2.5."))
        assertEquals("S/ 1,250.00",SpanishSpeech.normalize("S/ 1,250.00"))
        assertEquals("WhatsApp: nueve uno cero, dos dos tres, cuatro uno dos",SpanishSpeech.normalize("WhatsApp: 910 223 412"))
    }
    @Test fun estimateAndStyles(){
        assertEquals(2.0,SpotWriter.estimateSeconds("uno dos tres cuatro cinco",150))
        assertTrue(SpotStyle.entries.map{SpotWriter.draft(SpotBrief("Tienda","Oferta",30,it))}.distinct().size==6)
    }
}

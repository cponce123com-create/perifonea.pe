package pe.perifonea.spot

enum class SpotStyle(val label:String){ COMMERCIAL("Comercial alegre"), OFFER("Oferta"), TROPICAL("Tropical"), EVENT("Evento"), INSTITUTIONAL("Institucional"), PERIFONEO("Perifoneo") }
data class SpotBrief(val business:String,val offer:String,val seconds:Int,val style:SpotStyle=SpotStyle.COMMERCIAL,val contact:String="",val slogan:String="")
object SpotWriter{
    /** Offline templates, no invented prices, discounts or claims. */
    fun draft(brief:SpotBrief):String{
        val name=brief.business.trim();val offer=brief.offer.trim().trimEnd('.','!','?')
        require(name.isNotBlank()&&offer.isNotBlank()&&brief.seconds in listOf(15,30,45,60))
        val intro=when(brief.style){
            SpotStyle.COMMERCIAL->"¡Atención!";SpotStyle.OFFER->"¡Tenemos una oferta para ti!"
            SpotStyle.TROPICAL->"¡Que se escuche la alegría!";SpotStyle.EVENT->"¡Atención, tenemos una invitación!"
            SpotStyle.INSTITUTIONAL->"Te presentamos";SpotStyle.PERIFONEO->"¡Atención, atención!"
        }
        val call=when(brief.style){
            SpotStyle.EVENT->"¡No te lo pierdas!";SpotStyle.INSTITUTIONAL->"Conoce más.";else->"¡Anímate a probarlo!"
        }
        val extra=if(brief.seconds>=45)" Descubre los detalles y elige lo que más te gusta." else ""
        val close=brief.slogan.trim().ifBlank{if(brief.seconds>15)"¡Recuerda, $name!" else ""}
        return listOf(intro,"$name. $offer.",extra.trim(),if(brief.seconds>15)call else "",brief.contact.trim(),close).filter{it.isNotBlank()}.joinToString(" ")
    }
    fun estimateSeconds(text:String,wordsPerMinute:Int=145):Double{
        require(wordsPerMinute in 60..300)
        val words=text.trim().split(Regex("\\s+")).count{it.isNotBlank()}
        return words*60.0/wordsPerMinute
    }
}
/** Conservative text normalization for Peru. Only explicit currency and tagged phone numbers. */
object SpanishSpeech{
    private val money=Regex("S/\\s*(\\d{1,6})(?:[.,](\\d{1,2}))?(?![\\d]|[.,]\\d)",RegexOption.IGNORE_CASE)
    private val phone=Regex("(WhatsApp|teléfono|celular)\\s*[: ]\\s*(\\d{3})[ -]?(\\d{3})[ -]?(\\d{3})(?!\\d)",RegexOption.IGNORE_CASE)
    private val digits=listOf("cero","uno","dos","tres","cuatro","cinco","seis","siete","ocho","nueve")
    fun normalize(text:String):String{
        val currency=money.replace(text){m->
            val whole=m.groupValues[1].toInt();val cents=m.groupValues[2].padEnd(2,'0').toIntOrNull()?:0
            val base=if(whole==1)"un sol" else "$whole soles"
            if(cents==0)base else base+" con "+(if(cents==1)"un céntimo" else "$cents céntimos")
        }
        return phone.replace(currency){m->m.groupValues[1]+": "+m.groupValues.drop(2).joinToString(", "){g->g.map{digits[it-'0']}.joinToString(" ")}}
    }
}

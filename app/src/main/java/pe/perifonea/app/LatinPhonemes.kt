package pe.perifonea.app

import java.text.Normalizer
import java.util.Locale

/**
 * Original, experimental Latin American grapheme-to-phoneme rules.
 * Not derived from eSpeak, gruut or an external dictionary. No network.
 * Seseo, yeismo and an optional River Plate realization; not an acoustic quality guarantee.
 * Reject unsupported graphemes/tokens rather than silently omitting words.
 */
object LatinPhonemes {
    private val digits=listOf("cero","uno","dos","tres","cuatro","cinco","seis","siete","ocho","nueve")
    private val vowels="aeiouáéíóúü"
    private val accented="áéíóú"
    private fun plain(c:Char)=when(c){'á'->'a';'é'->'e';'í'->'i';'ó'->'o';'ú','ü'->'u';else->c}
    fun encode(text:String,riverPlate:Boolean=false):Array<IntArray>{
        require(text.isNotBlank()&&text.length<=2000)
        val normalized=Normalizer.normalize(text,Normalizer.Form.NFC).lowercase(Locale.ROOT)
        val words=buildString{
            normalized.forEach{c->when{
                c in '0'..'9'->append(" "+digits[c-'0']+" ")
                c=='%'->append(" por ciento ")
                c=='$'->append(" dólares ")
                c=='&'->append(" y ")
                c=='¿'||c=='¡'||c=='"'||c=='«'||c=='»'->append(' ')
                c=='-'||c=='/'||c=='('||c==')'||c.isWhitespace()->append(' ')
                c in "abcdefghijklmnopqrstuvwxyzáéíóúüñ.,;:!?"->append(c)
                else->throw IllegalArgumentException("Carácter no admitido por el locutor experimental: "+c)
            }}
        }
        val result=mutableListOf<IntArray>()
        val sentence=StringBuilder()
        fun flush(){
            val value=sentence.toString().trim()
            if(value.any{it.isLetter()})result.add(value.codePoints().toArray())
            sentence.setLength(0)
        }
        for(m in Regex("[a-záéíóúüñ]+|[.,;:!?]").findAll(words)){
            val token=m.value
            if(token.length==1&&token[0] in ".,;:!?"){
                // Comma and sentence terminators are explicit model punctuation.
                if(sentence.isNotEmpty())sentence.append(if(token[0] in ";:")',' else token[0])
                if(token[0] in ".!?")flush()
            }else{
                if(sentence.isNotEmpty())sentence.append(' ')
                sentence.append(word(token,riverPlate))
            }
        }
        flush()
        require(result.isNotEmpty()){"No hay palabras pronunciables"}
        return result.toTypedArray()
    }
    private fun word(w:String,riverPlate:Boolean):String{
        if(w=="y")return "i"
        if(w=="h")return "atʃe"
        val silentU={i:Int->i>0&&i+1<w.length&&w[i]=='u'&&w[i-1] in "gq"&&plain(w[i+1]) in "ei"}
        val nuclei=w.indices.filter{w[it] in vowels&&!silentU(it)}
        require(nuclei.isNotEmpty()||w=="y"){"Palabra sin vocal: "+w}
        val explicit=w.indexOfFirst{it in accented}
        val stress=if(explicit>=0)explicit else if(nuclei.size>1&&w.last() in "aeiounsü")nuclei[nuclei.size-2] else nuclei.last()
        val out=StringBuilder()
        var i=0
        val ye=if(riverPlate)"ʃ" else "ʝ"
        while(i<w.length){
            val c=w[i];val next=w.getOrNull(i+1);val prev=w.getOrNull(i-1)
            val pair=w.substring(i,minOf(i+2,w.length))
            if(i==stress&&nuclei.size>1)out.append('ˈ')
            when{
                pair=="ch"->{out.append("tʃ");i+=2;continue}
                pair=="ll"->{out.append(ye);i+=2;continue}
                pair=="rr"->{out.append("r");i+=2;continue}
                pair=="qu"&&w.getOrNull(i+2)?.let{plain(it) in "ei"}==true->{out.append('k');i+=2;continue}
                pair=="gu"&&w.getOrNull(i+2)?.let{plain(it) in "ei"}==true->{out.append('ɡ');i+=2;continue}
            }
            out.append(when(c){
                in vowels->plain(c).toString()
                'h'->""
                'c'->if(next?.let{plain(it) in "ei"}==true)"s" else "k"
                'z','s'->"s"
                'g'->if(next?.let{plain(it) in "ei"}==true)"x" else if(i==0||prev in listOf('n','m'))"ɡ" else "ɣ"
                'j'->"x"
                'b','v'->if(i==0||prev in listOf('m','n'))"b" else "β"
                'd'->if(i==0||prev in listOf('n','l'))"d" else "ð"
                'ñ'->"ɲ"
                'r'->if(i==0||prev in listOf('n','l','s'))"r" else "ɾ"
                'y'->if(i==w.lastIndex)"i" else ye
                'x'->if(i==0)"s" else "ks"
                'q','k'->"k"
                'w'->"w"
                else->c.toString()
            })
            i++
        }
        return out.toString()
    }
    fun requireSupported(sentences:Array<IntArray>,lines:List<String>){
        // Sherpa tokens are written as token + whitespace + decimal ID; space is a literal token.
        val supported=lines.mapNotNull{line->
            val match=Regex("^(.*)\\s+([0-9]+)\\s*$").matchEntire(line)?:return@mapNotNull null
            val raw=match.groupValues[1]
            when{raw.isBlank()->32;raw.codePointCount(0,raw.length)==1->raw.codePointAt(0);else->null}
        }.toSet()
        require(supported.isNotEmpty()){"Tabla de fonemas inválida"}
        val missing=sentences.flatMap{it.toList()}.filter{it !in supported}.distinct()
        require(missing.isEmpty()){"Fonemas no soportados por este modelo: "+missing.joinToString(","){String(Character.toChars(it))}}
    }
}

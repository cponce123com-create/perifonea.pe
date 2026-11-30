package pe.perifonea.app

/** Piper VITS boundary and blank token mapping. Never discard unknown phonemes. */
internal class DirectVitsTokens(lines:List<String>){
    private val ids=buildMap<Int,Long>{
        for(line in lines){
            if(line.isBlank())continue
            val match=Regex("^(.*)\\s+([0-9]+)\\s*$").matchEntire(line)
                ?:throw IllegalArgumentException("Formato de tokens no reconocido")
            val raw=match.groupValues[1]
            val symbol=if(raw.isBlank())" " else raw.trimEnd()
            require(symbol.codePointCount(0,symbol.length)==1){"Token no unitario"}
            val key=symbol.codePointAt(0)
            val id=match.groupValues[2].toLong()
            require(!containsKey(key)){"Token duplicado"}
            put(key,id)
        }
    }
    private fun id(code:Int)=requireNotNull(ids[code]){"Fonema no soportado: U+"+code.toString(16)}
    private val bos=id('^'.code)
    private val pad=id('_'.code)
    private val eos=id('$'.code)
    fun encode(phonemes:IntArray):LongArray{
        require(phonemes.isNotEmpty()&&phonemes.size<=300){"Fragmento de locución demasiado largo"}
        return LongArray(phonemes.size*2+3){i->
            when{
                i==0->bos
                i==phonemes.size*2+2->eos
                i%2==1->pad
                else->id(phonemes[i/2-1])
            }
        }
    }
}

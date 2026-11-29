package pe.perifonea.audio

import kotlin.math.*

data class VoiceFx(val lowDb:Float=0f,val midDb:Float=0f,val highDb:Float=0f,val echo:Float=0f,val deEss:Float=0f){
    init{require(lowDb in -12f..12f && midDb in -12f..12f && highDb in -12f..12f && echo in 0f..0.6f && deEss in 0f..1f)}
}

/** Direct form II transposed. Coefficients normalized to a0=1. */
internal class Biquad(private val b0:Double,private val b1:Double,private val b2:Double,private val a1:Double,private val a2:Double){
    private var z1=0.0;private var z2=0.0
    fun process(x:Double):Double{
        val y=b0*x+z1
        z1=b1*x-a1*y+z2
        z2=b2*x-a2*y
        return y
    }
    companion object{
        fun peaking(hz:Double,db:Double,q:Double=.9):Biquad{
            val a=10.0.pow(db/40.0);val w=2*PI*hz/48000.0
            val alpha=sin(w)/(2*q);val c=cos(w);val a0=1+alpha/a
            return Biquad((1+alpha*a)/a0,-2*c/a0,(1-alpha*a)/a0,-2*c/a0,(1-alpha/a)/a0)
        }
    }
}
internal class VoiceProcessor(private val fx:VoiceFx){
    private val filters=Array(2){arrayOf(Biquad.peaking(200.0,fx.lowDb.toDouble()),Biquad.peaking(1800.0,fx.midDb.toDouble()),Biquad.peaking(6500.0,fx.highDb.toDouble()))}
    private val echoBuffer=FloatArray(8640*2)
    private var position=0
    private val low=DoubleArray(2)
    private val deEnvelope=DoubleArray(2)
    fun process(stereo:FloatArray,index:Int){
        for(c in 0..1){
            var x=stereo[index+c].toDouble()
            for(filter in filters[c])x=filter.process(x)
            if(fx.deEss>0f){
                low[c]+=.46*(x-low[c])
                val high=x-low[c]
                val amount=abs(high)
                deEnvelope[c]+=(amount-deEnvelope[c])*(if(amount>deEnvelope[c]) .025 else .001)
                val reduction=((deEnvelope[c]-.045)*8.0).coerceIn(0.0,.7)*fx.deEss
                x-=high*reduction
            }
            if(fx.echo>0f){
                val delayed=echoBuffer[position+c]
                echoBuffer[position+c]=(x+delayed*.24).toFloat()
                x+=delayed*fx.echo
            }
            stereo[index+c]=x.toFloat()
        }
        position=(position+2)%echoBuffer.size
    }
}

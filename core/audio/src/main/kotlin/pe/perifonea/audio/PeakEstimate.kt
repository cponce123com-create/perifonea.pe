package pe.perifonea.audio

import kotlin.math.abs

/** 4x cubic inter-sample peak estimate. Not an ITU true-peak compliant FIR meter. */
class PeakEstimate {
    private val history=Array(2){DoubleArray(4)}
    private var frames=0L
    var peak=0.0
        private set
    fun push(stereo:FloatArray){
        require(stereo.size%2==0)
        for(i in stereo.indices step 2){
            for(c in 0..1){
                val x=stereo[i+c].toDouble();require(x.isFinite())
                peak=maxOf(peak,abs(x))
                val h=history[c]
                h[0]=h[1];h[1]=h[2];h[2]=h[3];h[3]=x
                if(frames>=3)for(k in 1..3){
                    val t=k*.25
                    val y=.5*((2*h[1])+(-h[0]+h[2])*t+(2*h[0]-5*h[1]+4*h[2]-h[3])*t*t+(-h[0]+3*h[1]-3*h[2]+h[3])*t*t*t)
                    peak=maxOf(peak,abs(y))
                }
            }
            frames++
        }
    }
}

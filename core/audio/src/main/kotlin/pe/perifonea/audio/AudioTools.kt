package pe.perifonea.audio
import java.io.File
import java.io.OutputStream
import kotlin.math.abs

object AudioTools{
    fun metrics(file:File,maxSeconds:Int=120):AudioMetrics=WaveSource(file,maxSeconds).use{s->
        val meter=AudioMeter();var pos=0
        while(pos<s.outputFrames){val n=minOf(4096,s.outputFrames-pos);meter.push(s.block(pos,n));pos+=n}
        meter.result()
    }
    /** Trim leading/trailing quiet regions, with padding; keep the original if entirely quiet. */
    fun silenceBounds(file:File,threshold:Float=.012f,paddingMs:Int=80):IntRange=WaveSource(file).use{s->
        require(threshold in .0001f..0.5f && paddingMs in 0..1000)
        var first=-1;var last=-1;var pos=0
        while(pos<s.outputFrames){
            val n=minOf(4096,s.outputFrames-pos);val data=s.block(pos,n)
            for(i in 0 until n)if(maxOf(abs(data[i*2]),abs(data[i*2+1]))>=threshold){if(first<0)first=pos+i;last=pos+i}
            pos+=n
        }
        if(first<0)0 until s.outputFrames else (first-paddingMs*48).coerceAtLeast(0)..(last+paddingMs*48).coerceAtMost(s.outputFrames-1)
    }
    fun convert(file:File,output:OutputStream,preset:MasterPreset,trimSilence:Boolean){
        WaveSource(file).use{s->
            val bounds=if(trimSilence)silenceBounds(file)else 0 until s.outputFrames
            val meter=AudioMeter();var pos=bounds.first
            while(pos<=bounds.last){
                val n=minOf(4096,bounds.last-pos+1);val x=s.block(pos,n)
                if(preset.mono)Mastering.mono(x);meter.push(x);pos+=n
            }
            val gain=Mastering.gain(meter.result(),preset)
            WavWriter.write(output,48000,bounds.last-bounds.first+1){offset,n->
                s.block(bounds.first+offset,n).also{x->if(preset.mono)Mastering.mono(x);for(i in x.indices)x[i]*=gain}
            }
        }
    }
}

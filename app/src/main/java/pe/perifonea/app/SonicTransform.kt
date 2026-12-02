package pe.perifonea.app

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import pe.perifonea.audio.WaveSource
import pe.perifonea.audio.WavWriter
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt
import kotlin.math.pow

/** Offline Sonic transformation, with bounded temporary PCM storage. */
@androidx.annotation.OptIn(UnstableApi::class)
object SonicTransform {
    fun render(source:File,target:File,speed:Float,semitones:Float){
        require(speed in .75f..1.5f && semitones in -6f..6f)
        val sonic=SonicAudioProcessor()
        val raw=File.createTempFile("sonic",".pcm",target.parentFile)
        try{
            WaveSource(source).use{s->
                require(s.outputFrames/speed<=120*48000){"El resultado supera 120 segundos"}
                val pitch=2.0.pow(semitones/12.0).toFloat()
                if(speed==1f && semitones==0f){
                    target.outputStream().buffered().use{out->WavWriter.write(out,48000,s.outputFrames){first,n->s.block(first,n)}}
                    return
                }
                sonic.setSpeed(speed);sonic.setPitch(pitch)
                sonic.configure(AudioProcessor.AudioFormat(48000,2,C.ENCODING_PCM_16BIT))
                sonic.flush(AudioProcessor.StreamMetadata.DEFAULT)
                val input=ByteBuffer.allocateDirect(4096*4).order(ByteOrder.nativeOrder())
                var bytes=0L
                raw.outputStream().buffered().use{out->
                    fun drain():Int{
                        val b=sonic.output
                        val size=b.remaining()
                        if(size>0){
                            require(size%4==0)
                            bytes+=size;require(bytes<=120L*48000*4){"El resultado supera 120 segundos"}
                            val chunk=ByteArray(minOf(16384,size))
                            while(b.hasRemaining()){val n=minOf(chunk.size,b.remaining());b.get(chunk,0,n);out.write(chunk,0,n)}
                        }
                        return size
                    }
                    var first=0
                    while(first<s.outputFrames){
                        val n=minOf(4096,s.outputFrames-first);val x=s.block(first,n)
                        input.clear()
                        for(v in x)input.putShort((v.coerceIn(-1f,1f)*32767f).roundToInt().toShort())
                        input.flip()
                        while(input.hasRemaining()){
                            val old=input.position();sonic.queueInput(input)
                            val written=drain()
                            check(input.position()>old||written>0){"El procesador de audio no avanzó"}
                        }
                        first+=n
                    }
                    sonic.queueEndOfStream()
                    var idle=0
                    while(!sonic.isEnded){idle=if(drain()==0)idle+1 else 0;check(idle<20){"El procesador no terminó"}}
                }
                require(bytes>0)
                RandomAccessFile(raw,"r").use{pcm->
                    target.outputStream().buffered().use{out->
                        WavWriter.write(out,48000,(bytes/4).toInt()){_,n->
                            val data=ByteArray(n*4);pcm.readFully(data)
                            val buffer=ByteBuffer.wrap(data).order(ByteOrder.nativeOrder()).asShortBuffer()
                            FloatArray(n*2){buffer.get()/32768f}
                        }
                    }
                }
            }
        }finally{sonic.reset();raw.delete()}
    }
}

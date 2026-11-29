package pe.perifonea.app
import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import pe.perifonea.audio.WaveSource
import pe.perifonea.audio.WavWriter
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Import local audio/video through platform codecs, bounded disk streaming. */
object AudioImport {
    fun convert(context:Context,uri:Uri,target:File) {
        val source=File.createTempFile("incoming",".bin",context.cacheDir)
        try {
            requireNotNull(context.contentResolver.openInputStream(uri)){"No se pudo abrir el audio"}.use{input->
                source.outputStream().buffered().use{out->
                    val buffer=ByteArray(32768);var total=0L
                    while(true){val n=input.read(buffer);if(n<0)break;total+=n;require(total<=100_000_000){"Archivo superior a 100 MB"};out.write(buffer,0,n)}
                }
            }
            if(runCatching{WaveSource(source).use{}}.isSuccess){
                WaveSource(source).use{w->
                    target.outputStream().buffered().use{out->WavWriter.write(out,48000,w.outputFrames){first,n->w.block(first,n)}}
                }
            }else decode(source,target)
            WaveSource(target).use{}
        } finally {source.delete()}
    }
    private fun decode(source:File,target:File){
        val extractor=MediaExtractor()
        var codec:MediaCodec?=null
        val raw=File.createTempFile("decoded",".pcm",target.parentFile)
        try{
            extractor.setDataSource(source.absolutePath)
            val index=(0 until extractor.trackCount).firstOrNull{extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/")==true}
                ?:error("El archivo no contiene audio")
            val format=extractor.getTrackFormat(index)
            if(format.containsKey(MediaFormat.KEY_DURATION))require(format.getLong(MediaFormat.KEY_DURATION)<=121_000_000L){"Máximo 120 segundos por fuente"}
            extractor.selectTrack(index)
            val decoder=MediaCodec.createDecoderByType(requireNotNull(format.getString(MediaFormat.KEY_MIME)));codec=decoder
            format.setInteger(MediaFormat.KEY_PCM_ENCODING,AudioFormat.ENCODING_PCM_16BIT)
            decoder.configure(format,null,null,0);decoder.start()
            val info=MediaCodec.BufferInfo()
            var inputDone=false;var outputDone=false;var idle=0
            var rate=0;var channels=0;var written=0L
            raw.outputStream().buffered().use{out->
                while(!outputDone){
                    var progressed=false
                    if(!inputDone){
                        val n=decoder.dequeueInputBuffer(10000)
                        if(n>=0){
                            val buffer=requireNotNull(decoder.getInputBuffer(n));buffer.clear()
                            val count=extractor.readSampleData(buffer,0)
                            if(count<0){decoder.queueInputBuffer(n,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inputDone=true}
                            else {decoder.queueInputBuffer(n,0,count,extractor.sampleTime,0);extractor.advance()}
                            progressed=true
                        }
                    }
                    val indexOut=decoder.dequeueOutputBuffer(info,10000)
                    if(indexOut==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
                        val f=decoder.outputFormat
                        val newRate=f.getInteger(MediaFormat.KEY_SAMPLE_RATE);val newChannels=f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        val encoding=if(f.containsKey(MediaFormat.KEY_PCM_ENCODING))f.getInteger(MediaFormat.KEY_PCM_ENCODING) else AudioFormat.ENCODING_PCM_16BIT
                        require(newRate in 8000..96000 && newChannels in 1..2 && encoding==AudioFormat.ENCODING_PCM_16BIT){"Formato PCM no compatible (solo mono/estéreo de 16 bits)"}
                        require(written==0L || (rate==newRate && channels==newChannels)){"El formato cambia durante el audio"}
                        rate=newRate;channels=newChannels;progressed=true
                    }else if(indexOut>=0){
                        try{
                            if(info.size>0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG==0){
                                require(rate>0 && channels>0 && info.size%(channels*2)==0)
                                written+=info.size
                                require(written<=rate.toLong()*channels*2*120){"Máximo 120 segundos por fuente"}
                                val b=requireNotNull(decoder.getOutputBuffer(indexOut));b.position(info.offset);b.limit(info.offset+info.size)
                                val chunk=ByteArray(minOf(32768,info.size))
                                while(b.hasRemaining()){val n=minOf(b.remaining(),chunk.size);b.get(chunk,0,n);out.write(chunk,0,n)}
                            }
                            outputDone=info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM!=0
                        }finally{decoder.releaseOutputBuffer(indexOut,false)}
                        progressed=true
                    }
                    idle=if(progressed)0 else idle+1
                    check(idle<300){"El decodificador no responde"}
                }
            }
            require(written>0 && rate>0 && channels>0){"Audio vacío"}
            val frames=(written/(channels*2)).toInt()
            RandomAccessFile(raw,"r").use{input->
                target.outputStream().buffered().use{out->
                    WavWriter.write(out,rate,frames){_,n->
                        val bytes=ByteArray(n*channels*2);input.readFully(bytes)
                        val pcm=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        FloatArray(n*2).also{result->repeat(n){i->
                            val left=pcm.get()/32768f;val right=if(channels==2)pcm.get()/32768f else left
                            result[i*2]=left;result[i*2+1]=right
                        }}
                    }
                }
            }
        }finally{codec?.let{runCatching{it.stop()};runCatching{it.release()}};extractor.release();raw.delete()}
    }
}

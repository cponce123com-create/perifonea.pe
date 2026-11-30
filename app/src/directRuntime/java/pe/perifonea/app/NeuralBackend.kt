package pe.perifonea.app

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.nio.FloatBuffer
import java.nio.LongBuffer

/** Experimental direct VITS inference. No Sherpa dependency in this build. */
internal object NeuralBackend {
    const val legacy=false
    const val direct=true
    const val runtimeClass="ai.onnxruntime.OrtEnvironment"

    fun generate(model:File,tokens:File,data:File?,text:String,speed:Float,voice:NeuralVoice):NeuralAudio{
        check(data==null)
        val sentences=LatinPhonemes.encode(text,voice==NeuralVoice.DANIELA)
        val tokenizer=DirectVitsTokens(tokens.readLines())
        val env=OrtEnvironment.getEnvironment()
        OrtSession.SessionOptions().use{options->
            options.setIntraOpNumThreads(2)
            options.setInterOpNumThreads(1)
            env.createSession(model.absolutePath,options).use{session->
                val rate=session.metadata.customMetadata["sample_rate"]?.toIntOrNull()
                require(rate!=null&&rate in 8000..96000){"Frecuencia del modelo no disponible"}
                val names=session.inputNames
                require(names.containsAll(setOf("input","input_lengths","scales"))&&names.all{it in setOf("input","input_lengths","scales","sid","langid")}){"Entradas VITS no compatibles: "+names}
                require(session.outputNames.size==1){"Salida VITS no compatible"}
                val chunks=mutableListOf<FloatArray>()
                var frames=0L
                for(sentence in sentences){
                    val ids=tokenizer.encode(sentence)
                    val input=linkedMapOf<String,OnnxTensor>()
                    fun putLong(name:String,value:LongArray,shape:LongArray){input[name]=OnnxTensor.createTensor(env,LongBuffer.wrap(value),shape)}
                    try{
                        putLong("input",ids,longArrayOf(1,ids.size.toLong()))
                        putLong("input_lengths",longArrayOf(ids.size.toLong()),longArrayOf(1))
                        input["scales"]=OnnxTensor.createTensor(env,FloatBuffer.wrap(floatArrayOf(.667f,1f/speed,.8f)),longArrayOf(3))
                        if("sid" in names)putLong("sid",longArrayOf(0),longArrayOf(1))
                        if("langid" in names)putLong("langid",longArrayOf(0),longArrayOf(1))
                        session.run(input).use{result->
                            val tensor=result[0] as? OnnxTensor?:error("Salida no tensorial")
                            val buffer=requireNotNull(tensor.floatBuffer)
                            val count=buffer.remaining()
                            require(count>0&&frames+count<=rate.toLong()*120){"Locución fuera del límite"}
                            val pcm=FloatArray(count);buffer.get(pcm)
                            require(pcm.all{it.isFinite()}){"PCM inválido"}
                            chunks.add(pcm);frames+=count
                        }
                    }finally{input.values.forEach{it.close()}}
                }
                val audio=FloatArray(frames.toInt());var offset=0
                chunks.forEach{it.copyInto(audio,offset);offset+=it.size}
                return NeuralAudio(audio,rate)
            }
        }
    }
}

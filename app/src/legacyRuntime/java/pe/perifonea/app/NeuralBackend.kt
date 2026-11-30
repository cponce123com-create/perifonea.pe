package pe.perifonea.app
import com.k2fsa.sherpa.onnx.*
import java.io.File
internal object NeuralBackend {
    const val legacy = true
    fun generate(model:File,tokens:File,data:File?,text:String,speed:Float,voice:NeuralVoice):GeneratedAudio {
        val engine=OfflineTts(config=OfflineTtsConfig(model=OfflineTtsModelConfig(
            vits=OfflineTtsVitsModelConfig(model=model.path,tokens=tokens.path,dataDir=requireNotNull(data).path),
            numThreads=2,debug=false,provider="cpu"),maxNumSentences=1))
        try{return engine.generate(text=text,sid=0,speed=speed)}finally{engine.release()}
    }
}

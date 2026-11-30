package pe.perifonea.app
import com.k2fsa.sherpa.onnx.*
import java.io.File
internal object NeuralBackend {
    const val legacy = false
    fun generate(model:File,tokens:File,data:File?,text:String,speed:Float,voice:NeuralVoice):GeneratedAudio {
        val phonemes=LatinPhonemes.encode(text,voice==NeuralVoice.DANIELA)
        LatinPhonemes.requireSupported(phonemes,tokens.readLines())
        val engine=OfflineTts(config=OfflineTtsConfig(model=OfflineTtsModelConfig(
            vits=OfflineTtsVitsModelConfig(model=model.path,tokens=tokens.path),
            numThreads=2,debug=false,provider="cpu"),maxNumSentences=1))
        try{return engine.generateWithConfig(text="",config=GenerationConfig(speed=speed,sid=0,phonemeCodepoints=phonemes))}
        finally{engine.release()}
    }
}

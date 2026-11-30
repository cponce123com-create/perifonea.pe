package pe.perifonea.app

/** Backend-independent mono PCM result. */
internal data class NeuralAudio(val samples:FloatArray,val sampleRate:Int)

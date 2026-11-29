package pe.perifonea.audio

/** Interleaved stereo, normalized floating PCM. All inputs must share the sample rate. */
data class PcmLayer(val samples: FloatArray, val startFrame: Int = 0, val gain: Float = 1f) {
    init { require(samples.size % 2 == 0 && startFrame >= 0 && gain.isFinite() && gain in 0f..4f) }
}
object PcmMixer {
    /** Mix a bounded block; avoids allocating a buffer for an entire long project. */
    fun mixBlock(layers: List<PcmLayer>, firstFrame: Int, frameCount: Int): FloatArray {
        require(firstFrame >= 0 && frameCount in 0..65536)
        val output = FloatArray(frameCount * 2)
        for (layer in layers) {
            val overlapStart = maxOf(firstFrame.toLong(), layer.startFrame.toLong())
            val overlapEnd = minOf(firstFrame.toLong() + frameCount, layer.startFrame.toLong() + layer.samples.size / 2)
            for (frame in overlapStart until overlapEnd) {
                val src = ((frame - layer.startFrame) * 2).toInt()
                val dst = ((frame - firstFrame) * 2).toInt()
                for (ch in 0..1) {
                    val sample = layer.samples[src + ch]
                    if (sample.isFinite()) output[dst + ch] += sample.coerceIn(-1f, 1f) * layer.gain
                }
            }
        }
        for (i in output.indices) output[i] = output[i].coerceIn(-1f, 1f)
        return output
    }
}

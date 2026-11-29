package pe.perifonea.audio

import java.io.File
import java.io.OutputStream

data class WaveLayer(val file: File, val gain: Float = 1f, val startFrame: Int = 0) {
    init { require(gain.isFinite() && gain in 0f..2f && startFrame in 0..5760000) }
}
object WaveMix {
    /** Render at 48kHz; peak-safe scaling across the whole mix, preserving relative levels. */
    fun render(layers: List<WaveLayer>, output: OutputStream) {
        require(layers.isNotEmpty() && layers.size <= 8)
        val opened = mutableListOf<Pair<WaveLayer,WaveSource>>()
        try {
            layers.forEach { opened.add(it to WaveSource(it.file)) }
            val frames = opened.maxOf { (layer,source) -> layer.startFrame + source.outputFrames }
            fun raw(first: Int,count: Int): FloatArray {
                val result = FloatArray(count*2)
                for ((layer,source) in opened) {
                    val start = maxOf(first,layer.startFrame)
                    val end = minOf(first+count,layer.startFrame+source.outputFrames)
                    if(end <= start) continue
                    val data = source.block(start-layer.startFrame,end-start)
                    for(i in data.indices) result[(start-first)*2+i] += data[i]*layer.gain
                }
                return result
            }
            var peak = 0f; var first = 0
            while(first < frames) {
                val count = minOf(4096,frames-first)
                raw(first,count).forEach { peak = maxOf(peak,kotlin.math.abs(it)) }
                first += count
            }
            val scale = if(peak > 0.98f) 0.98f/peak else 1f
            WavWriter.write(output,48000,frames) { offset,count -> raw(offset,count).also { for(i in it.indices) it[i] *= scale } }
        } finally { opened.forEach { runCatching { it.second.close() } } }
    }
}

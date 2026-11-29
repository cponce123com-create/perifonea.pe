package pe.perifonea.audio
import java.io.OutputStream
import kotlin.math.roundToInt

object WavWriter {
    /** Writes PCM16 stereo WAV. Caller owns the output stream. */
    fun write(output: OutputStream, sampleRate: Int, frames: Int, block: (Int, Int) -> FloatArray) {
        require(sampleRate in 8000..96000 && frames >= 0 && frames.toLong() * 4 <= Int.MAX_VALUE - 36)
        val size = frames * 4
        fun ascii(s: String) = output.write(s.toByteArray(Charsets.US_ASCII))
        fun le(value: Int, bytes: Int) { repeat(bytes) { output.write(value ushr (it * 8) and 255) } }
        ascii("RIFF"); le(36 + size, 4); ascii("WAVE"); ascii("fmt "); le(16, 4)
        le(1, 2); le(2, 2); le(sampleRate, 4); le(sampleRate * 4, 4); le(4, 2); le(16, 2)
        ascii("data"); le(size, 4)
        var offset = 0
        while (offset < frames) {
            val count = minOf(4096, frames - offset)
            val pcm = block(offset, count)
            require(pcm.size == count * 2)
            val bytes = ByteArray(pcm.size * 2)
            for (i in pcm.indices) {
                val v = if (pcm[i].isFinite()) pcm[i].coerceIn(-1f, 1f) else 0f
                val n = (v * if (v < 0) 32768 else 32767).roundToInt()
                bytes[i*2] = n.toByte(); bytes[i*2+1] = (n shr 8).toByte()
            }
            output.write(bytes)
            offset += count
        }
    }
}

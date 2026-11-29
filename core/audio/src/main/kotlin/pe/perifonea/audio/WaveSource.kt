package pe.perifonea.audio

import java.io.Closeable
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.ceil
import kotlin.math.abs

/** Bounded, seekable PCM16 RIFF/WAVE reader; mono/stereo, 8–96 kHz. */
class WaveSource(file: File, maxSeconds: Int = 120) : Closeable {
    private val input = RandomAccessFile(file, "r")
    val rate: Int
    val channels: Int
    val frames: Int
    private val dataOffset: Long
    init {
        try {
            require(maxSeconds in 1..240)
            fun tag(): String = ByteArray(4).also { input.readFully(it) }.toString(Charsets.US_ASCII)
            fun u16(): Int = input.readUnsignedByte() or (input.readUnsignedByte() shl 8)
            fun u32(): Long = u16().toLong() or (u16().toLong() shl 16)
            require(tag() == "RIFF") { "No es WAV RIFF" }
            val end = 8 + u32()
            require(end in 12..input.length() && tag() == "WAVE") { "WAV incompleto" }
            var sr = 0; var ch = 0; var format = 0; var bits = 0; var align = 0
            var offset = -1L; var size = 0L
            while (input.filePointer + 8 <= end) {
                val id = tag(); val count = u32(); val start = input.filePointer
                require(count <= end - start && start + count + (count and 1L) <= end) { "Bloque WAV inválido" }
                if (id == "fmt ") {
                    require(count >= 16)
                    format = u16(); ch = u16(); sr = u32().toInt(); u32(); align = u16(); bits = u16()
                } else if (id == "data" && offset < 0) { offset = start; size = count }
                input.seek(start + count + (count and 1L))
            }
            require(format == 1 && bits == 16 && ch in 1..2 && sr in 8000..96000 && align == ch * 2) { "Usa WAV PCM de 16 bits, mono o estéreo" }
            require(offset >= 0 && size > 0 && size % align == 0L && size / align <= sr.toLong() * maxSeconds) { "Audio vacío, inválido o superior al límite de duración" }
            rate = sr; channels = ch; frames = (size / align).toInt(); dataOffset = offset
        } catch (e: Throwable) { input.close(); throw e }
    }
    val outputFrames: Int get() = ceil(frames.toDouble() * 48000 / rate).toInt()
    /** Convert to 48kHz stereo using linear interpolation, zero outside clip. */
    fun block(first: Int, count: Int): FloatArray {
        require(first >= 0 && count in 0..65536)
        val out = FloatArray(count * 2)
        val n = minOf(count, (outputFrames - first).coerceAtLeast(0))
        if (n == 0) return out
        val ratio = rate / 48000.0
        val from = (first * ratio).toInt()
        val to = minOf(frames - 1, ((first.toLong() + n - 1) * ratio).toInt() + 1)
        val bytes = ByteArray((to - from + 1) * channels * 2)
        input.seek(dataOffset + from.toLong() * channels * 2)
        input.readFully(bytes)
        fun value(frame: Int, channel: Int): Float {
            val i = ((frame - from) * channels + minOf(channel, channels - 1)) * 2
            return ((bytes[i].toInt() and 255) or (bytes[i+1].toInt() shl 8)).toShort() / 32768f
        }
        for (i in 0 until n) {
            val p = (first.toLong() + i) * ratio
            val a = p.toInt().coerceAtMost(frames - 1); val b = minOf(a + 1, frames - 1)
            val fraction = (p - a).toFloat().coerceIn(0f, 1f)
            for (c in 0..1) { val x = value(a,c); out[i*2+c] = x + (value(b,c)-x)*fraction }
        }
        return out
    }
    /** Peak envelopes from actual samples, processed in bounded chunks. */
    fun peaks(bins: Int = 64): List<Float> {
        require(bins in 1..256)
        val peaks = FloatArray(bins)
        var first = 0
        while (first < outputFrames) {
            val n = minOf(4096, outputFrames-first); val data = block(first,n)
            for(i in 0 until n) {
                val bin = ((first.toLong()+i)*bins/outputFrames).toInt().coerceAtMost(bins-1)
                peaks[bin] = maxOf(peaks[bin],abs(data[i*2]),abs(data[i*2+1]))
            }
            first += n
        }
        return peaks.toList()
    }
    override fun close() = input.close()
}

package pe.perifonea.model

enum class TrackKind { VOICE, MUSIC, EFFECT }
data class Clip(val id: String, val assetId: String, val startFrame: Long, val sourceOffset: Long, val frameCount: Long, val gain: Float = 1f) {
    init {
        require(id.isNotBlank() && assetId.isNotBlank())
        require(startFrame >= 0 && sourceOffset >= 0 && frameCount > 0)
        require(startFrame <= Long.MAX_VALUE - frameCount && sourceOffset <= Long.MAX_VALUE - frameCount)
        require(gain.isFinite() && gain in 0f..4f)
    }
    val endFrame: Long get() = startFrame + frameCount
}
data class Track(val id: String, val kind: TrackKind, val clips: List<Clip> = emptyList(), val gain: Float = 1f, val muted: Boolean = false) {
    init { require(gain.isFinite() && gain in 0f..4f) }
}
data class Project(val id: String, val title: String, val script: String = "", val durationSeconds: Int = 30, val sampleRate: Int = 48000, val tracks: List<Track> = emptyList()) {
    init { require(id.isNotBlank() && title.isNotBlank()); require(durationSeconds in 1..600); require(sampleRate in 8000..96000) }
    val targetFrames: Long get() = durationSeconds.toLong() * sampleRate
}

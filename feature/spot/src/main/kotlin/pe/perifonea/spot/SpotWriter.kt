package pe.perifonea.spot
data class SpotBrief(val business: String, val offer: String, val seconds: Int)
object SpotWriter {
    /** Deterministic offline draft, not an AI model. Duration is a target, not guaranteed. */
    fun draft(brief: SpotBrief): String {
        val name = brief.business.trim()
        val offer = brief.offer.trim()
        require(name.isNotEmpty() && offer.isNotEmpty() && brief.seconds in listOf(15,30,45,60))
        val opening = if (brief.seconds <= 15) "¡Atención!" else "¡Atención! Tenemos algo especial para ti."
        val extra = if (brief.seconds >= 45) " Ven a conocernos y descubre lo que tenemos para ofrecerte." else ""
        val closing = if (brief.seconds == 60) " ¡Te esperamos! Comparte esta noticia con tus amigos." else ""
        return "${opening} En ${name}, ${offer.removeSuffix(".")}.${extra} ¡No dejes pasar esta oportunidad!${closing} ¡${name}, haz que tu día sea especial!"
    }
}

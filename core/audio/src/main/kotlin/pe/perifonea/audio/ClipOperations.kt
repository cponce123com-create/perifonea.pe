package pe.perifonea.audio

/** Non-destructive edits. Trim fractions refer to the original source. */
object ClipOperations {
    fun split(edit:TrackEdit, sourceSeconds:Float, fraction:Float=.5f):Pair<TrackEdit,TrackEdit> {
        require(sourceSeconds.isFinite() && sourceSeconds>0f && fraction in 0.01f..0.99f)
        val point=edit.trimStart+(edit.trimEnd-edit.trimStart)*fraction
        val offset=edit.offsetSeconds+(point-edit.trimStart)*sourceSeconds
        require(point-edit.trimStart>=.01f && edit.trimEnd-point>=.01f && offset<=120f){"El clip es demasiado corto o supera el límite temporal"}
        val left=edit.copy(trimEnd=point,fadeOut=0f)
        val right=edit.copy(trimStart=point,offsetSeconds=offset,fadeIn=0f)
        return left to right
    }
    fun splitAt(edit:TrackEdit,sourceSeconds:Float,cursor:Float):Pair<TrackEdit,TrackEdit> =
        split(edit,sourceSeconds,TimelinePrecision.fractionAt(edit,sourceSeconds,cursor))
    fun move(edit:TrackEdit,deltaSeconds:Float):TrackEdit {
        require(deltaSeconds.isFinite())
        return edit.copy(offsetSeconds=(edit.offsetSeconds+deltaSeconds).coerceIn(0f,120f))
    }
}

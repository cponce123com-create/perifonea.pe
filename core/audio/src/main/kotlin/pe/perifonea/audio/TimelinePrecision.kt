package pe.perifonea.audio

import kotlin.math.round

/** Timeline positions are seconds; snapping is optional and bounded. */
object TimelinePrecision {
    fun snap(seconds:Float,grid:Float):Float {
        require(seconds.isFinite() && grid.isFinite() && grid>=0f)
        return (if(grid==0f)seconds else round(seconds/grid)*grid).coerceIn(0f,120f)
    }
    fun fractionAt(edit:TrackEdit,sourceSeconds:Float,cursor:Float):Float {
        require(sourceSeconds.isFinite() && sourceSeconds>0f && cursor.isFinite())
        val length=(edit.trimEnd-edit.trimStart)*sourceSeconds
        require(cursor>edit.offsetSeconds && cursor<edit.offsetSeconds+length){"Coloca el cursor dentro del clip"}
        return (cursor-edit.offsetSeconds)/length
    }
    fun end(edit:TrackEdit,sourceSeconds:Float):Float {
        require(sourceSeconds.isFinite() && sourceSeconds>0f)
        return edit.offsetSeconds+(edit.trimEnd-edit.trimStart)*sourceSeconds
    }
}

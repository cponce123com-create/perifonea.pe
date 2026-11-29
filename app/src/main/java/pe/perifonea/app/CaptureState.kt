package pe.perifonea.app
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

data class CaptureMeter(val seconds:Float=0f,val peak:Float=0f,val clipped:Long=0)
class CaptureState{
    val running=AtomicBoolean(false)
    val paused=AtomicBoolean(false)
    val meter=AtomicReference(CaptureMeter())
    fun begin(){paused.set(false);meter.set(CaptureMeter());running.set(true)}
    fun stop(){running.set(false);paused.set(false)}
}

package pe.perifonea.app

/** Process-wide admission gate for our own playback and recording. Android audio focus is separate. */
class AudioLeaseGate {
    private var holder: Any? = null
    @Synchronized fun acquire(token:Any):Boolean{
        if(holder!=null && holder!==token)return false
        holder=token;return true
    }
    @Synchronized fun release(token:Any){if(holder===token)holder=null}
    @Synchronized fun available(token:Any):Boolean=holder==null||holder===token
}
object AudioOwnership {
    val gate=AudioLeaseGate()
}

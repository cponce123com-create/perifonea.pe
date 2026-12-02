package pe.perifonea.app
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import java.io.File

@androidx.annotation.OptIn(UnstableApi::class)
class BroadcastService:MediaSessionService(){
    private var session:MediaSession?=null
    private val lease=Any()
    override fun onCreate(){
        super.onCreate()
        val player=ExoPlayer.Builder(this).build().apply{
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),true)
            setWakeMode(C.WAKE_MODE_LOCAL)
        }
        player.addListener(object:Player.Listener{
            private fun reconcile(){
                if(player.playWhenReady && player.playbackState!=Player.STATE_ENDED && player.playbackState!=Player.STATE_IDLE){
                    if(!AudioOwnership.gate.acquire(lease))player.pause()
                }else AudioOwnership.gate.release(lease)
            }
            override fun onPlayWhenReadyChanged(playWhenReady:Boolean,reason:Int){reconcile()}
            override fun onPlaybackStateChanged(playbackState:Int){reconcile()}
            override fun onPlayerError(error:androidx.media3.common.PlaybackException){AudioOwnership.gate.release(lease)}
        })
        val intent=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        session=MediaSession.Builder(this,player).setSessionActivity(intent).setCallback(object:MediaSession.Callback{
            override fun onPlayerCommandRequest(session:MediaSession,controller:MediaSession.ControllerInfo,playerCommand:Int):Int{
                if(playerCommand==Player.COMMAND_PLAY_PAUSE && !player.playWhenReady && !AudioOwnership.gate.available(lease))return SessionError.ERROR_INVALID_STATE
                return SessionResult.RESULT_SUCCESS
            }
            override fun onAddMediaItems(mediaSession:MediaSession,controller:MediaSession.ControllerInfo,mediaItems:MutableList<MediaItem>):ListenableFuture<MutableList<MediaItem>>{
                return try{
                    val resolved=resolveQueue(controller.packageName,packageName,filesDir,mediaItems)
                    Futures.immediateFuture(resolved)
                }catch(e:Exception){Futures.immediateFailedFuture(e)}
            }
        }).build()
    }
    override fun onGetSession(controllerInfo:MediaSession.ControllerInfo):MediaSession?=session
    override fun onDestroy(){session?.let{it.player.release();it.release()};session=null;AudioOwnership.gate.release(lease);super.onDestroy()}
}

internal fun resolveQueue(caller:String,owner:String,filesDir:File,mediaItems:List<MediaItem>):MutableList<MediaItem>{
    require(caller==owner){"Control externo de cola no permitido"}
    return mediaItems.map{item->
        val uri=item.localConfiguration?.uri?:item.requestMetadata.mediaUri?:error("Sin audio")
        require(uri.scheme=="content" || uri.scheme=="file" && File(requireNotNull(uri.path)).canonicalPath.startsWith(File(filesDir,"broadcast_gaps").canonicalPath+File.separator)){"Origen no autorizado"}
        item.buildUpon().setUri(uri).build()
    }.toMutableList()
}

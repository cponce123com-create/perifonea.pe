package pe.perifonea.app
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

private data class Announcement(val uri:String,val title:String)
@Composable fun BroadcastScreen(){
    val context=LocalContext.current
    val prefs=remember{context.getSharedPreferences("broadcast_v1",0)}
    val player=remember{ExoPlayer.Builder(context).build().apply{setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),true)}}
    var queue by remember{mutableStateOf(runCatching{val a=JSONArray(prefs.getString("queue","[]")?:"[]");(0 until a.length()).map{val o=a.getJSONObject(it);Announcement(o.getString("uri"),o.getString("title"))}}.getOrDefault(emptyList()))}
    var gap by rememberSaveable{mutableFloatStateOf(prefs.getFloat("gap",5f))}
    var volume by rememberSaveable{mutableFloatStateOf(.8f)}
    var repeat by rememberSaveable{mutableStateOf(true)}
    var active by remember{mutableStateOf(false)}
    var waiting by remember{mutableStateOf(false)}
    var index by remember{mutableIntStateOf(0)}
    var countdown by remember{mutableIntStateOf(0)}
    var message by remember{mutableStateOf("")}
    fun persist(next:List<Announcement>){val rows=JSONArray();next.forEach{rows.put(JSONObject().put("uri",it.uri).put("title",it.title))};prefs.edit().putString("queue",rows.toString()).apply();queue=next}
    fun stop(){active=false;waiting=false;countdown=0;player.stop()}
    fun play(i:Int){
        if(i !in queue.indices){stop();return}
        index=i;waiting=false;player.setMediaItem(MediaItem.fromUri(Uri.parse(queue[i].uri)));player.prepare();player.play()
    }
    DisposableEffect(player){
        val listener=object:Player.Listener{
            override fun onPlaybackStateChanged(state:Int){if(state==Player.STATE_ENDED&&active)waiting=true}
            override fun onPlayerError(error:PlaybackException){message="No se pudo reproducir: "+(error.message?:"audio");stop()}
        }
        player.addListener(listener)
        val activity=context as? ComponentActivity
        val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_STOP)stop()}
        activity?.lifecycle?.addObserver(observer)
        onDispose{activity?.lifecycle?.removeObserver(observer);player.removeListener(listener);player.release()}
    }
    LaunchedEffect(waiting,active){
        if(waiting&&active){
            val next=index+1
            if(next>=queue.size&&!repeat){stop();message="Lista completada";return@LaunchedEffect}
            countdown=gap.toInt()
            while(countdown>0&&active){delay(1000);countdown--}
            if(active)play(if(next>=queue.size)0 else next)
        }
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
        if(!active){
            val added=uris.take((50-queue.size).coerceAtLeast(0)).mapNotNull{uri->
                runCatching{
                    context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    val name=context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0)else null}?: "Anuncio"
                    Announcement(uri.toString(),name)
                }.onFailure{message="No se pudo conservar acceso a un archivo"}.getOrNull()
            }
            persist(queue+added)
        }
    }
    Text("Modo perifoneo",style=MaterialTheme.typography.headlineSmall)
    Text("Lista de anuncios locales · reproducción mientras la pantalla esté activa")
    Button(enabled=!active&&queue.size<50,onClick={picker.launch(arrayOf("audio/*"))},modifier=Modifier.fillMaxWidth()){Text("Agregar anuncios")}
    Text("Intervalo: ${gap.toInt()} segundos")
    Slider(gap,{gap=it;prefs.edit().putFloat("gap",it).apply()},enabled=!active,valueRange=0f..60f,steps=59)
    Text("Volumen ${(volume*100).toInt()}%")
    Slider(volume,{volume=it;player.volume=it})
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        FilterChip(selected=repeat,onClick={repeat=!repeat},enabled=!active,label={Text("Repetir lista")})
        Button(enabled=queue.isNotEmpty(),onClick={if(active)stop()else{active=true;player.volume=volume;play(0)}}){Text(if(active)"Detener" else "Iniciar")}
    }
    if(active)Text(if(waiting)"Próximo anuncio en $countdown s" else "Reproduciendo: "+queue.getOrNull(index)?.title.orEmpty())
    queue.forEachIndexed{i,item->
        Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
            Text("${i+1}. ${item.title}")
            Row{
                TextButton(enabled=!active&&i>0,onClick={val next=queue.toMutableList();val x=next.removeAt(i);next.add(i-1,x);persist(next)}){Text("Subir")}
                TextButton(enabled=!active&&i<queue.lastIndex,onClick={val next=queue.toMutableList();val x=next.removeAt(i);next.add(i+1,x);persist(next)}){Text("Bajar")}
                TextButton(enabled=!active,onClick={persist(queue.filterIndexed{j,_->j!=i})}){Text("Quitar")}
            }
        }}
    }
    if(message.isNotBlank())Text(message)
}

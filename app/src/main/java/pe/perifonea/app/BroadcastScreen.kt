package pe.perifonea.app
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import pe.perifonea.audio.WavWriter
import java.io.File

private data class Announcement(val uri:String,val title:String)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable fun BroadcastScreen(){
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val prefs=remember{context.getSharedPreferences("broadcast_v1",0)}
    val queueStore=remember{AtomicTextStore(context,"broadcast_v1","queue")}
    val loaded=remember{runCatching{val a=JSONArray(queueStore.read("[]")?:"[]");(0 until a.length()).map{val o=a.getJSONObject(it);Announcement(o.getString("uri"),o.getString("title"))}}}
    var queue by remember{mutableStateOf(loaded.getOrDefault(emptyList()))}
    var gap by rememberSaveable{mutableFloatStateOf(prefs.getFloat("gap",5f).coerceIn(0f,60f))}
    var volume by rememberSaveable{mutableFloatStateOf(.8f)}
    var repeat by rememberSaveable{mutableStateOf(prefs.getBoolean("repeat",true))}
    var rounds by rememberSaveable{mutableIntStateOf(prefs.getInt("rounds",1).coerceIn(1,10))}
    var controller by remember{mutableStateOf<MediaController?>(null)}
    var active by remember{mutableStateOf(false)}
    var playing by remember{mutableStateOf(false)}
    var current by remember{mutableStateOf("")}
    var progress by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var message by remember{mutableStateOf("")}
    fun persist(next:List<Announcement>){if(loaded.isFailure)return;val rows=JSONArray();next.forEach{rows.put(JSONObject().put("uri",it.uri).put("title",it.title))};if(queueStore.write(rows.toString()))queue=next else message="No se pudo guardar la lista"}
    fun refresh(p:Player){
        active=p.mediaItemCount>0 && p.playbackState!=Player.STATE_ENDED && p.playbackState!=Player.STATE_IDLE
        playing=p.isPlaying;current=p.mediaMetadata.title?.toString().orEmpty()
    }
    DisposableEffect(context){
        val token=SessionToken(context,ComponentName(context,BroadcastService::class.java))
        val future=MediaController.Builder(context,token).buildAsync()
        var disposed=false
        val listener=object:Player.Listener{
            override fun onEvents(player:Player,events:Player.Events){refresh(player)}
            override fun onPlayerError(error:PlaybackException){message="Error de reproducción: "+(error.message?:"audio")}
        }
        future.addListener({
            if(!disposed)runCatching{future.get()}.onSuccess{p->controller=p;p.addListener(listener);refresh(p);volume=p.volume}.onFailure{message="No se pudo conectar al servicio"}
        },ContextCompat.getMainExecutor(context))
        onDispose{disposed=true;controller?.removeListener(listener);MediaController.releaseFuture(future)}
    }
    LaunchedEffect(controller){
        while(true){
            val p=controller
            if(p!=null && p.duration>=0 && p.currentMediaItem?.mediaId?.startsWith("gap:")==true){progress="Próximo anuncio en "+((p.duration-p.currentPosition).coerceAtLeast(0)/1000+1)+" s"}else progress=""
            delay(500)
        }
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
        if(!active && !busy && loaded.isSuccess){
            val existing=queue.map{it.uri}.toSet()
            val added=uris.distinct().filter{it.toString() !in existing}.take((50-queue.size).coerceAtLeast(0)).mapNotNull{uri->runCatching{
                context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val name=context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0)else null}?:"Anuncio"
                Announcement(uri.toString(),name)
            }.onFailure{message="No se pudo conservar acceso a un archivo"}.getOrNull()}
            persist(queue+added)
        }
    }
    fun start(){
        val p=controller?:return
        if(busy||queue.isEmpty())return
        val snapshot=queue;val seconds=gap.toInt();val repeatQueue=repeat;val cycles=if(repeatQueue)1 else rounds
        busy=true
        scope.launch{
            try{
                val silence=if(seconds==0)null else withContext(Dispatchers.IO){
                    val dir=File(context.filesDir,"broadcast_gaps").apply{mkdirs()}
                    val f=File(dir,"gap_$seconds.wav")
                    if(!f.isFile){
                        val tmp=File.createTempFile("gap",".wav",dir)
                        try{tmp.outputStream().buffered().use{out->WavWriter.write(out,8000,seconds*8000){_,n->FloatArray(n*2)}};check(tmp.renameTo(f))}finally{tmp.delete()}
                    }
                    Uri.fromFile(f)
                }
                fun item(id:String,title:String,uri:Uri)=MediaItem.Builder().setMediaId(id).setUri(uri)
                    .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist("Perifonea.pe").build()).build()
                val items=buildList{
                    kotlin.repeat(cycles){cycle->
                        snapshot.forEachIndexed{i,a->
                            add(item("spot:$cycle:$i",a.title,Uri.parse(a.uri)))
                            if(silence!=null && (repeatQueue||cycle<cycles-1||i<snapshot.lastIndex))add(item("gap:$cycle:$i","Intervalo",silence))
                        }
                    }
                }
                p.setMediaItems(items);p.repeatMode=if(repeatQueue)Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
                p.volume=volume;p.prepare();p.play();message="Perifoneo iniciado"
            }catch(e:kotlinx.coroutines.CancellationException){throw e}catch(e:Exception){message=e.localizedMessage?:"No se pudo iniciar"}
            finally{busy=false}
        }
    }
    var notificationDenied by rememberSaveable{mutableStateOf(false)}
    val notifications=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        notificationDenied=!granted
        start()
    }
    fun requestStart(){
        if(android.os.Build.VERSION.SDK_INT>=33 && ContextCompat.checkSelfPermission(context,android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            notifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }else{notificationDenied=false;start()}
    }
    val editable=!active&&!busy&&loaded.isSuccess
    Text("Modo perifoneo",style=MaterialTheme.typography.headlineSmall)
    Text("Reproducción en segundo plano con controles multimedia del sistema.")
    if(loaded.isFailure)Text("Lista dañada; edición deshabilitada.")
    Button(enabled=editable&&queue.size<50,onClick={picker.launch(arrayOf("audio/*"))},modifier=Modifier.fillMaxWidth()){Text("Agregar anuncios")}
    Text("Intervalo: ${gap.toInt()} segundos")
    Slider(gap,{gap=it;prefs.edit().putFloat("gap",it).apply()},enabled=editable,valueRange=0f..60f,steps=59)
    Text("Volumen ${(volume*100).toInt()}%")
    Slider(volume,{volume=it;controller?.volume=it})
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        FilterChip(selected=repeat,onClick={repeat=!repeat;prefs.edit().putBoolean("repeat",repeat).apply()},enabled=editable,label={Text("Repetir")})
        Button(enabled=controller!=null&&!busy&&(active||queue.isNotEmpty()),onClick={if(active){if(playing)controller?.pause()else controller?.play()}else requestStart()}){Text(if(active){if(playing)"Pausar"else "Continuar"}else "Iniciar")}
        OutlinedButton(enabled=controller!=null&&active,onClick={controller?.stop();controller?.clearMediaItems()}){Text("Detener")}
    }
    if(!repeat){Text("Repeticiones programadas: $rounds");Slider(rounds.toFloat(),{rounds=it.toInt().coerceIn(1,10);prefs.edit().putInt("rounds",rounds).apply()},enabled=editable,valueRange=1f..10f,steps=8)}
    if(active){Text(if(progress.isNotBlank())progress else current);Text(if(playing)"En reproducción" else "En pausa o preparando")}
    queue.forEachIndexed{i,a->Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
        Text("${i+1}. ${a.title}")
        Row{
            TextButton(enabled=editable&&i>0,onClick={val next=queue.toMutableList();val x=next.removeAt(i);next.add(i-1,x);persist(next)}){Text("Subir")}
            TextButton(enabled=editable&&i<queue.lastIndex,onClick={val next=queue.toMutableList();val x=next.removeAt(i);next.add(i+1,x);persist(next)}){Text("Bajar")}
            TextButton(enabled=editable,onClick={persist(queue.filterIndexed{j,_->j!=i})}){Text("Quitar")}
        }
    }}}
    if(notificationDenied)Text("El perifoneo continuará. Si la notificación no muestra los controles, puedes pausar o detener desde aquí.")
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(message.isNotBlank())Text(message)
}

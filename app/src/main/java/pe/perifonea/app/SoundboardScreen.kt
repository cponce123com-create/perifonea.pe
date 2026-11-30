package pe.perifonea.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import pe.perifonea.audio.OriginalSound
import pe.perifonea.audio.WaveSource
import org.json.JSONArray

@Composable fun SoundboardScreen(){
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    val library=remember{AudioLibrary(context)}
    val stores=remember{List(3){AtomicTextStore(context,"pads_v2","bank_$it")}}
    val attributes=remember{AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()}
    val manager=remember{context.getSystemService(Context.AUDIO_SERVICE) as AudioManager}
    val pool=remember{SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attributes).build()}
    val ids=remember{mutableStateMapOf<Int,Int>()};val loaded=remember{mutableStateMapOf<Int,Boolean>()};val streams=remember{mutableListOf<Int>()}
    var bank by remember{mutableIntStateOf(0)}
    var volume by remember{mutableFloatStateOf(.65f)}
    var loop by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("Preparando efectos…")}
    var choosing by remember{mutableStateOf<Int?>(null)}
    var busy by remember{mutableStateOf(false)}
    var focus by remember{mutableStateOf<AudioFocusRequest?>(null)}
    var catalog by remember{mutableStateOf<List<LibraryItem>>(emptyList())}
    var assignments by remember{mutableStateOf<List<String>>(emptyList())}
    fun defaults(b:Int)=List(8){i->OriginalSound.entries.getOrNull(b*8+i)?.let{"fx_"+it.name}.orEmpty()}
    fun readBank(b:Int):List<String>{
        return runCatching{val raw=stores[b].read()?:return defaults(b);val a=JSONArray(raw);require(a.length()==8);List(8){a.getString(it)}}.getOrDefault(defaults(b))
    }
    fun stopAll(){
        streams.forEach{pool.stop(it)};streams.clear()
        focus?.let{manager.abandonAudioFocusRequest(it)};focus=null
    }
    fun requestFocus():Boolean{
        if(focus!=null)return true
        val request=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(attributes).setOnAudioFocusChangeListener{f->if(f<0)stopAll()}.build()
        if(manager.requestAudioFocus(request)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED)return false
        focus=request;return true
    }
    fun save(next:List<String>){val a=JSONArray();next.forEach{a.put(it)};if(stores[bank].write(a.toString()))assignments=next else notice="No se pudo guardar el banco"}
    DisposableEffect(pool){
        pool.setOnLoadCompleteListener{_,sample,status->loaded[sample]=status==0;if(status!=0)notice="Un sonido no pudo cargarse"}
        val activity=context as? ComponentActivity
        val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_STOP)stopAll()}
        activity?.lifecycle?.addObserver(observer)
        onDispose{activity?.lifecycle?.removeObserver(observer);pool.setOnLoadCompleteListener(null);stopAll();pool.release()}
    }
    LaunchedEffect(bank){
        catalog=withContext(Dispatchers.IO){library.list()}
        assignments=withContext(Dispatchers.IO){readBank(bank)}
    }
    LaunchedEffect(assignments){
        stopAll();ids.values.toList().forEach{pool.unload(it)};ids.clear();loaded.clear()
        if(assignments.size!=8)return@LaunchedEffect
        busy=true
        try{
            val paths=withContext(Dispatchers.IO){
                assignments.mapIndexedNotNull{i,id->
                    val item=catalog.firstOrNull{it.id==id}?:return@mapIndexedNotNull null
                    val file=library.materialize(item)
                    // SoundPool has an approximately 1MB decoded-sample limit. At 48kHz stereo, 4s is safe.
                    if(WaveSource(file).use{it.outputFrames>192000})null else i to file.absolutePath
                }
            }
            paths.forEach{(i,path)->ids[i]=pool.load(path,1)}
            notice="Toca para reproducir. Edita cualquier pad para cambiar el sonido."
        }catch(e:CancellationException){throw e}catch(e:Exception){notice=e.localizedMessage?:"Error al preparar banco"}
        finally{busy=false}
    }
    Text("Cartuchera PRO",style=MaterialTheme.typography.headlineSmall)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){(0..2).forEach{i->FilterChip(selected=bank==i,onClick={bank=i},enabled=!busy,label={Text("Banco ${i+1}")})}}
    Text("8 pads por banco · sonidos de hasta 4 segundos · 3 bancos")
    Text("Volumen ${(volume*100).toInt()}%")
    Slider(volume,{volume=it;streams.forEach{stream->pool.setVolume(stream,it,it)}})
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        FilterChip(selected=loop,onClick={loop=!loop},label={Text("Bucle")})
        OutlinedButton(onClick={stopAll();notice="Detenido"}){Text("Detener todo")}
    }
    (0..7).chunked(2).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        row.forEach{i->
            val item=catalog.firstOrNull{it.id==assignments.getOrNull(i)}
            val sample=ids[i]
            Card(Modifier.weight(1f)){Column(Modifier.padding(6.dp)){
                Button(enabled=!busy&&sample!=null&&loaded[sample]==true,onClick={
                    if(!requestFocus()){notice="No se obtuvo foco de audio";return@Button}
                    if(streams.size>=8)pool.stop(streams.removeAt(0))
                    val stream=pool.play(requireNotNull(sample),volume,volume,1,if(loop)-1 else 0,1f)
                    if(stream!=0){streams.add(stream);notice="Reproduciendo "+item?.title.orEmpty()}else notice="No se pudo reproducir"
                },modifier=Modifier.fillMaxWidth().height(64.dp)){Text(item?.title?:"Pad ${i+1}")}
                TextButton(enabled=!busy&&assignments.size==8,onClick={choosing=i}){Text("Asignar")}
            }}
        }
    }}
    choosing?.let{i->
        AlertDialog(onDismissRequest={choosing=null},title={Text("Asignar pad ${i+1}")},text={Column{
            Text("Elige un efecto corto de tu fonoteca.")
            val scroll=androidx.compose.foundation.rememberScrollState()
            Column(Modifier.heightIn(max=280.dp).then(Modifier.verticalScroll(scroll))){
                catalog.filter{it.category=="Efectos"}.forEach{item->TextButton(onClick={
                    choosing=null;busy=true;scope.launch{
                        try{val valid=withContext(Dispatchers.IO){WaveSource(library.materialize(item)).use{it.outputFrames<=192000}}
                            if(valid){val next=assignments.toMutableList();next[i]=item.id;save(next)}else notice="El efecto supera 4 segundos"
                        }catch(e:CancellationException){throw e}catch(e:Exception){notice=e.localizedMessage?:"Error de asignación"}finally{busy=false}
                    }
                }){Text(item.title)}}
            }
        }},confirmButton={TextButton(onClick={val next=assignments.toMutableList();if(i in next.indices){next[i]="";save(next)};choosing=null}){Text("Vaciar pad")}},dismissButton={TextButton(onClick={choosing=null}){Text("Cerrar")}})
    }
    Text(notice)
}

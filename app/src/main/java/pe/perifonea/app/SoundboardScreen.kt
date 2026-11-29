package pe.perifonea.app
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import pe.perifonea.audio.OriginalSound
import pe.perifonea.audio.OriginalSounds

@Composable fun SoundboardScreen(){
    val context=LocalContext.current
    val activity=context as? ComponentActivity
    val pool=remember{SoundPool.Builder().setMaxStreams(6).setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()).build()}
    val ids=remember{mutableStateMapOf<OriginalSound,Int>()}
    val loaded=remember{mutableStateMapOf<Int,Boolean>()}
    val streams=remember{mutableListOf<Int>()}
    var volume by remember{mutableFloatStateOf(.65f)}
    var notice by remember{mutableStateOf("Preparando efectos…")}
    var loop by remember{mutableStateOf(false)}
    fun stopAll(){streams.forEach{pool.stop(it)};streams.clear()}
    DisposableEffect(pool){
        pool.setOnLoadCompleteListener{_,sample,status->loaded[sample]=status==0;if(status!=0)notice="Un sonido no pudo cargarse"}
        val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_STOP)stopAll()}
        activity?.lifecycle?.addObserver(observer)
        onDispose{activity?.lifecycle?.removeObserver(observer);pool.setOnLoadCompleteListener(null);stopAll();pool.release()}
    }
    LaunchedEffect(pool){
        try{
            val paths=withContext(Dispatchers.IO){
                val dir=File(context.cacheDir,"original_pads_v1").apply{mkdirs()}
                OriginalSound.entries.associateWith{kind->
                    val f=File(dir,kind.name+".wav")
                    val tmp=File.createTempFile("pad",".wav",dir)
                    try{tmp.outputStream().buffered().use{OriginalSounds.render(kind,it)};tmp.copyTo(f,overwrite=true);f.absolutePath}finally{tmp.delete()}
                }
            }
            paths.forEach{(kind,path)->ids[kind]=pool.load(path,1)}
            notice="Toca un pad para reproducir. Puedes combinar sonidos."
        }catch(e:kotlinx.coroutines.CancellationException){throw e}
        catch(e:Exception){notice=e.localizedMessage?:"Error al cargar sonidos"}
    }
    Text("Cartuchera radial",style=MaterialTheme.typography.headlineSmall)
    Text("Seis efectos originales · reproducción simultánea · sin internet")
    Text("Volumen ${(volume*100).toInt()}% (nuevas reproducciones)")
    Slider(value=volume,onValueChange={volume=it},valueRange=0f..1f)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        FilterChip(selected=loop,onClick={loop=!loop},label={Text("Bucle")})
        OutlinedButton(onClick={stopAll();notice="Reproducción detenida"}){Text("Detener todo")}
    }
    OriginalSound.entries.chunked(2).forEach{row->
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            row.forEach{kind->
                val sample=ids[kind]
                Button(enabled=sample!=null && loaded[sample]==true,onClick={
                    val stream=pool.play(requireNotNull(sample),volume,volume,1,if(loop)-1 else 0,1f)
                    if(stream!=0){if(streams.size>=6)pool.stop(streams.removeAt(0));streams.add(stream);notice="Reproduciendo "+kind.label}
                    else notice="No se pudo iniciar el sonido"
                },modifier=Modifier.weight(1f).height(76.dp)){Text(kind.label)}
            }
        }
    }
    Text(notice)
}

package pe.perifonea.app
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import pe.perifonea.audio.*
import java.io.File
import java.util.Locale

@Composable fun ToolsScreen(){
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var source by rememberSaveable{mutableStateOf<String?>(null)}
    var metrics by remember{mutableStateOf<AudioMetrics?>(null)}
    var preset by rememberSaveable{mutableStateOf(MasterPreset.ORIGINAL.name)}
    var trim by rememberSaveable{mutableStateOf(false)}
    var busy by remember{mutableStateOf(false)}
    var message by remember{mutableStateOf("")}
    fun task(action:suspend()->Unit){if(busy)return;busy=true;scope.launch{try{action()}catch(e:CancellationException){throw e}catch(e:Exception){message=e.localizedMessage?:"Error de audio"}finally{busy=false}}}
    val importer=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)task{
            val result=withContext(Dispatchers.IO){
                val f=File.createTempFile("tool_input",".wav",context.cacheDir)
                try{AudioImport.convert(context,uri,f);f to AudioTools.metrics(f)}catch(e:Exception){f.delete();throw e}
            }
            source?.let{File(it).delete()};source=result.first.absolutePath;metrics=result.second;message="Audio listo"
        }
    }
    fun export(uri:Uri,aac:Boolean){
        task{
            val path=requireNotNull(source)
            val style=MasterPreset.valueOf(preset);val remove=trim
            withContext(Dispatchers.IO){
                val wav=File.createTempFile("tool_output",".wav",context.cacheDir)
                val encoded=if(aac)File.createTempFile("tool_output",".m4a",context.cacheDir)else wav
                try{
                    wav.outputStream().buffered().use{AudioTools.convert(File(path),it,style,remove)}
                    if(aac)AacExport.encode(wav,encoded)
                    requireNotNull(context.contentResolver.openOutputStream(uri,"wt")).use{out->encoded.inputStream().use{it.copyTo(out)}}
                }finally{wav.delete();encoded.delete()}
            }
            message=if(aac)"M4A guardado"else "WAV guardado"
        }
    }
    val wavPicker=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/wav")){uri->if(uri!=null)export(uri,false)}
    val aacPicker=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/mp4")){uri->if(uri!=null)export(uri,true)}
    LaunchedEffect(source){val path=source;if(path!=null && metrics==null&&!busy)task{metrics=withContext(Dispatchers.IO){AudioTools.metrics(File(path))}}}
    Text("Herramientas de audio",style=MaterialTheme.typography.headlineSmall)
    Text("Conversor, extractor de video local, recorte de silencios y normalización por perfil.")
    Button(enabled=!busy,onClick={importer.launch(arrayOf("audio/*","video/*","application/octet-stream"))},modifier=Modifier.fillMaxWidth()){Text("Seleccionar archivo")}
    metrics?.let{m->Text(String.format(Locale.US,"%.2f s · pico %.2f dBFS · RMS %.2f dBFS",m.frames/48000.0,m.peakDb,m.rmsDb));Text("Muestras saturadas: "+m.clippedSamples)}
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        MasterPreset.entries.forEach{p->FilterChip(selected=preset==p.name,onClick={preset=p.name},enabled=!busy,label={Text(p.label)})}
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("Recortar silencio inicial/final");Switch(checked=trim,onCheckedChange={trim=it},enabled=!busy)}
    Button(enabled=!busy&&metrics!=null,onClick={wavPicker.launch("Perifonea-convertido.wav")},modifier=Modifier.fillMaxWidth()){Text("Guardar WAV")}
    Button(enabled=!busy&&metrics!=null,onClick={aacPicker.launch("Perifonea-convertido.m4a")},modifier=Modifier.fillMaxWidth()){Text("Guardar M4A")}
    OutlinedButton(enabled=!busy&&source!=null,onClick={source?.let{File(it).delete()};source=null;metrics=null;message=""}){Text("Limpiar archivo")}
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(message.isNotBlank())Text(message)
}

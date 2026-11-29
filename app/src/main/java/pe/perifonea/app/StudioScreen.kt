package pe.perifonea.app

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pe.perifonea.model.Project
import pe.perifonea.audio.TrackEdit
import pe.perifonea.audio.OriginalSound
import android.speech.tts.Voice
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun StudioScreen(project: Project) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val files = remember(project.id) { StudioFiles(context.applicationContext,project.id) }
    val scope = rememberCoroutineScope()
    val running = remember { AtomicBoolean(false) }
    var slots by remember { mutableStateOf<Map<StudioSlot,SlotInfo>>(emptyMap()) }
    var busy by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var voices by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var voiceStatus by remember { mutableStateOf("Buscando voces offline…") }
    var selectedVoice by rememberSaveable { mutableStateOf("") }
    var speechRate by rememberSaveable { mutableFloatStateOf(1f) }
    var speechPitch by rememberSaveable { mutableFloatStateOf(1f) }
    var tts by remember { mutableStateOf<LocalTts?>(null) }
    DisposableEffect(context) {
        val engine=LocalTts(context){list,status->
            voices=list;voiceStatus=status
            if(list.none{it.name==selectedVoice}) selectedVoice=list.firstOrNull()?.name.orEmpty()
        }
        tts=engine
        onDispose { tts=null;engine.close() }
    }
    var pending by rememberSaveable { mutableStateOf(StudioSlot.VOICE.name) }
    val settingStore=remember(project.id) { StudioSettingsStore(context.applicationContext,project.id) }
    val loaded=remember(settingStore) { runCatching { settingStore.read() } }
    var settings by remember { mutableStateOf(loaded.getOrDefault(StudioSettings())) }
    var undo by remember { mutableStateOf<List<StudioSettings>>(emptyList()) }
    var redo by remember { mutableStateOf<List<StudioSettings>>(emptyList()) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    fun change(next: StudioSettings) {
        if(!loaded.isSuccess || settings==next) return
        undo=(undo+settings).takeLast(40); redo=emptyList(); settings=next
    }
    fun edit(slot: StudioSlot,t: TrackEdit) = change(settings.copy(tracks=settings.tracks+(slot to t)))
    fun stopPlayback() { val p = player; player = null; playing = false; runCatching { p?.release() } }
    fun runTask(action: suspend () -> Unit) {
        if(busy) return
        busy = true; message = ""; stopPlayback()
        scope.launch {
            try { action() } catch(e: CancellationException) { throw e }
            catch(e: Exception) { message = e.localizedMessage ?: "Error de audio" }
            finally { busy = false; recording = false; running.set(false) }
        }
    }
    fun saveSettings() {
        val snapshot=settings
        runTask { message=if(withContext(Dispatchers.IO){settingStore.write(snapshot)}) "Ajustes guardados" else "No se pudieron guardar los ajustes" }
    }
    fun startRecord() {
        if(busy) return
        recording = true; running.set(true)
        runTask {
            withContext(Dispatchers.IO) { files.record(running) }
            slots = withContext(Dispatchers.IO) { files.inspect() }
            message = "Locución guardada"
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if(granted) startRecord() else message = "Permite el micrófono para grabar."
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri != null) runTask {
            val slot = StudioSlot.valueOf(pending)
            withContext(Dispatchers.IO) { files.import(slot,uri) }
            slots = withContext(Dispatchers.IO) { files.inspect() }
            message = "Audio importado"
        }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/wav")) { uri ->
        if(uri != null) runTask {
            val snapshot = settings
            withContext(Dispatchers.IO) { files.export(snapshot,project.durationSeconds,uri) }
            message = "WAV exportado"
        }
    }
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _,event ->
            if(event == Lifecycle.Event.ON_STOP) { running.set(false); stopPlayback() }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer); running.set(false); stopPlayback() }
    }
    LaunchedEffect(files) {
        runTask { slots = withContext(Dispatchers.IO) { files.inspect() } }
    }
    Text("Estudio de audio",style=MaterialTheme.typography.headlineSmall)
    Text(project.title,style=MaterialTheme.typography.titleLarge)
    Text("Objetivo: ${project.durationSeconds} s · WAV 48 kHz · 3 pistas")
    if(project.script.isNotBlank()) Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) { Text("Guion de locución",style=MaterialTheme.typography.titleMedium); Text(project.script) } }
    Button(onClick = {
        if(recording) running.set(false)
        else if(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED) startRecord()
        else permission.launch(Manifest.permission.RECORD_AUDIO)
    },enabled = !busy || recording,modifier=Modifier.fillMaxWidth()) { Text(if(recording) "Detener grabación" else "Grabar locución (reemplaza anterior)") }
    if(recording) Text("Grabando · máximo 120 s. Mantén la aplicación abierta.")
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text("Locutor offline",style=MaterialTheme.typography.titleLarge)
        Text("Voces españolas instaladas en Android. Calidad y acento dependen del motor.")
        if(voiceStatus.isNotBlank()) Text(voiceStatus)
        val selected=voices.firstOrNull{it.name==selectedVoice}
        if(selected!=null){
            Text("${selected.locale.displayName} · ${selected.name}")
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                OutlinedButton(enabled=!busy && voices.size>1,onClick={val i=voices.indexOf(selected);selectedVoice=voices[(i+voices.size-1)%voices.size].name}){Text("Anterior")}
                OutlinedButton(enabled=!busy && voices.size>1,onClick={val i=voices.indexOf(selected);selectedVoice=voices[(i+1)%voices.size].name}){Text("Siguiente")}
            }
            Parameter("Velocidad",speechRate,.65f..1.5f,!busy,String.format(Locale.US,"%.2f×",speechRate)){speechRate=it}
            Parameter("Tono",speechPitch,.75f..1.3f,!busy,String.format(Locale.US,"%.2f×",speechPitch)){speechPitch=it}
            Button(enabled=!busy && project.script.isNotBlank(),onClick={
                runTask {
                    val engine=requireNotNull(tts)
                    val temp=withContext(Dispatchers.IO){files.temporaryVoice()}
                    try{
                        engine.generate(project.script,selected,speechRate,speechPitch,temp)
                        withContext(Dispatchers.IO){files.installVoice(temp)}
                        slots=withContext(Dispatchers.IO){files.inspect()}
                        message="Locución sintetizada y guardada"
                    }finally{temp.delete()}
                }
            },modifier=Modifier.fillMaxWidth()){Text("Generar locución (reemplaza anterior)")}
        }
    } }
    Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Text("Efectos originales",style=MaterialTheme.typography.titleLarge)
        Text("Sonidos sintetizados localmente. Seleccionar uno reemplaza la pista de efectos.")
        OriginalSound.entries.forEach{kind->
            OutlinedButton(enabled=!busy,onClick={
                runTask{withContext(Dispatchers.IO){files.synthesizeEffect(kind)};slots=withContext(Dispatchers.IO){files.inspect()};message="Efecto agregado: "+kind.label}
            },modifier=Modifier.fillMaxWidth()){Text(kind.label)}
        }
    }}

    if(loaded.isFailure) Text("Ajustes dañados: edición deshabilitada para preservar los datos.",color=MaterialTheme.colorScheme.error)
    val editable = !busy && !playing && loaded.isSuccess
    Text("Línea de tiempo",style=MaterialTheme.typography.titleLarge)
    Timeline(slots,settings,project.durationSeconds)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        OutlinedButton(enabled=editable && undo.isNotEmpty(),onClick={redo=redo+settings; settings=undo.last(); undo=undo.dropLast(1)}) {Text("Deshacer")}
        OutlinedButton(enabled=editable && redo.isNotEmpty(),onClick={undo=undo+settings; settings=redo.last(); redo=redo.dropLast(1)}) {Text("Rehacer")}
    }
    Button(enabled=editable,onClick={saveSettings()},modifier=Modifier.fillMaxWidth()){Text("Guardar ajustes del estudio")}
    StudioSlot.entries.forEach { slot ->
        val info=slots[slot]
        val t=settings.tracks.getValue(slot)
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text(slot.title,style=MaterialTheme.typography.titleMedium)
            Text(if(info==null) "Sin audio" else String.format(Locale.US,"%.1f segundos · fuente original",info.seconds))
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                FilterChip(selected=t.muted,onClick={edit(slot,t.copy(muted=!t.muted))},enabled=editable,label={Text("Mute")})
                FilterChip(selected=t.solo,onClick={edit(slot,t.copy(solo=!t.solo))},enabled=editable,label={Text("Solo")})
            }
            Parameter("Volumen",t.gain,0f..1f,editable,"${(t.gain*100).toInt()}%"){edit(slot,t.copy(gain=it))}
            Parameter("Posición",t.offsetSeconds,0f..120f,editable,formatSeconds(t.offsetSeconds)){edit(slot,t.copy(offsetSeconds=it))}
            if(info!=null) {
                Parameter("Recorte inicial",t.trimStart,0f..(t.trimEnd-.01f).coerceAtLeast(.001f),editable,formatSeconds((info.seconds*t.trimStart).toFloat())){edit(slot,t.copy(trimStart=it.coerceAtMost(t.trimEnd-.01f)))}
                Parameter("Recorte final",t.trimEnd,(t.trimStart+.01f).coerceAtMost(.999f)..1f,editable,formatSeconds((info.seconds*t.trimEnd).toFloat())){edit(slot,t.copy(trimEnd=it.coerceAtLeast(t.trimStart+.01f)))}
            }
            Parameter("Fundido entrada",t.fadeIn,0f..10f,editable,formatSeconds(t.fadeIn)){edit(slot,t.copy(fadeIn=it))}
            Parameter("Fundido salida",t.fadeOut,0f..10f,editable,formatSeconds(t.fadeOut)){edit(slot,t.copy(fadeOut=it))}
            Parameter("Panorámica",t.pan,-1f..1f,editable,"${(t.pan*100).toInt()}"){edit(slot,t.copy(pan=it))}
            OutlinedButton(enabled=editable,onClick={edit(slot,TrackEdit(gain=slot.defaultGain))}){Text("Restablecer ajustes")}
            OutlinedButton(enabled=!busy,onClick={pending=slot.name; importer.launch(arrayOf("audio/*","application/octet-stream"))}){Text(if(info==null) "Importar WAV" else "Reemplazar WAV")}
        } }
    }
    Text("Procesamiento",style=MaterialTheme.typography.titleLarge)
    Option("Ducking automático",settings.ducking,editable){change(settings.copy(ducking=it))}
    Option("Mejorar voz (pasaaltos + compresión)",settings.enhance,editable){change(settings.copy(enhance=it))}
    Option("Exportar duración objetivo exacta",settings.exactDuration,editable){change(settings.copy(exactDuration=it))}
    Text("La duración exacta recorta o rellena con silencio; no acelera la voz. Guarda los ajustes antes de cerrar el proyecto.")
    Button(enabled=(!busy && slots.isNotEmpty()) || playing,onClick={
        if(playing) stopPlayback() else runTask {
            val snapshot=settings
            val f=withContext(Dispatchers.IO){ files.mix(snapshot,project.durationSeconds) }
            if(activity != null && !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return@runTask
            val p=requireNotNull(MediaPlayer.create(context,Uri.fromFile(f))) { "No se pudo reproducir la mezcla" }
            player=p
            p.setOnCompletionListener { if(player===p) stopPlayback() }
            p.setOnErrorListener { _,_,_ -> stopPlayback(); message="Error al reproducir"; true }
            try { p.start(); playing=true } catch(e:Exception) { stopPlayback(); throw e }
        }
    },modifier=Modifier.fillMaxWidth()) { Text(if(playing) "Detener reproducción" else "Escuchar mezcla") }
    Button(enabled=!busy && slots.isNotEmpty(),onClick={ exporter.launch("Perifonea-spot.wav") },modifier=Modifier.fillMaxWidth()){ Text("Exportar mezcla WAV") }
    if(busy && !recording) LinearProgressIndicator(Modifier.fillMaxWidth())
    if(message.isNotBlank()) Text(message)
}

@Composable private fun Parameter(label:String,value:Float,range:ClosedFloatingPointRange<Float>,enabled:Boolean,display:String,onChange:(Float)->Unit) {
    Text("$label · $display")
    Slider(value=value.coerceIn(range.start,range.endInclusive),onValueChange=onChange,valueRange=range,enabled=enabled)
}
private fun formatSeconds(v:Float)=String.format(Locale.US,"%.2f s",v)
@Composable private fun Option(label:String,value:Boolean,enabled:Boolean,onChange:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
        Text(label,Modifier.weight(1f).padding(top=10.dp)); Switch(checked=value,onCheckedChange=onChange,enabled=enabled)
    }
}
@Composable private fun Timeline(slots:Map<StudioSlot,SlotInfo>,settings:StudioSettings,target:Int){
    val span=maxOf(target.toFloat(),slots.maxOfOrNull{(s,i)->val t=settings.tracks.getValue(s); t.offsetSeconds+i.seconds.toFloat()*(t.trimEnd-t.trimStart)}?:0f,1f)
    val grid=MaterialTheme.colorScheme.outlineVariant
    val colors=listOf(MaterialTheme.colorScheme.primary,MaterialTheme.colorScheme.tertiary,MaterialTheme.colorScheme.secondary)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("0 s");Text(formatSeconds(span/2));Text(formatSeconds(span))}
    Canvas(Modifier.fillMaxWidth().height(118.dp)){
        val row=size.height/3f
        for(i in 0..8){val x=size.width*i/8;drawLine(grid,Offset(x,0f),Offset(x,size.height),strokeWidth=1.dp.toPx())}
        StudioSlot.entries.forEachIndexed{index,slot->
            val info=slots[slot]?:return@forEachIndexed
            val t=settings.tracks.getValue(slot)
            val x=size.width*t.offsetSeconds/span
            val w=size.width*info.seconds.toFloat()*(t.trimEnd-t.trimStart)/span
            val y=index*row
            val color=colors[index].copy(alpha=if(t.muted) .25f else .9f)
            drawRect(color.copy(alpha=.20f),Offset(x,y+2.dp.toPx()),Size(w.coerceAtLeast(0f),row-4.dp.toPx()))
            val peaks=info.peaks
            val from=(peaks.size*t.trimStart).toInt().coerceIn(0,peaks.lastIndex)
            val to=(peaks.size*t.trimEnd).toInt().coerceIn(from+1,peaks.size)
            for(i in from until to){val px=x+(i-from+.5f)*w/(to-from);val h=peaks[i]*row*.43f;drawLine(color,Offset(px,y+row/2-h),Offset(px,y+row/2+h),strokeWidth=1.5.dp.toPx())}
        }
    }
    Text("Locución · Música · Efectos (de arriba abajo)",style=MaterialTheme.typography.bodySmall)
}

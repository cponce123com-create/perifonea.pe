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
    var pending by rememberSaveable { mutableStateOf(StudioSlot.VOICE.name) }
    var voice by rememberSaveable { mutableFloatStateOf(1f) }
    var music by rememberSaveable { mutableFloatStateOf(.25f) }
    var effect by rememberSaveable { mutableFloatStateOf(.55f) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    fun gains() = mapOf(StudioSlot.VOICE to voice,StudioSlot.MUSIC to music,StudioSlot.EFFECT to effect)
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
            val levels = gains()
            withContext(Dispatchers.IO) { files.export(levels,uri) }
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
    StudioSlot.entries.forEach { slot ->
        val info = slots[slot]
        val gain = when(slot) { StudioSlot.VOICE -> voice; StudioSlot.MUSIC -> music; StudioSlot.EFFECT -> effect }
        val color = when(slot) { StudioSlot.VOICE -> MaterialTheme.colorScheme.primary; StudioSlot.MUSIC -> MaterialTheme.colorScheme.tertiary; StudioSlot.EFFECT -> MaterialTheme.colorScheme.secondary }
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text(slot.title,style=MaterialTheme.typography.titleMedium)
            Text(if(info == null) "Sin audio" else String.format(Locale.US,"%.1f segundos",info.seconds))
            if(info != null) Canvas(Modifier.fillMaxWidth().height(42.dp)) {
                val step = size.width/info.peaks.size
                info.peaks.forEachIndexed { i, peak -> val x=(i+.5f)*step; val h=peak*size.height*.48f; drawLine(color,Offset(x,size.height/2-h),Offset(x,size.height/2+h),strokeWidth=2.dp.toPx()) }
            }
            Text("Volumen: ${(gain*100).toInt()}%")
            Slider(value=gain,onValueChange={ when(slot) { StudioSlot.VOICE -> voice=it; StudioSlot.MUSIC -> music=it; StudioSlot.EFFECT -> effect=it } },enabled=!busy,valueRange=0f..1f)
            OutlinedButton(enabled=!busy,onClick={ pending=slot.name; importer.launch(arrayOf("audio/*","application/octet-stream")) }) { Text(if(info==null) "Importar WAV" else "Reemplazar WAV") }
        } }
    }
    Text("PCM 16 bits, mono o estéreo, hasta 120 s por pista. Las tres pistas empiezan juntas. La mezcla conserva la duración real del audio.")
    Button(enabled=(!busy && slots.isNotEmpty()) || playing,onClick={
        if(playing) stopPlayback() else runTask {
            val levels=gains()
            val f=withContext(Dispatchers.IO){ files.mix(levels) }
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

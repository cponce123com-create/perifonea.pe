package pe.perifonea.app

import android.Manifest
import android.content.Intent
import android.provider.Settings
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.AudioManager
import android.media.AudioFocusRequest
import android.media.AudioAttributes
import android.content.Context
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import pe.perifonea.model.Project
import pe.perifonea.spot.SpanishSpeech
import pe.perifonea.audio.WaveSource
import kotlinx.coroutines.withTimeout
import kotlin.math.ceil
import pe.perifonea.audio.TrackEdit
import pe.perifonea.audio.MasterPreset
import pe.perifonea.audio.AudioMeter
import pe.perifonea.audio.AudioMetrics
import pe.perifonea.audio.VoiceFx
import pe.perifonea.audio.LoudnessMeter
import pe.perifonea.audio.DetailedMetrics
import pe.perifonea.audio.PeakEstimate
import pe.perifonea.audio.amplitudeDb
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import pe.perifonea.audio.ClipOperations
import pe.perifonea.audio.TimelinePrecision
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.testTag
import java.util.UUID
import kotlinx.coroutines.delay
import pe.perifonea.audio.OriginalSound
import pe.perifonea.audio.BedStyle
import android.speech.tts.Voice
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColumnScope.StudioScreen(project: Project,onBusyChanged:(Boolean)->Unit={}) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val files = remember(project.id) { StudioFiles(context.applicationContext,project.id) }
    val scope = rememberCoroutineScope()
    val library=remember{AudioLibrary(context)}
    val pronunciation=remember{PronunciationStore(context)}
    var dictionaryOpen by remember{mutableStateOf(false)}
    var librarySlot by rememberSaveable{mutableStateOf<String?>(null)}
    val capture=remember{CaptureState()}
    var capturePaused by remember{mutableStateOf(false)}
    var captureMeter by remember{mutableStateOf(CaptureMeter())}
    var slots by remember { mutableStateOf<Map<StudioSlot,SlotInfo>>(emptyMap()) }
    var busy by remember { mutableStateOf(false) }
    val busyCallback by rememberUpdatedState(onBusyChanged)
    SideEffect{busyCallback(busy)}
    DisposableEffect(Unit){onDispose{busyCallback(false)}}
    var recording by remember { mutableStateOf(false) }
    LaunchedEffect(recording){while(recording){captureMeter=capture.meter.get();delay(80)}}
    var playing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var voices by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var voiceStatus by remember { mutableStateOf("Buscando voces offline…") }
    var selectedVoice by rememberSaveable { mutableStateOf("") }
    var speechRate by rememberSaveable { mutableFloatStateOf(1f) }
    var speechPitch by rememberSaveable { mutableFloatStateOf(1f) }
    var tts by remember { mutableStateOf<LocalTts?>(null) }
    var voiceRevision by remember{mutableIntStateOf(0)}
    var allVoices by remember{mutableStateOf<List<Voice>>(emptyList())}
    var voicePicker by remember{mutableStateOf(false)}
    val voicePrefs=remember{context.getSharedPreferences("voice_choice_v1",0)}
    var requestedEngine by rememberSaveable{mutableStateOf(voicePrefs.getString("engine","").orEmpty())}
    var engines by remember{mutableStateOf<List<TextToSpeech.EngineInfo>>(emptyList())}
    var enginePicker by remember{mutableStateOf(false)}
    var latinPacks by remember{mutableStateOf(false)}
    val neural=remember{NeuralVoices(context)}
    var installedNeural by remember{mutableStateOf(NeuralVoice.entries.filter{neural.installed(it)}.toSet())}
    var neuralChoice by rememberSaveable{mutableStateOf(voicePrefs.getString("neural","").orEmpty())}
    var neuralProgress by remember{mutableStateOf<Float?>(null)}
    var neuralStatus by remember{mutableStateOf("")}
    var downloadJob by remember{mutableStateOf<Job?>(null)}
    var removeVoice by remember{mutableStateOf<NeuralVoice?>(null)}
    val selectedNeural=installedNeural.firstOrNull{it.name==neuralChoice}
    fun selectNeural(v:NeuralVoice?){neuralChoice=v?.name.orEmpty();voicePrefs.edit().putString("neural",neuralChoice).apply()}
    val voiceSettingsLauncher=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){voiceRevision++}
    fun manageVoices(install:Boolean){
        val intent=if(install)Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply{tts?.enginePackage()?.let{setPackage(it)}}else Intent("com.android.settings.TTS_SETTINGS")
        try{voiceSettingsLauncher.launch(intent)}catch(e:Exception){
            try{voiceSettingsLauncher.launch(Intent("com.android.settings.TTS_SETTINGS"))}
            catch(e:Exception){message="Abre los ajustes de texto a voz de Android e instala las voces."}
        }
    }
    DisposableEffect(context,voiceRevision,requestedEngine) {
        voices=emptyList();allVoices=emptyList();voiceStatus="Buscando voces offline…"
        val engine=LocalTts(context,requestedEngine.ifBlank{null}){list,status->
            engines=tts?.engines().orEmpty();allVoices=list;voices=list.filter{isInstalledVoice(it)};voiceStatus=status
            val preferred=voicePrefs.getString("name:"+requestedEngine,voicePrefs.getString("name",null))
            if(voices.none{it.name==selectedVoice})selectedVoice=voices.firstOrNull{it.name==preferred}?.name?:voices.firstOrNull()?.name.orEmpty()
        }
        tts=engine
        onDispose { tts=null;engine.close() }
    }
    var pending by rememberSaveable { mutableStateOf(StudioSlot.VOICE.name) }
    var addMode by rememberSaveable { mutableStateOf(false) }
    var selectedClip by rememberSaveable { mutableStateOf("") }
    var studioPage by rememberSaveable{mutableStateOf("Editar")}
    var timelineTools by rememberSaveable{mutableStateOf(false)}
    var voicePage by rememberSaveable{mutableStateOf("Locutor")}
    var androidOptions by rememberSaveable{mutableStateOf(false)}
    var trackFilter by rememberSaveable{mutableStateOf(StudioSlot.VOICE.name)}
    var expandedPrimary by rememberSaveable{mutableStateOf("")}
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var cursor by rememberSaveable{mutableFloatStateOf(0f)}
    var snapGrid by rememberSaveable{mutableFloatStateOf(.1f)}
    var extraInfo by remember { mutableStateOf<Map<String,SlotInfo>>(emptyMap()) }
    val settingStore=remember(project.id) { StudioSettingsStore(context.applicationContext,project.id) }
    val loaded=remember(settingStore) { runCatching { settingStore.read() } }
    var settings by remember { mutableStateOf(loaded.getOrDefault(StudioSettings())) }
    val markers=settings.markers
    var saved by remember { mutableStateOf(settings) }
    var undo by remember { mutableStateOf<List<StudioSettings>>(emptyList()) }
    var redo by remember { mutableStateOf<List<StudioSettings>>(emptyList()) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    val audioManager=remember{context.getSystemService(Context.AUDIO_SERVICE) as AudioManager}
    var focus by remember{mutableStateOf<AudioFocusRequest?>(null)}
    var paused by remember{mutableStateOf(false)}
    var playPosition by remember{mutableIntStateOf(0)}
    var playDuration by remember{mutableIntStateOf(0)}
    var loopPreview by rememberSaveable{mutableStateOf(false)}
    LaunchedEffect(player,playing,paused){
        while(playing && !paused){val p=player?:break;playPosition=runCatching{p.currentPosition}.getOrDefault(0);delay(100)}
    }
    LaunchedEffect(settings){
        if(loaded.isSuccess && settings!=saved){
            val snapshot=settings;delay(800)
            val confirmed=withContext(Dispatchers.IO){settingStore.confirmIfCurrent(snapshot)}
            if(confirmed&&settings==snapshot)saved=snapshot
        }
    }
    fun change(next: StudioSettings) {
        if(!loaded.isSuccess || settings==next) return
        undo=(undo+settings).takeLast(40); redo=emptyList(); settings=next; settingStore.queue(next)
    }
    fun edit(slot: StudioSlot,t: TrackEdit) = change(settings.copy(tracks=settings.tracks+(slot to t)))
    fun editExtra(id:String,t:TrackEdit) = change(settings.copy(extras=settings.extras.map{if(it.id==id)it.copy(edit=t) else it}))
    fun append(clip:ExtraClip) {
        require(settings.extras.size<29){"Máximo 29 clips adicionales"}
        change(settings.copy(extras=settings.extras+clip))
        selectedClip=clip.id;trackFilter=clip.slot.name
    }
    fun moveClip(id:String,delta:Float){
        val extra=settings.extras.firstOrNull{it.id==id}
        if(extra!=null)editExtra(id,extra.edit.copy(offsetSeconds=TimelinePrecision.snap(extra.edit.offsetSeconds+delta,snapGrid)))
        else StudioSlot.entries.firstOrNull{it.name==id}?.let{edit(it,settings.tracks.getValue(it).let{t->t.copy(offsetSeconds=TimelinePrecision.snap(t.offsetSeconds+delta,snapGrid))})}
    }
    val studioLease=remember{Any()}
    fun stopPlayback() { val p=player;player=null;playing=false;paused=false;playPosition=0;playDuration=0;runCatching{p?.release()};focus?.let{audioManager.abandonAudioFocusRequest(it)};focus=null;AudioOwnership.gate.release(studioLease) }
    fun runTask(action: suspend () -> Unit) {
        if(busy) return
        busy = true; message = ""; stopPlayback()
        scope.launch {
            try { action() } catch(e: CancellationException) { throw e }
            catch(e: Exception) { message = e.localizedMessage ?: "Error de audio" }
            finally { busy = false; recording = false; capture.stop() }
        }
    }
    fun saveSettings() {
        val snapshot=settings
        runTask { if(withContext(Dispatchers.IO){settingStore.write(snapshot)}){saved=snapshot;message="Ajustes guardados"}else message="No se pudieron guardar los ajustes" }
    }
    fun startRecord() {
        if(busy || loaded.isFailure || settings.extras.size>=29) return
        recording=true;capturePaused=false;captureMeter=CaptureMeter();capture.begin()
        runTask {
            val attributes=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
            val request=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE).setAudioAttributes(attributes).setOnAudioFocusChangeListener{state->if(state<0)capture.stop()}.build()
            val recordingLease=Any()
            check(AudioOwnership.gate.acquire(recordingLease)){"Detén el perifoneo u otra reproducción antes de grabar"}
            try{
                check(audioManager.requestAudioFocus(request)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED){"No se obtuvo foco para grabar"}
                focus=request
                val clip=withContext(Dispatchers.IO){files.record(capture)}
                extraInfo=extraInfo+withContext(Dispatchers.IO){files.inspectExtra(listOf(clip))}
                append(clip)
                message="Nueva toma guardada sin reemplazar las anteriores"
            }finally{audioManager.abandonAudioFocusRequest(request);if(focus===request)focus=null;AudioOwnership.gate.release(recordingLease)}
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if(granted && loaded.isSuccess) startRecord() else message = "Permite el micrófono para grabar."
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri != null) runTask {
            val slot = StudioSlot.valueOf(pending)
            if(addMode){
                require(loaded.isSuccess && settings.extras.size<29)
                val clip=withContext(Dispatchers.IO){files.addImported(slot,uri)}
                val info=withContext(Dispatchers.IO){files.inspectExtra(listOf(clip))}
                extraInfo=extraInfo+info;append(clip)
            }else{
                withContext(Dispatchers.IO){files.import(slot,uri)}
                slots=withContext(Dispatchers.IO){files.inspect()}
            }
            message="Audio importado"
        }
    }
    var aacBitrate by rememberSaveable{mutableIntStateOf(160000)}
    val aacExporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/mp4")){uri->
        if(uri!=null)runTask{
            val snapshot=settings
            withContext(Dispatchers.IO){val job=currentCoroutineContext();files.exportAac(snapshot,project.durationSeconds,uri,aacBitrate){job.ensureActive()}}
            message="Audio M4A exportado"
        }
    }
    val stemsExporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")){uri->
        if(uri!=null)runTask{
            val snapshot=settings
            withContext(Dispatchers.IO){val job=currentCoroutineContext();files.exportStems(snapshot,project.durationSeconds,uri){job.ensureActive()}}
            message="Pistas separadas exportadas"
        }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/wav")) { uri ->
        if(uri != null) runTask {
            val snapshot = settings
            withContext(Dispatchers.IO) { val job=currentCoroutineContext();files.export(snapshot,project.durationSeconds,uri){job.ensureActive()} }
            message = "WAV exportado"
        }
    }
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _,event ->
            if(event == Lifecycle.Event.ON_STOP) { capture.stop(); stopPlayback(); tts?.stop() }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer); capture.stop(); stopPlayback() }
    }
    LaunchedEffect(files) {
        runTask { slots=withContext(Dispatchers.IO){files.inspect()};extraInfo=withContext(Dispatchers.IO){files.inspectExtra(settings.extras)} }
    }

    if(librarySlot!=null){
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
        val slot=StudioSlot.valueOf(requireNotNull(librarySlot))
        OutlinedButton(onClick={librarySlot=null}){Text("Volver al estudio")}
        LibraryScreen{item->
            librarySlot=null
            runTask{
                require(settings.extras.size<29){"Máximo de clips alcanzado"}
                val clip=withContext(Dispatchers.IO){files.addLibrary(slot,item,library.materialize(item))}
                extraInfo=extraInfo+withContext(Dispatchers.IO){files.inspectExtra(listOf(clip))}
                append(clip);message="Añadido desde fonoteca"
            }
        }
        }
        return
    }
    var teleprompter by remember{mutableStateOf(false)}
    var autoSpot by remember{mutableStateOf(false)}
    var autoStyle by rememberSaveable{mutableStateOf(BedStyle.BRIGHT.name)}
    if(teleprompter){
        TeleprompterDialog(project.script){teleprompter=false}
    }
    val editable = !busy && !playing && loaded.isSuccess
    val hasAudio=slots.isNotEmpty()||settings.extras.isNotEmpty()
    Text(project.title,style=MaterialTheme.typography.titleMedium,maxLines=1,overflow=TextOverflow.Ellipsis)
    Text("Objetivo ${project.durationSeconds} s · ${slots.size+settings.extras.size} clips · 48 kHz",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis)
    val pages=listOf("Editar","Voz","Música y FX","Mezcla","Exportar")
    val tabIndex=pages.indexOf(studioPage).coerceAtLeast(0)
    val compactTabs: @Composable ()->Unit = {
        pages.forEach{page->Tab(selected=studioPage==page,enabled=!busy,onClick={if(page!="Editar")stopPlayback();studioPage=page},modifier=Modifier.testTag("studio_"+page),text={Text(if(page=="Música y FX")"Música" else page,maxLines=1,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelMedium)})}
    }
    BoxWithConstraints(Modifier.fillMaxWidth()){
        if(maxWidth>=400.dp && LocalDensity.current.fontScale<=1.1f)TabRow(selectedTabIndex=tabIndex,tabs=compactTabs)
        else ScrollableTabRow(selectedTabIndex=tabIndex,edgePadding=0.dp,tabs=compactTabs)
    }
    if(loaded.isFailure) Text("Ajustes dañados: edición deshabilitada para preservar los datos.",color=MaterialTheme.colorScheme.error)
    if(busy&&!recording)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(message.isNotBlank())Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(message,Modifier.weight(1f),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.primary,maxLines=3,overflow=TextOverflow.Ellipsis);TextButton(onClick={message=""}){Text("Cerrar")}}
    val sectionScroll=rememberScrollState()
    LaunchedEffect(studioPage){sectionScroll.scrollTo(0)}
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(sectionScroll),verticalArrangement=Arrangement.spacedBy(8.dp)){
    if(studioPage=="Editar"){
    if(!hasAudio)Button(enabled=!busy,onClick={studioPage="Voz"},modifier=Modifier.fillMaxWidth()){Text("Crear locución o spot completo")}
    Text("Línea de tiempo",style=MaterialTheme.typography.titleMedium)
    Timeline(slots,extraInfo,settings,project.durationSeconds,zoom,selectedClip,editable,if(playing)playPosition/1000f else cursor,markers,{id->selectedClip=id;trackFilter=(settings.extras.firstOrNull{it.id==id}?.slot?.name?:id);if(StudioSlot.entries.any{it.name==id})expandedPrimary=id},{cursor=it.coerceIn(0f,240f)},{id,delta->moveClip(id,delta)})
    Card(Modifier.fillMaxWidth().testTag("studio_transport")){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Text(if(playing)String.format(Locale.US,"%.2f / %.2f s",playPosition/1000f,playDuration/1000f)else "Cursor · "+formatSeconds(cursor),style=MaterialTheme.typography.labelLarge)
        if(playing)Slider(value=playPosition.toFloat().coerceIn(0f,playDuration.coerceAtLeast(1).toFloat()),onValueChange={v->playPosition=v.toInt();runCatching{player?.seekTo(playPosition)}},valueRange=0f..playDuration.coerceAtLeast(1).toFloat(),enabled=playing)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp),verticalAlignment=Alignment.CenterVertically){
            Button(enabled=(!busy && loaded.isSuccess && (slots.isNotEmpty() || settings.extras.isNotEmpty())) || playing,onClick={
                val current=player
                if(current!=null){if(paused){current.start();paused=false}else{current.pause();paused=true}}
                else runTask{
                    val snapshot=settings
                    val f=withContext(Dispatchers.IO){val job=currentCoroutineContext();files.mix(snapshot,project.durationSeconds){job.ensureActive()}}
                    if(activity!=null&&!activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))return@runTask
                    val attributes=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
                    val request=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attributes).setOnAudioFocusChangeListener{state->
                        if(state==AudioManager.AUDIOFOCUS_LOSS||state==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT||state==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)stopPlayback()
                    }.build()
                    check(AudioOwnership.gate.acquire(studioLease)){"Detén el perifoneo antes de escuchar el estudio"}
                    try{
                        check(audioManager.requestAudioFocus(request)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED){"No se pudo obtener el foco de audio"}
                        focus=request
                        val p=requireNotNull(MediaPlayer.create(context,Uri.fromFile(f))){"No se pudo reproducir la mezcla"}
                        player=p;p.isLooping=loopPreview;playDuration=p.duration
                        p.setOnCompletionListener{if(player===p)stopPlayback()}
                        p.setOnErrorListener{_,_,_->stopPlayback();message="Error al reproducir";true}
                        if(cursor>0f)p.seekTo((cursor*1000).toInt().coerceIn(0,p.duration.coerceAtLeast(0)));p.start();playPosition=p.currentPosition;playing=true;paused=false
                    }catch(e:Exception){stopPlayback();throw e}
                }
            },modifier=Modifier.weight(1f)){Text(if(playing && !paused)"Pausa" else if(playing)"Seguir" else "Escuchar",style=MaterialTheme.typography.labelMedium)}
            OutlinedButton(enabled=playing,onClick={stopPlayback()},modifier=Modifier.weight(1f)){Text("Detener",style=MaterialTheme.typography.labelMedium)}
            FilterChip(selected=loopPreview,enabled=!busy,onClick={loopPreview=!loopPreview;player?.isLooping=loopPreview},label={Text("Bucle",style=MaterialTheme.typography.labelMedium)})
        }
    }}
    TextButton(onClick={timelineTools=!timelineTools},modifier=Modifier.fillMaxWidth()){Text(if(timelineTools)"Ocultar ajustes de línea de tiempo" else "Zoom, imán y marcadores")}
    if(timelineTools){
    Parameter("Zoom",zoom,1f..4f,editable,String.format(Locale.US,"%.1f×",zoom)){zoom=it}
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        listOf(0f,.1f,.25f,1f).forEach{g->FilterChip(selected=snapGrid==g,onClick={snapGrid=g},enabled=editable,label={Text(if(g==0f)"Libre" else "Imán ${g}s")})}
    }
    Text("Cursor: "+formatSeconds(cursor))
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        OutlinedButton(enabled=editable,onClick={cursor=(cursor-.1f).coerceAtLeast(0f)}){Text("−0.1 s")}
        OutlinedButton(enabled=editable,onClick={cursor=(cursor+.1f).coerceAtMost(240f)}){Text("+0.1 s")}
        TextButton(enabled=editable&&markers.size<20,onClick={change(settings.copy(markers=(markers+cursor).distinct().sorted()))}){Text("Marcar")}
    }
    if(markers.isNotEmpty())Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)){
        markers.forEach{m->FilterChip(selected=cursor==m,onClick={cursor=m},label={Text(formatSeconds(m))})}
        TextButton(enabled=editable,onClick={change(settings.copy(markers=emptyList()))}){Text("Limpiar")}
    }

    Text("Toca para seleccionar · mantén pulsado para mover. Los marcadores se guardan con el proyecto.",style=MaterialTheme.typography.bodySmall)
    }
    if(settings!=saved) Text("Cambios en cola de guardado",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        OutlinedButton(enabled=editable && undo.isNotEmpty(),onClick={redo=redo+settings; settings=undo.last(); undo=undo.dropLast(1); settingStore.queue(settings)},modifier=Modifier.weight(1f)) {Text("Deshacer",style=MaterialTheme.typography.labelMedium)}
        OutlinedButton(enabled=editable && redo.isNotEmpty(),onClick={undo=undo+settings; settings=redo.last(); redo=redo.dropLast(1); settingStore.queue(settings)},modifier=Modifier.weight(1f)) {Text("Rehacer",style=MaterialTheme.typography.labelMedium)}
    }
    TextButton(enabled=editable,onClick={saveSettings()}){Text("Guardar ajustes")}


    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        StudioSlot.entries.forEach{slot->
            val count=(if(slots[slot]!=null)1 else 0)+settings.extras.count{it.slot==slot}
            FilterChip(selected=trackFilter==slot.name,onClick={trackFilter=slot.name;selectedClip="";expandedPrimary=""},label={Text(slot.title+" · "+count)})
        }
    }
    StudioSlot.entries.filter{it.name==trackFilter}.forEach { slot ->
        val info=slots[slot]
        val t=settings.tracks.getValue(slot)
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            val additional=settings.extras.count{it.slot==slot}
            val count=additional+(if(info!=null)1 else 0)
            Text(slot.title,style=MaterialTheme.typography.titleMedium)
            Text(if(count==0)"Pista vacía" else "$count clips",style=MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                OutlinedButton(enabled=editable && settings.extras.size<29,onClick={addMode=true;pending=slot.name;importer.launch(arrayOf("audio/*","video/*","application/octet-stream"))},modifier=Modifier.weight(1f)){Text("Importar")}
                OutlinedButton(enabled=editable && settings.extras.size<29,onClick={librarySlot=slot.name},modifier=Modifier.weight(1f)){Text("Fonoteca")}
            }
            if(info!=null){
            TextButton(onClick={expandedPrimary=if(expandedPrimary==slot.name)"" else slot.name}){Text(if(expandedPrimary==slot.name)"Ocultar audio principal" else "Editar audio principal")}
            if(expandedPrimary==slot.name){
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
            if(info!=null) OutlinedButton(enabled=editable && settings.extras.size<29 && cursor>t.offsetSeconds && cursor<TimelinePrecision.end(t,info.seconds.toFloat()),onClick={
                runTask{
                    val (left,right)=ClipOperations.splitAt(t,info.seconds.toFloat(),cursor)
                    val copy=withContext(Dispatchers.IO){files.copyPrimary(slot)}
                    extraInfo=extraInfo+withContext(Dispatchers.IO){files.inspectExtra(listOf(copy))}
                    val second=copy.copy(edit=right)
                    change(settings.copy(tracks=settings.tracks+(slot to left),extras=settings.extras+second))
                    selectedClip=second.id;message="Clip dividido en el cursor"
                }
            }){Text("Dividir principal en cursor")}
            if(info!=null) OutlinedButton(enabled=editable && settings.extras.size<29,onClick={
                runTask{
                    val copy=withContext(Dispatchers.IO){files.copyPrimary(slot)}
                    extraInfo=extraInfo+withContext(Dispatchers.IO){files.inspectExtra(listOf(copy))}
                    append(copy.copy(edit=t.copy(solo=false)))
                }
            }){Text("Duplicar clip principal")}
            OutlinedButton(enabled=editable,onClick={addMode=false;pending=slot.name; importer.launch(arrayOf("audio/*","video/*","application/octet-stream"))}){Text("Reemplazar audio principal")}
            }}
        } }
    }
    Text("Clips de la pista",style=MaterialTheme.typography.titleMedium)
    settings.extras.filter{it.slot.name==trackFilter}.forEach{clip->
        key(clip.id){
            val info=extraInfo[clip.assetId]
            val t=clip.edit
            Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text(clip.slot.title+" · "+clip.label,style=MaterialTheme.typography.titleMedium)
                Text(formatSeconds(t.offsetSeconds)+" · "+(if(info==null)"Fuente no disponible" else formatSeconds((info.seconds*(t.trimEnd-t.trimStart)).toFloat())))
                TextButton(onClick={selectedClip=if(selectedClip==clip.id)"" else clip.id}){Text(if(selectedClip==clip.id)"Cerrar edición" else "Editar clip")}
                if(selectedClip==clip.id){
                    var clipSpeed by rememberSaveable{mutableFloatStateOf(1f)}
                    var clipPitch by rememberSaveable{mutableFloatStateOf(0f)}
                    Parameter("Posición",t.offsetSeconds,0f..120f,editable,formatSeconds(t.offsetSeconds)){editExtra(clip.id,t.copy(offsetSeconds=it))}
                    Parameter("Volumen",t.gain,0f..1f,editable,"${(t.gain*100).toInt()}%"){editExtra(clip.id,t.copy(gain=it))}
                    Parameter("Recorte inicial",t.trimStart,0f..(t.trimEnd-.01f).coerceAtLeast(.001f),editable,"${(t.trimStart*100).toInt()}%"){editExtra(clip.id,t.copy(trimStart=it.coerceAtMost(t.trimEnd-.01f).coerceAtLeast(0f)))}
                    Parameter("Recorte final",t.trimEnd,(t.trimStart+.01f).coerceAtMost(.999f)..1f,editable,"${(t.trimEnd*100).toInt()}%"){editExtra(clip.id,t.copy(trimEnd=it.coerceAtLeast(t.trimStart+.01f).coerceAtMost(1f)))}
                    Parameter("Fundido entrada",t.fadeIn,0f..10f,editable,formatSeconds(t.fadeIn)){editExtra(clip.id,t.copy(fadeIn=it))}
                    Parameter("Fundido salida",t.fadeOut,0f..10f,editable,formatSeconds(t.fadeOut)){editExtra(clip.id,t.copy(fadeOut=it))}
                    Parameter("Panorámica",t.pan,-1f..1f,editable,"${(t.pan*100).toInt()}"){editExtra(clip.id,t.copy(pan=it))}
                    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        FilterChip(selected=t.muted,onClick={editExtra(clip.id,t.copy(muted=!t.muted))},enabled=editable,label={Text("Mute")})
                        FilterChip(selected=t.solo,onClick={editExtra(clip.id,t.copy(solo=!t.solo))},enabled=editable,label={Text("Solo")})
                    }
                    Parameter("Velocidad de copia",clipSpeed,.75f..1.5f,editable,String.format(Locale.US,"%.2f×",clipSpeed)){clipSpeed=it}
                    Parameter("Tono de copia",clipPitch,-6f..6f,editable,String.format(Locale.US,"%+.1f semitonos",clipPitch)){clipPitch=it}
                    OutlinedButton(enabled=editable && info!=null && settings.extras.size<29 && (clipSpeed!=1f||clipPitch!=0f),onClick={
                        runTask{
                            val processed=withContext(Dispatchers.IO){files.transformClip(clip,clipSpeed,clipPitch)}
                            extraInfo=extraInfo+withContext(Dispatchers.IO){files.inspectExtra(listOf(processed))}
                            append(processed.copy(edit=t.copy(solo=false)))
                            message="Copia procesada añadida; el original se conserva. Ajusta las posiciones para evitar solapamiento."
                        }
                    }){Text("Crear copia con velocidad y tono")}
                    OutlinedButton(enabled=editable && settings.extras.size<29,onClick={append(clip.copy(id=UUID.randomUUID().toString(),label=clip.label+" · copia",edit=t.copy(solo=false)))}){Text("Duplicar")}
                    OutlinedButton(enabled=editable && info!=null && settings.extras.size<29 && cursor>t.offsetSeconds && cursor<TimelinePrecision.end(t,info.seconds.toFloat()),onClick={
                        val result=runCatching{ClipOperations.splitAt(t,requireNotNull(info).seconds.toFloat(),cursor)}
                        result.onSuccess{(left,right)->
                            val second=clip.copy(id=UUID.randomUUID().toString(),edit=right,label=clip.label+" · B")
                            change(settings.copy(extras=settings.extras.flatMap{if(it.id==clip.id)listOf(it.copy(edit=left),second)else listOf(it)}))
                            selectedClip=second.id
                        }.onFailure{message=it.message.orEmpty()}
                    }){Text("Dividir en cursor")}
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                        StudioSlot.entries.forEach{destination->FilterChip(selected=clip.slot==destination,onClick={change(settings.copy(extras=settings.extras.map{if(it.id==clip.id)it.copy(slot=destination)else it}))},enabled=editable,label={Text(destination.title)})}
                    }
                    TextButton(enabled=editable,onClick={change(settings.copy(extras=settings.extras.filterNot{it.id==clip.id}));selectedClip=""}){Text("Quitar clip (deshacer disponible)")}
                }
            }}
        }
    }
    }
    if(studioPage=="Voz"){
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){
        listOf("Locutor","Grabar","Catálogo").forEach{page->FilterChip(selected=voicePage==page,enabled=!busy,onClick={voicePage=page},modifier=Modifier.testTag("voice_"+page),label={Text(page)})}
    }
    if(voicePage=="Catálogo"){
    NeuralVoicePanel(installedNeural,selectedNeural,busy,neuralProgress,neuralStatus,{v->
        if(!busy){busy=true;neuralProgress=0f;neuralStatus="Conectando…";downloadJob=scope.launch{
            try{neural.install(v){fraction,status->withContext(Dispatchers.Main){neuralProgress=fraction;neuralStatus=status}};installedNeural=NeuralVoice.entries.filter{neural.installed(it)}.toSet();selectNeural(v);message="Voz instalada: "+v.label;voicePage="Locutor"}
            catch(e:CancellationException){message="Descarga cancelada";throw e}catch(e:Exception){message=e.localizedMessage?:"No se pudo instalar la voz"}
            finally{neuralProgress=null;busy=false;downloadJob=null}
        }}
    },{selectNeural(it);voicePage="Locutor"},{removeVoice=it},{downloadJob?.cancel()})
    removeVoice?.let{v->AlertDialog(onDismissRequest={removeVoice=null},title={Text("Eliminar voz "+v.label+"?")},text={Text("Tus locuciones y proyectos se conservan.")},confirmButton={TextButton(onClick={removeVoice=null;runTask{withContext(Dispatchers.IO){neural.remove(v)};installedNeural=NeuralVoice.entries.filter{neural.installed(it)}.toSet();if(neuralChoice==v.name)selectNeural(null)}}){Text("Eliminar")}},dismissButton={TextButton(onClick={removeVoice=null}){Text("Cancelar")}})}
    }
    if(voicePage=="Grabar"){
    if(project.script.isNotBlank()) Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) { Text("Guion de locución",style=MaterialTheme.typography.titleMedium); Text(project.script) } }
    OutlinedButton(enabled=project.script.isNotBlank(),onClick={teleprompter=true},modifier=Modifier.fillMaxWidth()){Text("Abrir teleprompter")}
    Button(onClick = {
        if(recording) capture.stop()
        else if(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED) startRecord()
        else permission.launch(Manifest.permission.RECORD_AUDIO)
    },enabled = (!busy && loaded.isSuccess && settings.extras.size<29) || recording,modifier=Modifier.fillMaxWidth()) { Text(if(recording) "Detener y guardar toma" else "Grabar nueva toma de voz") }
    if(recording){
        Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(if(capturePaused)"Grabación en pausa" else "Grabando",color=MaterialTheme.colorScheme.primary)
            Text(String.format(Locale.US,"%.1f s / 120 s",captureMeter.seconds))
            LinearProgressIndicator(progress={captureMeter.peak.coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=if(captureMeter.peak>.95f)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            Text("Pico: "+if(captureMeter.peak>0f)String.format(Locale.US,"%.1f dBFS",20*kotlin.math.log10(captureMeter.peak))else "Silencio")
            if(captureMeter.clipped>0)Text("Saturación detectada: reduce el nivel del micrófono.",color=MaterialTheme.colorScheme.error)
            OutlinedButton(enabled=capture.running.get(),onClick={capturePaused=!capturePaused;capture.paused.set(capturePaused)}){Text(if(capturePaused)"Continuar toma"else "Pausar toma")}
        }}
    }
    }
    if(voicePage=="Locutor"){
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text("Locutor offline",style=MaterialTheme.typography.titleLarge)
        Text(selectedNeural?.let{"Voz neuronal: "+it.label+" · "+it.accent}?: "Voz del sistema Android",style=MaterialTheme.typography.bodyMedium)
        OutlinedButton(enabled=!busy,onClick={voicePage="Catálogo"},modifier=Modifier.fillMaxWidth()){Text("Elegir o descargar voz neuronal")}
        TextButton(enabled=!busy,onClick={androidOptions=!androidOptions}){Text(if(androidOptions)"Ocultar opciones Android" else "Opciones de voz Android")}
        if(androidOptions){
        if(selectedNeural!=null)TextButton(enabled=!busy,onClick={selectNeural(null)}){Text("Usar voces de Android")}
        Text("${voices.size} voces offline disponibles",style=MaterialTheme.typography.bodySmall)
        if(voiceStatus.isNotBlank()) Text(voiceStatus)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            OutlinedButton(enabled=!busy,onClick={voicePicker=true},modifier=Modifier.weight(1f)){Text("Elegir voz")}
            OutlinedButton(enabled=!busy,onClick={manageVoices(true)},modifier=Modifier.weight(1f)){Text("Descargar voces",style=MaterialTheme.typography.labelMedium)}
        }
        TextButton(enabled=!busy,onClick={enginePicker=true;engines=tts?.engines().orEmpty()}){Text("Elegir motor instalado")}
        Text("Motor solicitado: "+(engines.firstOrNull{it.name==requestedEngine}?.label?.toString()?:if(requestedEngine.isBlank())"Predeterminado de Android" else requestedEngine),style=MaterialTheme.typography.bodySmall)
        if(enginePicker)AlertDialog(onDismissRequest={enginePicker=false},title={Text("Motor de voz")},text={Column(Modifier.heightIn(max=350.dp).verticalScroll(rememberScrollState())){
            TextButton(onClick={requestedEngine="";selectedVoice="";voicePrefs.edit().remove("engine").apply();enginePicker=false;voiceRevision++}){Text("Predeterminado de Android")}
            engines.forEach{item->TextButton(onClick={requestedEngine=item.name;selectedVoice="";voicePrefs.edit().putString("engine",item.name).apply();enginePicker=false;voiceRevision++}){Text(item.label?.toString()?:item.name)}}
        }},confirmButton={TextButton(onClick={enginePicker=false}){Text("Cerrar")}},dismissButton={TextButton(onClick={enginePicker=false;manageVoices(false)}){Text("Ajustes Android")}})
        TextButton(enabled=!busy,onClick={voiceRevision++}){Text("Actualizar catálogo")}
        if(voicePicker)VoicePickerDialog(allVoices,selectedVoice,{v->selectNeural(null);selectedVoice=v.name;voicePrefs.edit().putString("name:"+requestedEngine,v.name).apply();voicePicker=false},{voicePicker=false;manageVoices(true)},{voicePicker=false})
        Button(enabled=!busy,onClick={latinPacks=true},modifier=Modifier.fillMaxWidth()){Text("Voces neuronales latinas · APK completo")}
        if(latinPacks)LatinVoicePacksDialog({url->runCatching{LatinVoicePacks.open(context,url)}.onFailure{message="No se pudo abrir la descarga"}},{latinPacks=false})
        }
        TextButton(enabled=!busy,onClick={dictionaryOpen=true}){Text("Diccionario de pronunciación")}
        if(dictionaryOpen)PronunciationDialog(pronunciation){dictionaryOpen=false}
        val selected=voices.firstOrNull{it.name==selectedVoice}
        suspend fun synthesizeVoice(text:String,rate:Float,temp:java.io.File){
            if(selectedNeural!=null)neural.generate(selectedNeural,text,rate,speechPitch,temp)
            else withTimeout(60000){requireNotNull(tts).generate(text,requireNotNull(selected),rate,speechPitch,temp)}
        }
        if(selectedNeural!=null||selected!=null){
            Button(enabled=!busy && !playing && loaded.isSuccess && project.script.isNotBlank() && settings.extras.size<=25,onClick={autoSpot=true},modifier=Modifier.fillMaxWidth()){Text("Crear spot completo automáticamente")}
            if(autoSpot)AlertDialog(onDismissRequest={autoSpot=false},title={Text("Producción automática")},text={
                Column(Modifier.heightIn(max=340.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){
                    Text("Añade una locución, música y dos efectos editables. No borra tus audios. Si ya existen otras pistas pueden superponerse.")
                    BedStyle.entries.forEach{style->FilterChip(selected=autoStyle==style.name,onClick={autoStyle=style.name},label={Text(style.label)})}
                }
            },confirmButton={TextButton(onClick={
                autoSpot=false
                runTask{
                    val temp=withContext(Dispatchers.IO){files.temporaryVoice()}
                    try{
                        val text=pronunciation.apply(SpanishSpeech.normalize(project.script))
                        var rate=speechRate
                        val target=project.durationSeconds.coerceIn(5,120)
                        val speechBudget=(target-3).coerceAtLeast(2)
                        synthesizeVoice(text,rate,temp)
                        fun measure():Float=WaveSource(temp).use{it.frames.toFloat()/it.rate}
                        var length=withContext(Dispatchers.IO){measure()}
                        if(length>speechBudget && rate<1.5f){
                            rate=(rate*length/speechBudget).coerceIn(.65f,1.5f)
                            synthesizeVoice(text,rate,temp)
                            length=withContext(Dispatchers.IO){measure()}
                        }
                        val duration=maxOf(target,ceil(length+3).toInt()).coerceAtMost(120)
                        require(length+3<=120){"Locución demasiado larga; acorta el guion"}
                        val snapshot=settings
                        val added=withContext(Dispatchers.IO){
                            val narration=files.addNarration(temp)
                            val bed=files.addBed(BedStyle.valueOf(autoStyle),duration)
                            val intro=files.addEffect(OriginalSound.CHIME)
                            val outro=files.addEffect(OriginalSound.JINGLE)
                            listOf(narration.copy(edit=narration.edit.copy(offsetSeconds=.6f)),
                                bed.copy(edit=bed.edit.copy(gain=.55f,fadeIn=.15f,fadeOut=.4f)),
                                intro.copy(edit=intro.edit.copy(gain=.35f)),
                                outro.copy(edit=outro.edit.copy(gain=.35f,offsetSeconds=(duration-OriginalSound.JINGLE.seconds).coerceAtLeast(0f))))
                        }
                        extraInfo=extraInfo+withContext(Dispatchers.IO){files.inspectExtra(added)}
                        change(snapshot.copy(extras=snapshot.extras+added,ducking=true,enhance=true,exactDuration=false))
                        studioPage="Editar";trackFilter=StudioSlot.VOICE.name;message="Spot generado · $duration s de acompañamiento"+if(duration>target)" · supera el objetivo para no cortar la voz" else ""
                    }finally{temp.delete()}
                }
            }){Text("Crear")}},dismissButton={TextButton(onClick={autoSpot=false}){Text("Cancelar")}})
            Text(selectedNeural?.let{it.label+" · "+it.accent}?:voiceLabel(requireNotNull(selected)),style=MaterialTheme.typography.titleMedium)
            if(selectedNeural==null)Text(requireNotNull(selected).name,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(enabled=!busy,onClick={
                runTask{
                    val temp=withContext(Dispatchers.IO){files.temporaryVoice()}
                    try{
                        synthesizeVoice("Hola. Así suena tu próximo anuncio con Perifonea.",speechRate,temp)
                        if(activity!=null&&!activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))return@runTask
                        val attributes=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
                        var sample:MediaPlayer?=null
                        val request=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(attributes).setOnAudioFocusChangeListener{state->if(state<0)runCatching{sample?.pause()}}.build()
                        val sampleLease=Any()
                        check(AudioOwnership.gate.acquire(sampleLease)){"Detén el perifoneo antes de escuchar una muestra"}
                        try{
                            check(audioManager.requestAudioFocus(request)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED){"No se obtuvo foco de audio"}
                            val preview=requireNotNull(MediaPlayer.create(context,Uri.fromFile(temp)))
                            sample=preview;preview.start()
                            while(preview.isPlaying&&(activity==null||activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)))delay(80)
                        }finally{sample?.release();audioManager.abandonAudioFocusRequest(request);AudioOwnership.gate.release(sampleLease)}
                    }finally{temp.delete()}
                }
            },modifier=Modifier.fillMaxWidth()){Text("Escuchar muestra")}
            Parameter("Velocidad",speechRate,.65f..1.5f,!busy,String.format(Locale.US,"%.2f×",speechRate)){speechRate=it}
            Parameter("Tono",speechPitch,.75f..1.3f,!busy,String.format(Locale.US,"%.2f×",speechPitch)){speechPitch=it}
            Button(enabled=!busy && loaded.isSuccess && project.script.isNotBlank() && settings.extras.size<29,onClick={
                runTask {
                    val temp=withContext(Dispatchers.IO){files.temporaryVoice()}
                    try{
                        synthesizeVoice(pronunciation.apply(SpanishSpeech.normalize(project.script)),speechRate,temp)
                        val clip=withContext(Dispatchers.IO){files.addNarration(temp)}
                        extraInfo=extraInfo+withContext(Dispatchers.IO){files.inspectExtra(listOf(clip))}
                        append(clip);trackFilter=StudioSlot.VOICE.name;studioPage="Editar"
                        message="Locución añadida como clip independiente"
                    }finally{temp.delete()}
                }
            },modifier=Modifier.fillMaxWidth()){Text("Añadir locución")}
        }
    } }
    }
    }
    if(studioPage=="Música y FX"){
    Text("Asistente de producción",style=MaterialTheme.typography.titleLarge)
    var bedStyle by rememberSaveable{mutableStateOf(BedStyle.BRIGHT.name)}
    var arrangeConfirm by remember{mutableStateOf(false)}
    Text("Añade fondo instrumental original, entrada y cierre. Conserva todos los clips existentes y activa ducking.")
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){BedStyle.entries.forEach{style->
        FilterChip(selected=bedStyle==style.name,onClick={bedStyle=style.name},enabled=editable,label={Text(style.label)})
    }}
    Button(enabled=editable && settings.extras.size<=26 && (slots[StudioSlot.VOICE]!=null || settings.extras.any{it.slot==StudioSlot.VOICE}),onClick={arrangeConfirm=true},modifier=Modifier.fillMaxWidth()){Text("Preparar acompañamiento del spot")}
    if(arrangeConfirm) AlertDialog(onDismissRequest={arrangeConfirm=false},title={Text("Añadir acompañamiento")},text={Text("Se añadirán tres clips al proyecto. Si ya tienes música o efectos, pueden superponerse; puedes quitar los clips anteriores. La duración de voz no se modifica.")},confirmButton={TextButton(onClick={
        arrangeConfirm=false
        runTask{
            val duration=project.durationSeconds.coerceIn(1,120)
            val snapshot=settings
            val added=withContext(Dispatchers.IO){
                val bed=files.addBed(BedStyle.valueOf(bedStyle),duration)
                val intro=files.addEffect(OriginalSound.CHIME)
                val outro=files.addEffect(OriginalSound.JINGLE)
                listOf(bed.copy(edit=bed.edit.copy(gain=.55f,fadeIn=.15f,fadeOut=.4f)),
                    intro.copy(edit=intro.edit.copy(gain=.35f)),
                    outro.copy(edit=outro.edit.copy(offsetSeconds=(duration-OriginalSound.JINGLE.seconds).coerceAtLeast(0f),gain=.35f)))
            }
            extraInfo=extraInfo+withContext(Dispatchers.IO){files.inspectExtra(added)}
            change(snapshot.copy(extras=snapshot.extras+added,ducking=true,enhance=true))
            message="Acompañamiento añadido. Revisa el final de la locución y guarda los ajustes."
        }
    }){Text("Añadir")}},dismissButton={TextButton(onClick={arrangeConfirm=false}){Text("Cancelar")}})
    Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Text("Efectos originales",style=MaterialTheme.typography.titleLarge)
        Text("Sonidos sintetizados localmente. Cada selección añade un clip independiente.")
        OriginalSound.entries.chunked(2).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){row.forEach{kind->
            OutlinedButton(enabled=!busy && !playing && loaded.isSuccess && settings.extras.size<29,onClick={
                runTask{
                    val clip=withContext(Dispatchers.IO){files.addEffect(kind)}
                    extraInfo=extraInfo+withContext(Dispatchers.IO){files.inspectExtra(listOf(clip))}
                    append(clip);message="Efecto agregado: "+kind.label
                }
            },modifier=Modifier.weight(1f)){Text(kind.label,style=MaterialTheme.typography.labelMedium)}
        }}}
    }}

    }
    if(studioPage=="Mezcla"){
    Text("Procesamiento y masterización",style=MaterialTheme.typography.titleLarge)
    Text("Perfil de salida · RMS o LUFS estimado")
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        MasterPreset.entries.forEach{preset->FilterChip(selected=settings.preset==preset,onClick={change(settings.copy(preset=preset))},enabled=editable,label={Text(preset.label)})}
    }
    Option("Protección de picos entre muestras (estimada)",settings.intersampleProtection,editable){change(settings.copy(intersampleProtection=it))}
    Text("Objetivo de sonoridad integrada (no certificado)")
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        listOf<Float?>(null,-23f,-18f,-16f,-14f).forEach{level->FilterChip(selected=settings.loudnessTarget==level,onClick={change(settings.copy(loudnessTarget=level))},enabled=editable,label={Text(level?.let{"${it.toInt()} LUFS"}?:"RMS")})}
    }
    Text("El techo de pico tiene prioridad; si no es posible alcanzar el objetivo, se conserva un nivel inferior.")
    if(settings.preset==MasterPreset.PERIFONEO)Text("Salida mono compatible con altavoces de perifoneo")
    Option("Atenuar ruido en pausas de voz",settings.noiseGate,editable){change(settings.copy(noiseGate=it))}
    Text("Ecualizador y efectos de locución")
    val fx=settings.voiceFx
    Parameter("Graves · 200 Hz",fx.lowDb,-12f..12f,editable,String.format(Locale.US,"%+.1f dB",fx.lowDb)){change(settings.copy(voiceFx=fx.copy(lowDb=it)))}
    Parameter("Presencia · 1.8 kHz",fx.midDb,-12f..12f,editable,String.format(Locale.US,"%+.1f dB",fx.midDb)){change(settings.copy(voiceFx=fx.copy(midDb=it)))}
    Parameter("Brillo · 6.5 kHz",fx.highDb,-12f..12f,editable,String.format(Locale.US,"%+.1f dB",fx.highDb)){change(settings.copy(voiceFx=fx.copy(highDb=it)))}
    Parameter("Eco · 180 ms",fx.echo,0f..0.6f,editable,"${(fx.echo*100).toInt()}%"){change(settings.copy(voiceFx=fx.copy(echo=it)))}
    Parameter("De-esser suave",fx.deEss,0f..1f,editable,"${(fx.deEss*100).toInt()}%"){change(settings.copy(voiceFx=fx.copy(deEss=it)))}
    OutlinedButton(enabled=editable,onClick={change(settings.copy(voiceFx=VoiceFx()))}){Text("Restablecer efectos")}
    var metrics by remember{mutableStateOf<DetailedMetrics?>(null)}
    LaunchedEffect(settings){metrics=null}
    OutlinedButton(enabled=editable && (slots.isNotEmpty()||settings.extras.isNotEmpty()),onClick={
        runTask{
            val snapshot=settings
            metrics=withContext(Dispatchers.IO){
                val job=currentCoroutineContext();val f=files.mix(snapshot,project.durationSeconds){job.ensureActive()}
                WaveSource(f,240).use{w->
                    val meter=AudioMeter();val loudness=LoudnessMeter();val peak=PeakEstimate();var first=0
                    while(first<w.outputFrames){job.ensureActive();val n=minOf(4096,w.outputFrames-first);val x=w.block(first,n);meter.push(x);loudness.push(x);peak.push(x);first+=n}
                    DetailedMetrics(meter.result(),loudness.integrated(),amplitudeDb(peak.peak))
                }
            }
            message="Análisis de mezcla terminado"
        }
    },modifier=Modifier.fillMaxWidth()){Text("Analizar mezcla final")}
    metrics?.let{m->
        Text(String.format(Locale.US,"Pico: %.2f dBFS · RMS: %.2f dBFS",m.signal.peakDb,m.signal.rmsDb))
        Text("Muestras saturadas: "+m.signal.clippedSamples)
        m.estimatedPeakDb?.let{Text(String.format(Locale.US,"Pico entre muestras estimado: %.2f dB",it))}
        Text(m.integratedLufs?.let{String.format(Locale.US,"Sonoridad integrada: %.1f LUFS (experimental)",it)}?:"Sonoridad no medible: silencio o duración inferior a 400 ms")
    }
    Option("Ducking automático",settings.ducking,editable){change(settings.copy(ducking=it))}
    Option("Mejorar voz (pasaaltos + compresión)",settings.enhance,editable){change(settings.copy(enhance=it))}
    }
    if(studioPage=="Exportar"){
    Option("Exportar duración objetivo exacta",settings.exactDuration,editable){change(settings.copy(exactDuration=it))}
    Text("La duración exacta recorta o rellena con silencio; no acelera la voz. Los ajustes se encolan automáticamente; el guardado manual confirma la escritura.")
    Button(enabled=!busy && loaded.isSuccess && (slots.isNotEmpty() || settings.extras.isNotEmpty()),onClick={ exporter.launch("Perifonea-spot.wav") },modifier=Modifier.fillMaxWidth()){ Text("Exportar mezcla WAV") }
    OutlinedButton(enabled=editable&&(slots.isNotEmpty()||settings.extras.isNotEmpty()),onClick={stemsExporter.launch("Perifonea-pistas.zip")},modifier=Modifier.fillMaxWidth()){Text("Exportar pistas separadas ZIP")}
    OutlinedButton(enabled=editable&&(slots.isNotEmpty()||settings.extras.isNotEmpty()),onClick={
        runTask{
            val snapshot=settings
            val shared=withContext(Dispatchers.IO){val job=currentCoroutineContext();files.shareAac(snapshot,project.durationSeconds,aacBitrate){job.ensureActive()}}
            AudioSharing.open(context,shared)
        }
    },modifier=Modifier.fillMaxWidth()){Text("Compartir spot M4A")}
    Text("Calidad AAC")
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        listOf(96000,128000,160000,192000).forEach{b->FilterChip(selected=aacBitrate==b,onClick={aacBitrate=b},enabled=!busy,label={Text("${b/1000} kbps")})}
    }
    Button(enabled=!busy && loaded.isSuccess && (slots.isNotEmpty() || settings.extras.isNotEmpty()),onClick={aacExporter.launch("Perifonea-spot.m4a")},modifier=Modifier.fillMaxWidth()){Text("Exportar AAC / M4A")}
    }
    }
}
@Composable private fun Parameter(label:String,value:Float,range:ClosedFloatingPointRange<Float>,enabled:Boolean,display:String,onChange:(Float)->Unit) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(label,style=MaterialTheme.typography.labelMedium,modifier=Modifier.weight(1f));Text(display,style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)}
    Slider(value=value.coerceIn(range.start,range.endInclusive),onValueChange=onChange,valueRange=range,enabled=enabled)
}
private fun formatSeconds(v:Float)=String.format(Locale.US,"%.2f s",v)
@Composable private fun Option(label:String,value:Boolean,enabled:Boolean,onChange:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
        Text(label,Modifier.weight(1f).padding(end=8.dp),style=MaterialTheme.typography.bodyMedium); Switch(checked=value,onCheckedChange=onChange,enabled=enabled)
    }
}
private data class VisualClip(val id:String,val slot:StudioSlot,val info:SlotInfo,val edit:TrackEdit){
    val duration get()=info.seconds.toFloat()*(edit.trimEnd-edit.trimStart)
}
@Composable private fun Timeline(slots:Map<StudioSlot,SlotInfo>,extraInfo:Map<String,SlotInfo>,settings:StudioSettings,target:Int,zoom:Float,selected:String,enabled:Boolean,cursor:Float,markers:List<Float>,onSelect:(String)->Unit,onCursor:(Float)->Unit,onMove:(String,Float)->Unit){
    val clips=remember(slots,extraInfo,settings){StudioSlot.entries.mapNotNull{s->slots[s]?.let{VisualClip(s.name,s,it,settings.tracks.getValue(s))}}+
        settings.extras.mapNotNull{c->extraInfo[c.assetId]?.let{VisualClip(c.id,c.slot,it,c.edit)}}}
    val span=maxOf(target.toFloat(),clips.maxOfOrNull{it.edit.offsetSeconds+it.duration}?:0f,1f)
    val grid=MaterialTheme.colorScheme.outlineVariant
    val colors=listOf(MaterialTheme.colorScheme.primary,MaterialTheme.colorScheme.tertiary,MaterialTheme.colorScheme.secondary)
    val currentClips by rememberUpdatedState(clips)
    val currentSpan by rememberUpdatedState(span)
    val select by rememberUpdatedState(onSelect)
    val setCursor by rememberUpdatedState(onCursor)
    val move by rememberUpdatedState(onMove)
    var dragging by remember{mutableStateOf("")}
    var dragSeconds by remember{mutableFloatStateOf(0f)}
    fun hit(at:Offset,width:Float,height:Float):VisualClip?{
        val row=(at.y/(height/3f)).toInt().coerceIn(0,2)
        val time=at.x/width*currentSpan
        return currentClips.asReversed().firstOrNull{it.slot.ordinal==row && time>=it.edit.offsetSeconds && time<=it.edit.offsetSeconds+it.duration}
    }
    Row(Modifier.fillMaxWidth().testTag("studio_timeline")){
        Column(Modifier.width(58.dp)){
            Box(Modifier.height(24.dp))
            StudioSlot.entries.forEach{slot->Box(Modifier.fillMaxWidth().height(48.dp),contentAlignment=Alignment.CenterStart){Text(slot.title,style=MaterialTheme.typography.labelSmall,maxLines=1,overflow=TextOverflow.Ellipsis,color=colors[slot.ordinal])}}
        }
        BoxWithConstraints(Modifier.weight(1f)){
        val contentWidth=maxWidth*zoom
        Column(Modifier.horizontalScroll(rememberScrollState()).width(contentWidth)){
            Row(Modifier.fillMaxWidth().height(24.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text("0 s",style=MaterialTheme.typography.labelSmall);Text(formatSeconds(span/2),style=MaterialTheme.typography.labelSmall);Text(formatSeconds(span),style=MaterialTheme.typography.labelSmall)}
            Canvas(Modifier.fillMaxWidth().height(144.dp)
                .pointerInput(enabled){
                    if(enabled)detectTapGestures{at->setCursor(at.x/size.width*currentSpan);hit(at,size.width.toFloat(),size.height.toFloat())?.let{select(it.id)}}
                }
                .pointerInput(enabled){
                    if(enabled)detectDragGesturesAfterLongPress(
                        onDragStart={at->dragging=hit(at,size.width.toFloat(),size.height.toFloat())?.id.orEmpty();dragSeconds=0f;if(dragging.isNotEmpty())select(dragging)},
                        onDragEnd={if(dragging.isNotEmpty())move(dragging,dragSeconds);dragging="";dragSeconds=0f},
                        onDragCancel={dragging="";dragSeconds=0f}
                    ){change,amount->if(dragging.isNotEmpty()){change.consume();dragSeconds+=amount.x/size.width*currentSpan}}
                }){
                val row=size.height/3f
                for(i in 1..2){val y=row*i;drawLine(grid,Offset(0f,y),Offset(size.width,y),strokeWidth=1.dp.toPx())}
                for(i in 0..8){val x=size.width*i/8;drawLine(grid,Offset(x,0f),Offset(x,size.height),strokeWidth=1.dp.toPx())}
                for(c in clips){
                    val t=c.edit
                    val offset=if(dragging==c.id)(t.offsetSeconds+dragSeconds).coerceIn(0f,120f)else t.offsetSeconds
                    val x=size.width*offset/span;val w=size.width*c.duration/span;val y=c.slot.ordinal*row
                    val color=colors[c.slot.ordinal].copy(alpha=if(t.muted).25f else .9f)
                    drawRect(color.copy(alpha=.26f),Offset(x,y+2.dp.toPx()),Size(w.coerceAtLeast(1f),row-4.dp.toPx()))
                    val peaks=c.info.peaks
                    if(peaks.isEmpty())continue
                    val from=(peaks.size*t.trimStart).toInt().coerceIn(0,peaks.lastIndex)
                    val to=(peaks.size*t.trimEnd).toInt().coerceIn(from+1,peaks.size)
                    for(i in from until to){val px=x+(i-from+.5f)*w/(to-from);val h=peaks[i]*row*.43f;drawLine(color,Offset(px,y+row/2-h),Offset(px,y+row/2+h),strokeWidth=1.5.dp.toPx())}
                    if(c.id==selected)drawRect(Color.White,Offset(x,y+2.dp.toPx()),Size(w.coerceAtLeast(1f),row-4.dp.toPx()),style=Stroke(1.5.dp.toPx()))
                }
                markers.filter{it<=span}.forEach{m->val x=size.width*m/span;drawLine(Color(0xFFFFC66B),Offset(x,0f),Offset(x,size.height),strokeWidth=1.dp.toPx())}
                if(cursor<=span){val x=size.width*cursor/span;drawLine(Color.White,Offset(x,0f),Offset(x,size.height),strokeWidth=2.dp.toPx())}
            }
        }
    }
    }
}

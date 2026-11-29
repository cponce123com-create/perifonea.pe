package pe.perifonea.app
import android.net.Uri
import android.provider.OpenableColumns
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
import androidx.media3.common.MediaItem
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.activity.ComponentActivity

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable fun LibraryScreen(onChoose:((LibraryItem)->Unit)?=null){
    val context=LocalContext.current
    val library=remember{AudioLibrary(context)}
    val scope=rememberCoroutineScope()
    val player=remember{ExoPlayer.Builder(context).build().apply{setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),true)}}
    var items by remember{mutableStateOf<List<LibraryItem>>(emptyList())}
    var query by rememberSaveable{mutableStateOf("")}
    var category by rememberSaveable{mutableStateOf("Todos")}
    var importCategory by rememberSaveable{mutableStateOf("Música")}
    var busy by remember{mutableStateOf(false)}
    var message by remember{mutableStateOf("")}
    var editing by remember{mutableStateOf<LibraryItem?>(null)}
    var deleting by remember{mutableStateOf<LibraryItem?>(null)}
    var editName by remember{mutableStateOf("")}
    var editCategory by remember{mutableStateOf("Efectos")}
    fun task(action:suspend()->Unit){if(busy)return;busy=true;scope.launch{try{action()}catch(e:CancellationException){throw e}catch(e:Exception){message=e.localizedMessage?:"Error de fonoteca"}finally{busy=false}}}
    DisposableEffect(player){
        val activity=context as? ComponentActivity
        val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_STOP)player.pause()}
        activity?.lifecycle?.addObserver(observer)
        onDispose{activity?.lifecycle?.removeObserver(observer);player.release()}
    }
    LaunchedEffect(library){task{items=withContext(Dispatchers.IO){library.list()}}}
    val importer=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)task{
            val item=withContext(Dispatchers.IO){
                val name=context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0)else null}?: "Audio importado"
                library.add(uri,name,importCategory)
            }
            items=withContext(Dispatchers.IO){library.list()};message="Guardado: "+item.title
        }
    }
    Text("Fonoteca",style=MaterialTheme.typography.headlineSmall)
    OutlinedTextField(query,{query=it},label={Text("Buscar sonidos y música")},singleLine=true,modifier=Modifier.fillMaxWidth())
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        listOf("Todos","Música","Efectos","Locución","Favoritos").forEach{c->FilterChip(selected=category==c,onClick={category=c},label={Text(c)})}
    }
    Text("Importar a categoría")
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        listOf("Música","Efectos","Locución").forEach{c->FilterChip(selected=importCategory==c,onClick={importCategory=c},label={Text(c)})}
    }
    Button(enabled=!busy,onClick={importer.launch(arrayOf("audio/*","video/*","application/octet-stream"))},modifier=Modifier.fillMaxWidth()){Text("Importar audio o video local")}
    OutlinedButton(onClick={player.stop()},modifier=Modifier.fillMaxWidth()){Text("Detener escucha")}
    val filtered=items.filter{(category=="Todos"||category=="Favoritos"&&it.favorite||category==it.category)&&it.title.contains(query.trim(),ignoreCase=true)}
    if(filtered.isEmpty()&&!busy)Text("No hay resultados")
    Text("${filtered.size} de ${items.size} recursos")
    filtered.forEach{item->
        Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
            Text(item.title,style=MaterialTheme.typography.titleMedium);Text(item.category)
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                TextButton(enabled=!busy,onClick={task{
                    val file=withContext(Dispatchers.IO){library.materialize(item)}
                    player.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)));player.prepare();player.play()
                    message="Escuchando "+item.title
                }}){Text("Escuchar")}
                TextButton(enabled=!busy,onClick={task{withContext(Dispatchers.IO){library.favorite(item)};items=withContext(Dispatchers.IO){library.list()}}}){Text(if(item.favorite)"★" else "☆")}
                if(onChoose!=null)TextButton(enabled=!busy,onClick={player.stop();onChoose(item)}){Text("Añadir")}
                else if(!item.id.startsWith("fx_")&&!item.id.startsWith("bed_"))TextButton(enabled=!busy,onClick={editing=item;editName=item.title;editCategory=item.category}){Text("Editar")}
            }
        }}
    }
    editing?.let{item->AlertDialog(onDismissRequest={editing=null},title={Text("Editar recurso")},text={
        Column{OutlinedTextField(editName,{editName=it},label={Text("Nombre")});listOf("Música","Efectos","Locución").forEach{c->FilterChip(selected=editCategory==c,onClick={editCategory=c},label={Text(c)})}}
    },confirmButton={TextButton(enabled=editName.isNotBlank(),onClick={val title=editName;val cat=editCategory;editing=null;task{withContext(Dispatchers.IO){library.rename(item,title,cat)};items=withContext(Dispatchers.IO){library.list()}}}){Text("Guardar")}},dismissButton={TextButton(onClick={editing=null;deleting=item}){Text("Eliminar")}})}
    deleting?.let{item->AlertDialog(onDismissRequest={deleting=null},title={Text("Quitar de fonoteca")},text={Text("No elimina copias ya incorporadas en proyectos.")},confirmButton={TextButton(onClick={deleting=null;player.stop();task{withContext(Dispatchers.IO){library.remove(item)};items=withContext(Dispatchers.IO){library.list()}}}){Text("Eliminar")}},dismissButton={TextButton(onClick={deleting=null}){Text("Cancelar")}})}
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(message.isNotBlank())Text(message)
}

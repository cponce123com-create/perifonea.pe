package pe.perifonea.app
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.NonCancellable
import pe.perifonea.model.Project

@Composable fun ArchiveControls(projects:List<Project>,onRestore:suspend(Project)->Boolean){
    val context=LocalContext.current;val archive=remember{ProjectArchive(context.applicationContext)}
    val scope=rememberCoroutineScope()
    var selected by rememberSaveable{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var message by remember{mutableStateOf("")}
    val latestRestore by rememberUpdatedState(onRestore)
    fun task(action:suspend()->Unit){if(busy)return;busy=true;scope.launch{try{action()}catch(e:CancellationException){throw e}catch(e:Exception){message=e.localizedMessage?:"Error de respaldo"}finally{busy=false}}}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")){uri->
        if(uri!=null)task{
            val project=requireNotNull(projects.firstOrNull{it.id==selected}){"Proyecto no disponible"}
            withContext(Dispatchers.IO){val job=currentCoroutineContext();archive.export(project,uri){job.ensureActive()}};message="Respaldo exportado"
        }
    }
    val restore=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)task{
            var restored:Project?=null;var committed=false
            try{
                withContext(Dispatchers.IO){val job=currentCoroutineContext();restored=archive.restore(uri){job.ensureActive()}}
                val project=requireNotNull(restored)
                if(latestRestore(project)){committed=true;withContext(Dispatchers.IO){archive.confirmRestored(project)};message="Proyecto restaurado como copia: "+project.title}
                else message="No se pudo guardar el proyecto restaurado"
            }finally{
                if(!committed)restored?.let{project->withContext(NonCancellable+Dispatchers.IO){
                    // A disk commit may finish even when the UI coroutine is cancelled.
                    // Never delete a catalogued project; leave ambiguous copies for recovery.
                    val catalog=runCatching{ProjectStore(context.applicationContext).load()}.getOrNull()
                    if(catalog!=null){if(catalog.any{it.id==project.id})archive.confirmRestored(project) else archive.discardRestored(project)}
                }}
            }
        }
    }
    Text("Copias de seguridad",style=MaterialTheme.typography.headlineSmall)
    Text("Incluye guion, ajustes y audios referenciados. La restauración crea un proyecto nuevo.")
    projects.forEach{project->FilterChip(selected=selected==project.id,onClick={selected=project.id},enabled=!busy,label={Text(project.title)})}
    Button(enabled=!busy&&projects.any{it.id==selected},onClick={export.launch("Perifonea-proyecto.zip")},modifier=Modifier.fillMaxWidth()){Text("Exportar proyecto ZIP")}
    OutlinedButton(enabled=!busy,onClick={restore.launch(arrayOf("application/zip","application/octet-stream","application/x-zip-compressed"))},modifier=Modifier.fillMaxWidth()){Text("Restaurar proyecto ZIP")}
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(message.isNotBlank())Text(message)
}

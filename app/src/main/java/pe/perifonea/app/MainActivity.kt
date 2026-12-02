package pe.perifonea.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import pe.perifonea.model.Project
import pe.perifonea.spot.SpotBrief
import pe.perifonea.spot.SpotWriter
import pe.perifonea.spot.SpotStyle
import androidx.compose.foundation.horizontalScroll
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = ProjectStore(applicationContext)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary=Color(0xFFFFA47B),onPrimary=Color(0xFF30160D),primaryContainer=Color(0xFF3D261E),onPrimaryContainer=Color(0xFFFFDBC9),secondary=Color(0xFF80D3C7),secondaryContainer=Color(0xFF253D40),onSecondaryContainer=Color(0xFFB7F1E8),tertiary=Color(0xFFB7B4F4),background=Color(0xFF0E1218),surface=Color(0xFF151B24),surfaceVariant=Color(0xFF27303C),surfaceContainer=Color(0xFF1D2530),surfaceContainerHigh=Color(0xFF242D39),outline=Color(0xFF657080))) { Perifonea(store) } }
    }
}

@Composable
private fun Perifonea(store: ProjectStore) {
    val context=LocalContext.current
    var loadState by remember(store){mutableStateOf<Result<List<Project>>?>(null)}
    LaunchedEffect(store){loadState=withContext(Dispatchers.IO){runCatching{store.load()}}}
    val loaded=loadState
    if(loaded==null){Box(Modifier.fillMaxSize(),contentAlignment=androidx.compose.ui.Alignment.Center){CircularProgressIndicator()};return}
    val catalogScope=rememberCoroutineScope()
    var catalogBusy by remember{mutableStateOf(false)}
    LaunchedEffect(loaded){loaded.getOrNull()?.let{catalog->withContext(kotlinx.coroutines.Dispatchers.IO){runCatching{ProjectArchive(context.applicationContext).cleanupInterruptedRestores(catalog.map{it.id}.toSet())}}}}
    var projects by remember { mutableStateOf(loaded.getOrDefault(emptyList())) }
    var tab by rememberSaveable { mutableStateOf("Inicio") }
    var name by rememberSaveable { mutableStateOf("") }
    var offer by rememberSaveable { mutableStateOf("") }
    var seconds by rememberSaveable { mutableIntStateOf(30) }
    var script by rememberSaveable { mutableStateOf("") }
    var style by rememberSaveable{mutableStateOf(SpotStyle.COMMERCIAL.name)}
    var contact by rememberSaveable{mutableStateOf("")}
    var slogan by rememberSaveable{mutableStateOf("")}
    var projectQuery by rememberSaveable{mutableStateOf("")}
    var activeId by rememberSaveable { mutableStateOf<String?>(null) }
    var notice by rememberSaveable { mutableStateOf("") }
    var clientId by rememberSaveable{mutableStateOf<String?>(null)}
    val configuration=LocalConfiguration.current
    val wide=configuration.screenWidthDp>=700 || (configuration.screenHeightDp<480 && configuration.screenWidthDp>=480)
    var studioBusy by remember{mutableStateOf(false)}
    var removing by remember { mutableStateOf<Project?>(null) }
    val tabs=listOf("Inicio","Crear","Proyectos","Estudio","Más")
    val tools=listOf("Pads","Fonoteca","Perifoneo","Clientes","Audio","Respaldo")
    fun selected(item:String)=tab==item || item=="Más" && tab in tools
    fun symbol(item:String)=when(item){"Inicio"->"⌂";"Crear"->"+";"Estudio"->"♫";"Más"->"▦";else->"▤"}
    fun open(item:String){if(studioBusy||catalogBusy)return;tab=item;notice=""}
    BackHandler(enabled=studioBusy || catalogBusy || tab!="Inicio"){if(!studioBusy&&!catalogBusy)open(if(tab in tools)"Más" else "Inicio")}
    fun newProject(){activeId=null;clientId=null;name="";offer="";script="";contact="";slogan="";seconds=30;style=SpotStyle.COMMERCIAL.name;tab="Crear"}
    fun editProject(p:Project){activeId=p.id;clientId=p.clientId;name=p.title;offer=p.offer;script=p.script;seconds=p.durationSeconds;contact=p.contact;slogan=p.slogan;style=SpotStyle.entries.firstOrNull{it.name==p.style}?.name?:SpotStyle.COMMERCIAL.name;tab="Crear";notice=""}
    Scaffold(bottomBar = {
        if(!wide)NavigationBar{tabs.forEach{item->NavigationBarItem(selected=selected(item),enabled=!studioBusy&&!catalogBusy,onClick={open(item)},icon={Text(symbol(item),fontSize=20.sp)},label={Text(item,maxLines=1,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)})}}
    }) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)){
        if(wide)NavigationRail{tabs.forEach{item->NavigationRailItem(selected=selected(item),enabled=!studioBusy&&!catalogBusy,onClick={open(item)},icon={Text(symbol(item),fontSize=20.sp)},label={Text(item,maxLines=1,style=MaterialTheme.typography.labelSmall)})}}
        val pageScroll=rememberScrollState()
        LaunchedEffect(tab){pageScroll.scrollTo(0)}
        val studioActive=tab=="Estudio" && projects.any{it.id==activeId}
        Column(Modifier.weight(1f).fillMaxHeight().then(if(studioActive)Modifier else Modifier.verticalScroll(pageScroll)).padding(if(wide)24.dp else 12.dp), verticalArrangement=Arrangement.spacedBy(10.dp)){
            if(tab=="Inicio"){Text("PERIFONEA.PE",style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.primary);Text("Tu estudio de publicidad",style=MaterialTheme.typography.bodyMedium)}
            if(catalogBusy)LinearProgressIndicator(Modifier.fillMaxWidth())
            if (loaded.isFailure) Text("No se pudo leer el almacenamiento. Guardado deshabilitado para proteger tus datos.", color = MaterialTheme.colorScheme.error)
            when(tab) {
                "Inicio" -> {
                    Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)){
                        Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                            Text("Estudio de publicidad móvil",style=MaterialTheme.typography.headlineSmall)
                            Text("Graba, mezcla y difunde tu negocio sin depender de internet.")
                            Button(onClick={newProject()},modifier=Modifier.fillMaxWidth()){Text("Crear nuevo spot")}
                        }
                    }
                    Text("Acceso rápido",style=MaterialTheme.typography.titleLarge)
                    listOf(listOf("Estudio","Fonoteca"),listOf("Perifoneo","Pads"),listOf("Clientes","Audio")).forEach{row->
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            row.forEach{item->Card(onClick={open(item)},modifier=Modifier.weight(1f)){
                                Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                                    Text(item,style=MaterialTheme.typography.titleMedium)
                                    Text(when(item){"Estudio"->"Editar y mezclar";"Fonoteca"->"Música y efectos";"Perifoneo"->"Listas y difusión";"Pads"->"Cartuchera";"Clientes"->"Identidad comercial";else->"Convertir y analizar"},style=MaterialTheme.typography.bodySmall)
                                }
                            }}
                        }
                    }
                    OutlinedButton(onClick={activeId=null;clientId=null;name="Marcianos Gómez";offer="Marcianos gourmet de fruta a S/ 2.50";contact="";slogan="¡Un sabor de otro planeta!";seconds=30;style=SpotStyle.TROPICAL.name;script=SpotWriter.draft(SpotBrief(name,offer,seconds,SpotStyle.TROPICAL,slogan=slogan));tab="Crear"},modifier=Modifier.fillMaxWidth().testTag("demo_spot")){Text("Probar ejemplo de spot")}
                    OutlinedButton(onClick = { tab = "Proyectos" }, modifier = Modifier.fillMaxWidth()) { Text("Mis proyectos (${projects.size})") }
                }
                "Crear" -> {
                    Text(if(activeId == null) "Nuevo spot" else "Editar proyecto", style = MaterialTheme.typography.headlineSmall)
                    OutlinedTextField(value = name,onValueChange = { name = it.take(Project.MAX_TITLE) },label = { Text("Negocio") },modifier = Modifier.fillMaxWidth().testTag("brief_business"),singleLine = true)
                    OutlinedTextField(value = offer,onValueChange = { offer = it.take(10000) },label = { Text("Producto o promoción") },modifier = Modifier.fillMaxWidth().testTag("brief_offer"))
                    OutlinedTextField(contact,{contact=it.take(2000)},label={Text("Contacto o llamada a la acción (opcional)")},modifier=Modifier.fillMaxWidth())
                    OutlinedTextField(slogan,{slogan=it.take(2000)},label={Text("Eslogan (opcional)")},modifier=Modifier.fillMaxWidth())
                    Text("Estilo publicitario")
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        SpotStyle.entries.forEach{s->FilterChip(selected=style==s.name,onClick={style=s.name},label={Text(s.label)})}
                    }
                    Text("Duración objetivo")
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(15,30,45,60).forEach { n ->
                        FilterChip(selected = seconds == n,onClick = { seconds = n },label = { Text("${n}s") })
                    } }
                    Button(enabled = name.isNotBlank() && offer.isNotBlank(), onClick = { script = SpotWriter.draft(SpotBrief(name,offer,seconds,SpotStyle.valueOf(style),contact,slogan)).take(Project.MAX_SCRIPT); notice = "Borrador por plantilla; ajusta la duración al grabar." },modifier = Modifier.fillMaxWidth()) { Text("Generar borrador") }
                    OutlinedTextField(value = script,onValueChange = { script = it.take(Project.MAX_SCRIPT) },label = { Text("Guion editable") },modifier = Modifier.fillMaxWidth().testTag("brief_script"),minLines = 4)
                    if(script.isNotBlank()){
                        val estimate=SpotWriter.estimateSeconds(pe.perifonea.spot.SpanishSpeech.normalize(script)).toInt()
                        Text("Duración estimada: $estimate s · depende de la voz y sus pausas")
                    }
                    Button(enabled = !catalogBusy && loaded.isSuccess && name.isNotBlank() && script.isNotBlank(),onClick = {
                        val id = activeId ?: UUID.randomUUID().toString()
                        val p = Project(id,name.trim(),script,seconds,offer=offer.trim(),contact=contact.trim(),slogan=slogan.trim(),style=style,clientId=clientId)
                        val next = listOf(p) + projects.filterNot { it.id == id }
                        catalogBusy=true
                        catalogScope.launch{
                            try{if(withContext(Dispatchers.IO){store.save(next)}){projects=next;activeId=id;tab="Estudio";notice="Proyecto guardado"}else notice="No se pudo guardar"}
                            catch(e:Exception){if(e is kotlinx.coroutines.CancellationException)throw e;notice="No se pudo guardar"}finally{catalogBusy=false}
                        }
                    },modifier = Modifier.fillMaxWidth().testTag("brief_save")) { Text("Guardar proyecto") }
                }
                "Más" -> {
                    Text("Herramientas",style=MaterialTheme.typography.headlineSmall)
                    listOf("Fonoteca","Pads","Perifoneo","Clientes","Audio","Respaldo").forEach{tool->OutlinedButton(onClick={tab=tool},modifier=Modifier.fillMaxWidth()){Text(tool)}}
                }
                "Audio" -> ToolsScreen()
                "Respaldo" -> ArchiveControls(projects){restored->
                    if(loaded.isFailure||catalogBusy)false else{
                        catalogBusy=true
                        try{
                            val next=listOf(restored)+projects
                            if(withContext(Dispatchers.IO){store.save(next)}){projects=next;true}else false
                        }finally{catalogBusy=false}
                    }
                }
                "Fonoteca" -> LibraryScreen()
                "Pads" -> SoundboardScreen()
                "Perifoneo" -> BroadcastScreen()
                "Clientes" -> ClientsScreen{client->
                    activeId=null;clientId=client.id;name=client.name.take(Project.MAX_TITLE);offer=client.offer;contact=client.contact;slogan=client.slogan;script="";seconds=30;style=SpotStyle.COMMERCIAL.name;tab="Crear"
                }
                "Estudio" -> {
                    val project = projects.firstOrNull { it.id == activeId }
                    if (project == null) {
                        Text("Selecciona o crea un proyecto para empezar.")
                        projects.forEach { p -> OutlinedButton(onClick = { activeId = p.id }) { Text(p.title) } }
                        Button(onClick = { newProject() }) { Text("Crear proyecto") }
                    } else {
                        key(project.id) { StudioScreen(project){studioBusy=it} }
                    }
                }
                "Proyectos" -> {
                    Text("Mis proyectos",style = MaterialTheme.typography.headlineSmall)
                    if(projects.isEmpty()) Text("Todavía no hay proyectos.")
                    OutlinedTextField(projectQuery,{projectQuery=it},label={Text("Buscar proyectos")},singleLine=true,modifier=Modifier.fillMaxWidth())
                    val matching=projects.filter{it.title.contains(projectQuery,true)||it.script.contains(projectQuery,true)}
                    Text("${matching.size} proyectos",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    if(matching.isEmpty()&&projects.isNotEmpty())Text("No hay resultados para tu búsqueda.")
                    removing?.let{p->AlertDialog(onDismissRequest={removing=null},title={Text("Eliminar proyecto")},text={Text("Se eliminarán "+p.title+" y sus grabaciones.")},dismissButton={TextButton(onClick={removing=null}){Text("Cancelar")}},confirmButton={
                        TextButton(enabled=!catalogBusy&&!studioBusy,onClick={
                            if(catalogBusy||studioBusy)return@TextButton
                            removing=null;catalogBusy=true
                            catalogScope.launch{
                                try{
                                    val result=withContext(Dispatchers.IO){store.deleteProject(p.id)}
                                    projects=result.first
                                    if(activeId==p.id){newProject();tab="Proyectos"}
                                    notice=if(result.second)"Proyecto eliminado" else "Proyecto retirado del catálogo. Quedaron datos pendientes de borrar."
                                }catch(e:kotlinx.coroutines.CancellationException){throw e}
                                catch(e:Exception){notice="No se pudo eliminar el proyecto"}
                                finally{catalogBusy=false}
                            }
                        }){Text("Eliminar")}
                    })}
                    matching.forEach { p -> Card(modifier=Modifier.fillMaxWidth()){
                        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                            Text(p.title,style=MaterialTheme.typography.titleMedium,maxLines=2,overflow=TextOverflow.Ellipsis)
                            Text("Objetivo: ${p.durationSeconds} s",style=MaterialTheme.typography.labelMedium)
                            Text(p.script,maxLines=2,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.bodySmall)
                            TextButton(enabled=!studioBusy&&!catalogBusy,onClick={removing=p}){Text("Eliminar")}
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                OutlinedButton(enabled=!catalogBusy,onClick={editProject(p)},modifier=Modifier.weight(1f)){Text("Editar guion")}
                                Button(enabled=!catalogBusy,onClick={activeId=p.id;tab="Estudio";notice=""},modifier=Modifier.weight(1f)){Text("Estudio")}
                            }
                        }
                    }} 
                }
            }
            if (notice.isNotEmpty() && !studioActive) Text(notice,style=MaterialTheme.typography.bodySmall)
        }
        }
    }
}

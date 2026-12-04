package pe.perifonea.app

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import pe.perifonea.spot.SpanishSpeech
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
        if(!wide)NavigationBar{tabs.forEach{item->NavigationBarItem(selected=selected(item),enabled=!studioBusy&&!catalogBusy,onClick={open(item)},icon={Text(symbol(item),modifier=Modifier.clearAndSetSemantics{},fontSize=20.sp)},label={Text(stringResource(navigationLabels.getValue(item)),maxLines=1,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)})}}
    }) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)){
        if(wide)NavigationRail{tabs.forEach{item->NavigationRailItem(selected=selected(item),enabled=!studioBusy&&!catalogBusy,onClick={open(item)},icon={Text(symbol(item),modifier=Modifier.clearAndSetSemantics{},fontSize=20.sp)},label={Text(stringResource(navigationLabels.getValue(item)),maxLines=1,style=MaterialTheme.typography.labelSmall)})}}
        val pageScroll=rememberScrollState()
        LaunchedEffect(tab){pageScroll.scrollTo(0)}
        val studioActive=tab=="Estudio" && projects.any{it.id==activeId}
        Column(Modifier.weight(1f).fillMaxHeight().then(if(studioActive)Modifier else Modifier.verticalScroll(pageScroll)).padding(if(wide)24.dp else 12.dp), verticalArrangement=Arrangement.spacedBy(10.dp)){
            if(tab=="Inicio"){Text(stringResource(R.string.main_perifonea_pe),style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.primary);Text(stringResource(R.string.main_tu_estudio_de_publicidad),style=MaterialTheme.typography.bodyMedium)}
            if(catalogBusy)LinearProgressIndicator(Modifier.fillMaxWidth())
            if (loaded.isFailure) Text(stringResource(R.string.main_no_se_pudo_leer_el_almacenamiento_guardado_deshabilitado_para_pr), color = MaterialTheme.colorScheme.error)
            when(tab) {
                "Inicio" -> {
                        ProjectHomeCard(
                            project = projects.firstOrNull { it.id == activeId } ?: projects.firstOrNull(),
                            onCreate = { newProject() },
                            onResume = { project ->
                                activeId = project.id
                                open("Estudio")
                            },
                        )
                    Text(stringResource(R.string.main_acceso_rapido),style=MaterialTheme.typography.titleLarge)
                    listOf(listOf("Estudio","Fonoteca"),listOf("Perifoneo","Pads"),listOf("Clientes","Audio")).forEach{row->
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            row.forEach{item->Card(onClick={open(item)},modifier=Modifier.weight(1f)){
                                Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                                    Text(stringResource(navigationLabels.getValue(item)),style=MaterialTheme.typography.titleMedium)
                                    Text(stringResource(when(item){"Estudio"->R.string.nav_editar_y_mezclar;"Fonoteca"->R.string.nav_musica_y_efectos;"Perifoneo"->R.string.nav_listas_y_difusion;"Pads"->R.string.nav_cartuchera;"Clientes"->R.string.nav_identidad_comercial;else->R.string.nav_convertir_y_analizar}),style=MaterialTheme.typography.bodySmall)
                                }
                            }}
                        }
                    }
                    OutlinedButton(onClick={activeId=null;clientId=null;name="Marcianos Gómez";offer="Marcianos gourmet de fruta a S/ 2.50";contact="";slogan="¡Un sabor de otro planeta!";seconds=30;style=SpotStyle.TROPICAL.name;script=SpotWriter.draft(SpotBrief(name,offer,seconds,SpotStyle.TROPICAL,slogan=slogan));tab="Crear"},modifier=Modifier.fillMaxWidth().testTag("demo_spot")){Text(stringResource(R.string.main_probar_ejemplo_de_spot))}
                    OutlinedButton(onClick = { tab = "Proyectos" }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.main_project_total,projects.size)) }
                }
                "Crear" -> {
                    Text(stringResource(if(activeId == null) R.string.nav_nuevo_spot else R.string.nav_editar_proyecto), style = MaterialTheme.typography.headlineSmall)
                    OutlinedTextField(value = name,onValueChange = { name = it.take(Project.MAX_TITLE) },label = { Text(stringResource(R.string.main_negocio)) },modifier = Modifier.fillMaxWidth().testTag("brief_business"),singleLine = true)
                    OutlinedTextField(value = offer,onValueChange = { offer = it.take(10000) },label = { Text(stringResource(R.string.main_producto_o_promocion)) },modifier = Modifier.fillMaxWidth().testTag("brief_offer"))
                    OutlinedTextField(contact,{contact=it.take(2000)},label={Text(stringResource(R.string.main_contacto_o_llamada_a_la_accion_opcional))},modifier=Modifier.fillMaxWidth())
                    OutlinedTextField(slogan,{slogan=it.take(2000)},label={Text(stringResource(R.string.main_eslogan_opcional))},modifier=Modifier.fillMaxWidth())
                    Text(stringResource(R.string.main_estilo_publicitario))
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        SpotStyle.entries.forEach{s->FilterChip(selected=style==s.name,onClick={style=s.name},label={Text(s.label)})}
                    }
                    Text(stringResource(R.string.main_duracion_objetivo))
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(15,30,45,60).forEach { n ->
                        FilterChip(selected = seconds == n,onClick = { seconds = n },label = { Text(stringResource(R.string.main_seconds,n)) })
                    } }
                        Button(
                            enabled =
                                name.isNotBlank() &&
                                    offer.trim().trimEnd('.', '!', '?').isNotBlank() &&
                                    seconds in listOf(15, 30, 45, 60),
                            onClick = {
                                val brief = SpotBrief(name, offer, seconds, SpotStyle.valueOf(style), contact, slogan)
                                script = SpotWriter.draft(brief).take(Project.MAX_SCRIPT)
                                notice = "Borrador por plantilla; ajusta la duración al grabar."
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.main_generar_borrador)) }
                    OutlinedTextField(value = script,onValueChange = { script = it.take(Project.MAX_SCRIPT) },label = { Text(stringResource(R.string.main_guion_editable)) },modifier = Modifier.fillMaxWidth().testTag("brief_script"),minLines = 4)
                    if(script.isNotBlank()){
                            val estimate =
                                remember(script) {
                                    val normalized = SpanishSpeech.normalize(script)
                                    SpotWriter.estimateSeconds(normalized).toInt()
                                }
                        Text(stringResource(R.string.main_estimate,estimate))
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
                    },modifier = Modifier.fillMaxWidth().testTag("brief_save")) { Text(stringResource(R.string.main_guardar_proyecto)) }
                }
                "Más" -> {
                    Text(stringResource(R.string.main_herramientas),style=MaterialTheme.typography.headlineSmall)
                    listOf("Fonoteca","Pads","Perifoneo","Clientes","Audio","Respaldo").forEach{tool->OutlinedButton(onClick={tab=tool},modifier=Modifier.fillMaxWidth()){Text(stringResource(navigationLabels.getValue(tool)))}}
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
                        Text(stringResource(R.string.main_selecciona_o_crea_un_proyecto_para_empezar))
                        projects.forEach { p -> OutlinedButton(onClick = { activeId = p.id }) { Text(p.title) } }
                        Button(onClick = { newProject() }) { Text(stringResource(R.string.main_crear_proyecto)) }
                    } else {
                        key(project.id) { StudioScreen(project){studioBusy=it} }
                    }
                }
                "Proyectos" -> {
                    Text(stringResource(R.string.main_mis_proyectos),style = MaterialTheme.typography.headlineSmall)
                    if(projects.isEmpty()) Text(stringResource(R.string.main_todavia_no_hay_proyectos))
                    OutlinedTextField(projectQuery,{projectQuery=it},label={Text(stringResource(R.string.main_buscar_proyectos))},singleLine=true,modifier=Modifier.fillMaxWidth())
                    val matching=projects.filter{it.title.contains(projectQuery,true)||it.script.contains(projectQuery,true)}
                    Text(stringResource(R.string.main_project_count,matching.size),style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    if(matching.isEmpty()&&projects.isNotEmpty())Text(stringResource(R.string.main_no_hay_resultados_para_tu_busqueda))
                    removing?.let{p->AlertDialog(onDismissRequest={removing=null},title={Text(stringResource(R.string.main_eliminar_proyecto))},text={Text(stringResource(R.string.main_delete_warning,p.title))},dismissButton={TextButton(onClick={removing=null}){Text(stringResource(R.string.main_cancelar))}},confirmButton={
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
                        }){Text(stringResource(R.string.main_eliminar))}
                    })}
                    matching.forEach { p -> Card(modifier=Modifier.fillMaxWidth()){
                        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                            Text(p.title,style=MaterialTheme.typography.titleMedium,maxLines=2,overflow=TextOverflow.Ellipsis)
                            Text(stringResource(R.string.main_target,p.durationSeconds),style=MaterialTheme.typography.labelMedium)
                            Text(p.script,maxLines=2,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.bodySmall)
                            TextButton(enabled=!studioBusy&&!catalogBusy,onClick={removing=p}){Text(stringResource(R.string.main_eliminar))}
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                OutlinedButton(enabled=!catalogBusy,onClick={editProject(p)},modifier=Modifier.weight(1f)){Text(stringResource(R.string.main_editar_guion))}
                                Button(enabled=!catalogBusy,onClick={activeId=p.id;tab="Estudio";notice=""},modifier=Modifier.weight(1f)){Text(stringResource(R.string.main_estudio))}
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

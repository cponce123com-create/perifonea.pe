package pe.perifonea.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFFF875C), background = Color(0xFF10131D), surface = Color(0xFF1B202D))) { Perifonea(store) } }
    }
}

@Composable
private fun Perifonea(store: ProjectStore) {
    val loaded = remember { runCatching { store.load() } }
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
    Scaffold(bottomBar = {
        NavigationBar { listOf("Inicio","Crear","Proyectos","Estudio","Más").forEach { item ->
            NavigationBarItem(selected = tab == item || item=="Más" && tab in listOf("Pads","Fonoteca","Perifoneo","Clientes","Audio","Respaldo"), onClick = { tab = item; notice = "" }, icon = { Text(when(item) {"Inicio" -> "⌂"; "Crear" -> "+"; "Estudio" -> "♫"; "Más" -> "▦"; else -> "▤"}) }, label = { Text(item) })
        } }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("PERIFONEA.PE", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text("Haz que tu negocio se escuche", style = MaterialTheme.typography.titleMedium)
            if (loaded.isFailure) Text("No se pudo leer el almacenamiento. Guardado deshabilitado para proteger tus datos.", color = MaterialTheme.colorScheme.error)
            when(tab) {
                "Inicio" -> {
                    Text("Estudio de publicidad móvil", style = MaterialTheme.typography.headlineSmall)
                    OutlinedButton(onClick={activeId=null;name="Marcianos Gómez";offer="Marcianos gourmet de fruta a S/ 2.50";contact="";slogan="¡Un sabor de otro planeta!";seconds=30;style=SpotStyle.TROPICAL.name;script=SpotWriter.draft(SpotBrief(name,offer,seconds,SpotStyle.TROPICAL,slogan=slogan));tab="Crear"},modifier=Modifier.fillMaxWidth()){Text("Probar ejemplo de spot")}
                    Text("Crea un guion comercial y guárdalo como proyecto. Funciona sin internet.")
                    Button(onClick = { activeId = null; name = ""; offer = ""; script = ""; contact=""; slogan=""; tab = "Crear" }, modifier = Modifier.fillMaxWidth()) { Text("Nuevo spot") }
                    OutlinedButton(onClick = { tab = "Proyectos" }, modifier = Modifier.fillMaxWidth()) { Text("Mis proyectos (${projects.size})") }
                    Text("Graba, importa WAV y mezcla voz, música y efectos en Estudio.")
                    OutlinedButton(onClick={tab="Pads"},modifier=Modifier.fillMaxWidth()){Text("Cartuchera radial")}
                }
                "Crear" -> {
                    Text(if(activeId == null) "Nuevo spot" else "Editar proyecto", style = MaterialTheme.typography.headlineSmall)
                    OutlinedTextField(value = name,onValueChange = { name = it },label = { Text("Negocio") },modifier = Modifier.fillMaxWidth(),singleLine = true)
                    OutlinedTextField(value = offer,onValueChange = { offer = it },label = { Text("Producto o promoción") },modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(contact,{contact=it},label={Text("Contacto o llamada a la acción (opcional)")},modifier=Modifier.fillMaxWidth())
                    OutlinedTextField(slogan,{slogan=it},label={Text("Eslogan (opcional)")},modifier=Modifier.fillMaxWidth())
                    Text("Estilo publicitario")
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        SpotStyle.entries.forEach{s->FilterChip(selected=style==s.name,onClick={style=s.name},label={Text(s.label)})}
                    }
                    Text("Duración objetivo")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(15,30,45,60).forEach { n ->
                        FilterChip(selected = seconds == n,onClick = { seconds = n },label = { Text("${n}s") })
                    } }
                    Button(enabled = name.isNotBlank() && offer.isNotBlank(), onClick = { script = SpotWriter.draft(SpotBrief(name,offer,seconds,SpotStyle.valueOf(style),contact,slogan)); notice = "Borrador por plantilla; ajusta la duración al grabar." },modifier = Modifier.fillMaxWidth()) { Text("Generar borrador") }
                    OutlinedTextField(value = script,onValueChange = { script = it },label = { Text("Guion editable") },modifier = Modifier.fillMaxWidth(),minLines = 4)
                    if(script.isNotBlank()){
                        val estimate=SpotWriter.estimateSeconds(pe.perifonea.spot.SpanishSpeech.normalize(script)).toInt()
                        Text("Duración estimada: $estimate s · depende de la voz y sus pausas")
                    }
                    Button(enabled = loaded.isSuccess && name.isNotBlank() && script.isNotBlank(),onClick = {
                        val id = activeId ?: UUID.randomUUID().toString()
                        val p = Project(id,name.trim(),script,seconds)
                        val next = listOf(p) + projects.filterNot { it.id == id }
                        if (store.save(next)) { projects = next; activeId = id; tab = "Estudio"; notice = "Proyecto guardado" } else notice = "No se pudo guardar"
                    },modifier = Modifier.fillMaxWidth()) { Text("Guardar proyecto") }
                }
                "Más" -> {
                    Text("Herramientas",style=MaterialTheme.typography.headlineSmall)
                    listOf("Fonoteca","Pads","Perifoneo","Clientes","Audio","Respaldo").forEach{tool->OutlinedButton(onClick={tab=tool},modifier=Modifier.fillMaxWidth()){Text(tool)}}
                }
                "Audio" -> ToolsScreen()
                "Respaldo" -> ArchiveControls(projects){restored->
                    if(loaded.isFailure)false else{
                        val next=listOf(restored)+projects
                        if(store.save(next)){projects=next;true}else false
                    }
                }
                "Fonoteca" -> LibraryScreen()
                "Pads" -> SoundboardScreen()
                "Perifoneo" -> BroadcastScreen()
                "Clientes" -> ClientsScreen{client->
                    activeId=null;name=client.name;offer=client.offer;contact="";slogan="";script="";tab="Crear"
                }
                "Estudio" -> {
                    val project = projects.firstOrNull { it.id == activeId }
                    if (project == null) {
                        Text("Selecciona o crea un proyecto para empezar.")
                        projects.forEach { p -> OutlinedButton(onClick = { activeId = p.id }) { Text(p.title) } }
                        Button(onClick = { activeId = null; name = ""; offer = ""; script = ""; contact=""; slogan=""; tab = "Crear" }) { Text("Crear proyecto") }
                    } else {
                        key(project.id) { StudioScreen(project) }
                    }
                }
                "Proyectos" -> {
                    Text("Mis proyectos",style = MaterialTheme.typography.headlineSmall)
                    if(projects.isEmpty()) Text("Todavía no hay proyectos.")
                    OutlinedTextField(projectQuery,{projectQuery=it},label={Text("Buscar proyectos")},singleLine=true,modifier=Modifier.fillMaxWidth())
                    projects.filter{it.title.contains(projectQuery,true)||it.script.contains(projectQuery,true)}.forEach { p -> Card(onClick = { activeId = p.id; name = p.title; script = p.script; seconds = p.durationSeconds; offer = ""; contact=""; slogan=""; tab = "Crear"; notice = "" },modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) { Text(p.title,style = MaterialTheme.typography.titleLarge); Text("${p.durationSeconds} segundos · Guion"); Text(p.script,maxLines = 2); TextButton(onClick = { activeId = p.id; tab = "Estudio"; notice = "" }) { Text("Abrir estudio") } }
                    } }
                }
            }
            if (notice.isNotEmpty()) Text(notice)
        }
    }
}

package pe.perifonea.app
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ClientProfile(val id:String,val name:String,val offer:String,val slogan:String,val contact:String)
@Composable fun ClientsScreen(onUse:(ClientProfile)->Unit){
    val context=LocalContext.current
    val prefs=remember{context.getSharedPreferences("clients_v1",0)}
    val loaded=remember{runCatching{val rows=JSONArray(prefs.getString("items","[]")?:"[]");(0 until rows.length()).map{val o=rows.getJSONObject(it);ClientProfile(o.getString("id"),o.getString("name"),o.getString("offer"),o.getString("slogan"),o.getString("contact"))}}}
    var clients by remember{mutableStateOf(loaded.getOrDefault(emptyList()))}
    var query by rememberSaveable{mutableStateOf("")}
    var id by rememberSaveable{mutableStateOf("")}
    var name by rememberSaveable{mutableStateOf("")}
    var offer by rememberSaveable{mutableStateOf("")}
    var slogan by rememberSaveable{mutableStateOf("")}
    var contact by rememberSaveable{mutableStateOf("")}
    var message by remember{mutableStateOf("")}
    var removing by remember{mutableStateOf<ClientProfile?>(null)}
    fun save(next:List<ClientProfile>){if(loaded.isFailure)return;val rows=JSONArray();next.forEach{c->rows.put(JSONObject().put("id",c.id).put("name",c.name).put("offer",c.offer).put("slogan",c.slogan).put("contact",c.contact))};if(prefs.edit().putString("items",rows.toString()).commit()){clients=next;message="Guardado"}else message="No se pudo guardar"}
    Text("Clientes e identidad comercial",style=MaterialTheme.typography.headlineSmall)
    if(loaded.isFailure)Text("No se pudieron leer los perfiles. Guardado deshabilitado.")
    OutlinedTextField(name,{name=it},label={Text("Negocio")},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(offer,{offer=it},label={Text("Productos y promociones")},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(slogan,{slogan=it},label={Text("Eslogan")},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(contact,{contact=it},label={Text("Contacto / dirección")},modifier=Modifier.fillMaxWidth())
    Button(enabled=loaded.isSuccess&&name.isNotBlank(),onClick={
        val c=ClientProfile(id.ifBlank{UUID.randomUUID().toString()},name.trim(),offer.trim(),slogan.trim(),contact.trim())
        save(listOf(c)+clients.filterNot{it.id==c.id});id="";name="";offer="";slogan="";contact=""
    },modifier=Modifier.fillMaxWidth()){Text(if(id.isBlank())"Registrar cliente" else "Actualizar cliente")}
    OutlinedTextField(query,{query=it},label={Text("Buscar clientes")},modifier=Modifier.fillMaxWidth())
    clients.filter{it.name.contains(query,ignoreCase=true)}.forEach{c->
        Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
            Text(c.name,style=MaterialTheme.typography.titleMedium);Text(c.offer);Text(c.slogan);Text(c.contact)
            Row{TextButton(onClick={onUse(c.copy(offer=listOf(c.offer,c.slogan,c.contact).filter{it.isNotBlank()}.joinToString(". ")))}){Text("Crear spot")}
                TextButton(onClick={id=c.id;name=c.name;offer=c.offer;slogan=c.slogan;contact=c.contact}){Text("Editar")}
                TextButton(onClick={removing=c}){Text("Eliminar")}}
        }}
    }
    removing?.let{c->AlertDialog(onDismissRequest={removing=null},title={Text("Eliminar perfil")},text={Text(c.name+" · No elimina sus proyectos.")},confirmButton={TextButton(onClick={save(clients.filterNot{it.id==c.id});removing=null}){Text("Eliminar")}},dismissButton={TextButton(onClick={removing=null}){Text("Cancelar")}})}
    if(message.isNotBlank())Text(message)
}

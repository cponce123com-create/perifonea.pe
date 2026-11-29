package pe.perifonea.app
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable fun PronunciationDialog(store:PronunciationStore,onClose:()->Unit){
    val initial=remember{runCatching{store.read()}}
    var items by remember{mutableStateOf(initial.getOrDefault(emptyMap()))}
    var term by remember{mutableStateOf("")};var spoken by remember{mutableStateOf("")}
    var message by remember{mutableStateOf("")}
    fun save(next:Map<String,String>){if(runCatching{store.write(next)}.getOrDefault(false)){items=next;message="Guardado"}else message="No se pudo guardar"}
    AlertDialog(onDismissRequest=onClose,title={Text("Diccionario de pronunciación")},text={
        Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text("Indica cómo debe leer el locutor una marca o palabra. No cambia el guion original.")
            if(initial.isFailure)Text("No se pudo leer el diccionario. Edición deshabilitada.")
            OutlinedTextField(term,{term=it.take(80)},label={Text("Palabra original")})
            OutlinedTextField(spoken,{spoken=it.take(160)},label={Text("Cómo se pronuncia")})
            Button(enabled=initial.isSuccess&&term.isNotBlank()&&spoken.isNotBlank()&&items.size<100,onClick={
                save(items.filterKeys{!it.equals(term.trim(),true)}+(term.trim() to spoken.trim()));term="";spoken=""
            }){Text("Añadir regla")}
            items.forEach{(k,v)->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("$k → $v",Modifier.weight(1f));TextButton(onClick={save(items-k)}){Text("Quitar")}}}
            if(message.isNotBlank())Text(message)
        }
    },confirmButton={TextButton(onClick=onClose){Text("Cerrar")}})
}

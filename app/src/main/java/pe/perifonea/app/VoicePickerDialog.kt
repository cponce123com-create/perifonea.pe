package pe.perifonea.app
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

fun isLatinSpanish(locale:Locale):Boolean = locale.language in setOf("es","spa") && locale.country !in setOf("ES","ESP","GQ","GNQ")
fun isInstalledVoice(voice:Voice):Boolean = !voice.isNetworkConnectionRequired && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in voice.features.orEmpty()
fun voiceLabel(voice:Voice):String = when(voice.locale.country){
    "PE"->"Español · Perú";"MX"->"Español · México";"US"->"Español · Estados Unidos";"ES"->"Español · España";"419",""->"Español · Región no especificada"
    else->voice.locale.displayName
}
@Composable fun VoicePickerDialog(voices:List<Voice>,selected:String,onSelect:(Voice)->Unit,onInstall:()->Unit,onClose:()->Unit){
    var search by remember{mutableStateOf("")}
    val visible=voices.filter{(voiceLabel(it)+" "+it.name).contains(search.trim(),true)}
    AlertDialog(onDismissRequest=onClose,title={Text("Catálogo de voces")},text={
        Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
            OutlinedTextField(search,{search=it},label={Text("Buscar país o voz")},singleLine=true,modifier=Modifier.fillMaxWidth())
            Text("Voces offline declaradas por el motor. El género no está disponible de forma estándar.",style=MaterialTheme.typography.bodySmall)
            Column(Modifier.heightIn(max=330.dp).verticalScroll(rememberScrollState())){
                if(visible.isEmpty())Text("No hay voces disponibles en este catálogo.")
                visible.forEach{v->
                    val installed=isInstalledVoice(v)
                    TextButton(onClick={if(installed)onSelect(v)else onInstall()},modifier=Modifier.fillMaxWidth()){
                        Column(Modifier.weight(1f)){Text(voiceLabel(v));Text(v.name,style=MaterialTheme.typography.bodySmall);Text(if(installed){if(v.name==selected)"Seleccionada" else "Instalada"}else "Requiere descarga",style=MaterialTheme.typography.labelSmall)}
                        if(installed&&v.name==selected)Text("✓")
                    }
                    HorizontalDivider()
                }
            }
        }
    },confirmButton={TextButton(onClick=onInstall){Text("Instalar más voces")}},dismissButton={TextButton(onClick=onClose){Text("Cerrar")}})
}

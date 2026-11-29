package pe.perifonea.app
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable fun NeuralVoicePanel(installed:Set<NeuralVoice>,selected:NeuralVoice?,busy:Boolean,progress:Float?,status:String,onDownload:(NeuralVoice)->Unit,onSelect:(NeuralVoice)->Unit,onRemove:(NeuralVoice)->Unit,onCancel:()->Unit){
    Text("Voces neuronales latinas",style=MaterialTheme.typography.titleMedium)
    Text("${installed.size} de ${NeuralVoice.entries.size} instaladas · uso offline",style=MaterialTheme.typography.bodySmall)
    if(progress!=null)Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
        Text(status,style=MaterialTheme.typography.bodyMedium)
        LinearProgressIndicator(progress={progress.coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())
        Text("${(progress*100).toInt()}%",style=MaterialTheme.typography.labelMedium)
        OutlinedButton(onClick=onCancel,modifier=Modifier.fillMaxWidth()){Text("Cancelar descarga")}
    }}
    NeuralVoice.entries.forEach{v->
        val ready=v in installed
        val active=selected==v
        Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=if(active)MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer)){
            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text(v.label,style=MaterialTheme.typography.titleMedium)
                Text(v.accent+" · "+if(ready)"Instalada" else "${v.bytes/1000000} MB de descarga",style=MaterialTheme.typography.bodySmall)
                if(ready){
                    Button(enabled=!busy&&!active,onClick={onSelect(v)},modifier=Modifier.fillMaxWidth().testTag("voice_select_"+v.name)){Text(if(active)"Voz activa" else "Usar voz")}
                    TextButton(enabled=!busy,onClick={onRemove(v)},modifier=Modifier.align(Alignment.End).testTag("voice_remove_"+v.name)){Text("Eliminar modelo")}
                }else Button(enabled=!busy,onClick={onDownload(v)},modifier=Modifier.fillMaxWidth().testTag("voice_download_"+v.name)){Text("Descargar voz")}
            }
        }
    }
    Text("Modelos Piper · Sherpa-ONNX/eSpeak NG. Descarga una vez; las locuciones se conservan al eliminar un modelo.",style=MaterialTheme.typography.labelSmall)
}

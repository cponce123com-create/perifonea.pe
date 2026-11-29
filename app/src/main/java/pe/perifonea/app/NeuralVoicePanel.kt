package pe.perifonea.app
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable fun NeuralVoicePanel(installed:Set<NeuralVoice>,selected:NeuralVoice?,busy:Boolean,progress:Float?,status:String,onDownload:(NeuralVoice)->Unit,onSelect:(NeuralVoice)->Unit,onRemove:(NeuralVoice)->Unit,onCancel:()->Unit){
    Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text("Voces neuronales latinas",style=MaterialTheme.typography.titleLarge)
        Text("Motor integrado. Descarga una vez y úsala sin conexión. No requiere otra app.",style=MaterialTheme.typography.bodySmall)
        NeuralVoice.entries.forEach{v->
            val ready=v in installed
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                Column(Modifier.weight(1f)){
                    Text(v.label,style=MaterialTheme.typography.titleMedium)
                    Text(v.accent+" · "+if(ready)"Instalada" else "${v.bytes/1000000} MB",style=MaterialTheme.typography.bodySmall)
                }
                if(ready){
                    FilterChip(selected=selected==v,onClick={onSelect(v)},enabled=!busy,label={Text(if(selected==v)"Activa" else "Elegir")})
                    TextButton(enabled=!busy,onClick={onRemove(v)}){Text("Quitar")}
                }else TextButton(enabled=!busy,onClick={onDownload(v)}){Text("Descargar")}
            }
            HorizontalDivider()
        }
        if(progress!=null){LinearProgressIndicator(progress={progress.coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth());Text(status);TextButton(onClick=onCancel){Text("Cancelar descarga")}}
        if(selected!=null)Text("Voz activa: "+selected.label,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
        Text("Modelos Piper de Rhasspy · motor Sherpa-ONNX/eSpeak NG. Consulta los avisos de terceros.",style=MaterialTheme.typography.labelSmall)
    }}
}

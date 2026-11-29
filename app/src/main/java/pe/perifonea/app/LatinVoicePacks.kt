package pe.perifonea.app

import android.os.Build
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class LatinVoicePack(val name:String,val description:String,val file:String){
    val url get()="https://huggingface.co/csukuangfj2/sherpa-onnx-apk/resolve/main/tts-engine-new/2.0.2/"+file
}
object LatinVoicePacks{
    val catalog=listOf(
        LatinVoicePack("Ald","México · modelo de calidad media","sherpa-onnx-2.0.2-arm64-v8a-spa-tts-engine-vits-piper-es_MX-ald-medium.apk"),
        LatinVoicePack("Daniela","Argentina · modelo de calidad alta","sherpa-onnx-2.0.2-arm64-v8a-spa-tts-engine-vits-piper-es_AR-daniela-high.apk")
    )
    fun supported()=Build.SUPPORTED_ABIS.contains("arm64-v8a")
    fun open(context:Context,url:String){context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}
}
@Composable fun LatinVoicePacksDialog(onOpen:(String)->Unit,onClose:()->Unit){
    AlertDialog(onDismissRequest=onClose,title={Text("Voces latinas completas")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("APK oficiales con modelo incluido. No requieren descargar voces dentro de otro catálogo. Instala un motor y vuelve a Perifonea para seleccionarlo.")
            Text("Los paquetes de Sherpa pueden compartir identificador de aplicación: instala uno a la vez.",style=MaterialTheme.typography.bodySmall)
            if(!LatinVoicePacks.supported())Text("Estos paquetes son ARM64. Consulta el catálogo oficial para otra arquitectura.",color=MaterialTheme.colorScheme.error)
            LatinVoicePacks.catalog.forEach{pack->
                Card(Modifier.fillMaxWidth()){Column(Modifier.padding(10.dp)){
                    Text(pack.name,style=MaterialTheme.typography.titleMedium)
                    Text(pack.description,style=MaterialTheme.typography.bodySmall)
                    TextButton(enabled=LatinVoicePacks.supported(),onClick={onOpen(pack.url)}){Text("Descargar APK con voz")}
                }}
            }
            TextButton(onClick={onOpen("https://k2-fsa.github.io/sherpa/onnx/tts/apk-engine.html")}){Text("Catálogo oficial y otras arquitecturas")}
        }
    },confirmButton={TextButton(onClick=onClose){Text("Cerrar")}})
}

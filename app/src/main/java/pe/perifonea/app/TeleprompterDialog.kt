package pe.perifonea.app
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

@Composable fun TeleprompterDialog(script:String,onClose:()->Unit){
    val scroll=rememberScrollState()
    var playing by remember{mutableStateOf(false)}
    var speed by remember{mutableFloatStateOf(25f)}
    var textSize by remember{mutableFloatStateOf(30f)}
    LaunchedEffect(playing,speed){
        var carry=0f
        while(playing && scroll.value<scroll.maxValue){
            delay(40);carry+=speed*.04f
            if(carry>=1f){val n=carry.toInt();scroll.scrollTo((scroll.value+n).coerceAtMost(scroll.maxValue));carry-=n}
        }
        if(scroll.value>=scroll.maxValue)playing=false
    }
    Dialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false)){
        Surface(Modifier.fillMaxSize()){
            Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    Text("Teleprompter",style=MaterialTheme.typography.titleLarge)
                    TextButton(onClick=onClose){Text("Cerrar")}
                }
                Text("Tamaño de letra")
                Slider(textSize,{textSize=it},valueRange=20f..52f)
                Text("Velocidad de desplazamiento")
                Slider(speed,{speed=it},valueRange=10f..90f)
                Button(onClick={playing=!playing},modifier=Modifier.fillMaxWidth()){Text(if(playing)"Pausar desplazamiento" else "Desplazar")}
                Text(script,Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll),fontSize=textSize.sp,lineHeight=(textSize*1.35f).sp)
            }
        }
    }
}

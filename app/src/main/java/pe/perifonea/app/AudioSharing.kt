package pe.perifonea.app
import android.content.Context
import android.content.Intent
import android.content.ClipData
import androidx.core.content.FileProvider
import java.io.File

object AudioSharing{
    fun open(context:Context,file:File){
        val uri=FileProvider.getUriForFile(context,context.packageName+".files",file)
        val intent=Intent(Intent.ACTION_SEND).apply{
            type="audio/mp4";putExtra(Intent.EXTRA_STREAM,uri)
            clipData=ClipData.newRawUri("Spot",uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent,"Compartir spot"))
    }
}

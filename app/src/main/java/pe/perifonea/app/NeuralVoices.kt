package pe.perifonea.app

import android.content.Context
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import pe.perifonea.audio.WavWriter
import pe.perifonea.audio.WaveSource
import java.io.File
import java.net.URL
import java.net.HttpURLConnection
import java.security.MessageDigest
import kotlin.math.log2

enum class NeuralVoice(val label:String,val accent:String,val model:String,val bytes:Long,val sha:String){
    ALD("Ald","México · media","es_MX-ald-medium",67196497,"c60cf7bc853eb01a875fba0756523fecf9d9f46c763b19785d223fc981fb4fb6"),
    CLAUDE("Claude","México · alta","es_MX-claude-high",67207890,"ec33fb689c248fe64810aab564cba97babf0f506672cfd404928d46e751a4721"),
    DANIELA("Daniela","Argentina · alta","es_AR-daniela-high",115562134,"71cbf6b7f646ab74f3c51336151abef41e6c54467ac929ffdb19ed706a07dd7b");
    val folder get()="vits-piper-"+model
    val url get()="https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/"+folder+".tar.bz2"
}
class NeuralVoices(context:Context){
    companion object{private val voiceLock=Mutex()}
    private val root=File(context.filesDir,"neural_voices_v1").apply{mkdirs()}
    private fun dir(v:NeuralVoice)=File(root,v.folder)
    // Sherpa 1.12.20 initializes eSpeak with std::call_once. Its data path must
    // outlive every individual voice and remain unchanged until process exit.
    private val sharedData=File(root,"shared-espeak-v1/espeak-ng-data")
    private fun phonemeDataReady(d:File)=d.isDirectory && listOf("phondata","phonindex","phontab").all{File(d,it).let{f->f.isFile&&f.length()>0}}
    private fun sharedPhonemeData(v:NeuralVoice):File{
        if(phonemeDataReady(sharedData))return sharedData
        val source=File(dir(v),"espeak-ng-data")
        check(phonemeDataReady(source)){"Datos de pronunciación incompletos; reinstala la voz"}
        val stage=kotlin.io.path.createTempDirectory(root.toPath(),"install-espeak-").toFile()
        try{
            val copy=File(stage,"espeak-ng-data")
            check(source.copyRecursively(copy,overwrite=false)){"No se pudieron preparar los datos de pronunciación"}
            check(phonemeDataReady(copy)){"Datos de pronunciación incompletos"}
            val target=requireNotNull(sharedData.parentFile)
            if(target.exists())check(target.deleteRecursively())
            check(stage.renameTo(target)){"No se pudieron guardar los datos de pronunciación"}
            return sharedData
        }finally{stage.deleteRecursively()}
    }
    private fun valid(v:NeuralVoice,d:File):Boolean=
        File(d,v.model+".onnx").let{it.isFile&&it.length()>1000000} &&
        File(d,"tokens.txt").let{it.isFile&&it.length()>0} &&
        File(d,"espeak-ng-data").isDirectory
    fun installed(v:NeuralVoice)=valid(v,dir(v)) && File(dir(v),".verified").let{it.isFile&&runCatching{it.readText()==v.sha}.getOrDefault(false)}
    suspend fun remove(v:NeuralVoice)=withContext(Dispatchers.IO){voiceLock.withLock{check(dir(v).deleteRecursively()){"No se pudo eliminar la voz"}}}
    suspend fun install(v:NeuralVoice,progress:suspend(Float,String)->Unit)=withContext(Dispatchers.IO){voiceLock.withLock{
        if(installed(v))return@withLock
        val old=System.currentTimeMillis()-86400000L
        root.listFiles()?.filter{it.isDirectory&&it.name.startsWith("install-")&&it.lastModified()<old}?.forEach{it.deleteRecursively()}
        require(root.usableSpace>v.bytes+366_000_000L){"Espacio insuficiente para descargar y descomprimir. Libera al menos 500 MB."}
        val job=currentCoroutineContext()
        val stage=kotlin.io.path.createTempDirectory(root.toPath(),"install-").toFile()
        val archive=File(stage,"voice.tar.bz2")
        try{
            var url=URL(v.url)
            var connection:HttpURLConnection?=null
            try{
                for(i in 0..5){
                    require(url.protocol=="https"){"Descarga insegura"}
                    val c=url.openConnection() as HttpURLConnection
                    c.instanceFollowRedirects=false;c.connectTimeout=20000;c.readTimeout=30000
                    connection=c
                    val status=c.responseCode
                    if(status in listOf(301,302,303,307,308)){
                        url=URL(url,requireNotNull(c.getHeaderField("Location")));c.disconnect();connection=null
                    }else{check(status==200){"Servidor de voces: HTTP "+status};break}
                }
                val c=requireNotNull(connection){"Demasiadas redirecciones"}
                val digest=MessageDigest.getInstance("SHA-256")
                var total=0L;var last=-1
                c.inputStream.buffered().use{input->archive.outputStream().buffered().use{out->
                    val buffer=ByteArray(65536)
                    while(true){
                        job.ensureActive();val n=input.read(buffer);if(n<0)break
                        total+=n;require(total<=v.bytes){"Paquete mayor de lo esperado"}
                        digest.update(buffer,0,n);out.write(buffer,0,n)
                        val percent=(100*total/v.bytes).toInt()
                        if(percent!=last){last=percent;progress(percent/100f,"Descargando "+v.label)}
                    }
                }}
                val hash=digest.digest().joinToString(""){"%02x".format(it.toInt() and 255)}
                check(total==v.bytes&&hash==v.sha){"Descarga incompleta o no coincide con el hash SHA-256"}
            }finally{connection?.disconnect()}
            progress(1f,"Verificando e instalando "+v.label)
            val dest=File(stage,"unpacked").apply{mkdirs()}
            var total=0L;var entries=0
            TarArchiveInputStream(BZip2CompressorInputStream(archive.inputStream().buffered())).use{tar->
                while(true){
                    job.ensureActive()
                    val e=tar.nextEntry?:break
                    require(++entries<=10000 && !e.isSymbolicLink && !e.isLink){"Entrada no permitida"}
                    val name=e.name.removePrefix("./")
                    require(!name.startsWith("/") && name.split('/').none{it==".."}){"Ruta de archivo no permitida"}
                    val out=File(dest,name)
                    require(out.canonicalPath.startsWith(dest.canonicalPath+File.separator)){"Ruta fuera del paquete"}
                    if(e.isDirectory){out.mkdirs();continue}
                    require(e.isFile && e.size>=0 && e.size<=200_000_000L){"Entrada no válida"}
                    total+=e.size;require(total<=350_000_000L){"Paquete descomprimido demasiado grande"}
                    out.parentFile?.mkdirs()
                    out.outputStream().buffered().use{output->
                        val b=ByteArray(65536);var copied=0L
                        while(true){job.ensureActive();val n=tar.read(b);if(n<0)break;copied+=n;require(copied<=e.size);output.write(b,0,n)}
                        require(copied==e.size){"Archivo incompleto"}
                    }
                }
            }
            val model=File(dest,v.folder)
            check(valid(v,model)){"Faltan modelo, tokens o datos de pronunciación"}
            File(model,".verified").writeText(v.sha)
            job.ensureActive()
            val target=dir(v)
            if(target.exists())check(target.deleteRecursively())
            check(model.renameTo(target)){"No se pudo finalizar instalación"}
        }finally{stage.deleteRecursively()}
    }}
    suspend fun generate(v:NeuralVoice,text:String,speed:Float,pitch:Float,target:File)=withContext(Dispatchers.IO){voiceLock.withLock{
        require(installed(v)){"Descarga primero la voz"}
        require(text.isNotBlank()&&text.length<=2000){"Guion vacío o demasiado largo (máximo 2000 caracteres)"}
        val d=dir(v)
        val cfg=OfflineTtsConfig(model=OfflineTtsModelConfig(
            vits=OfflineTtsVitsModelConfig(model=File(d,v.model+".onnx").path,tokens=File(d,"tokens.txt").path,dataDir=sharedPhonemeData(v).path),
            numThreads=2,debug=false,provider="cpu"),maxNumSentences=1)
        val job=currentCoroutineContext()
        try{
            val engine=OfflineTts(config=cfg)
            try{
                // Sherpa 1.12.20 JNI assumes a typed invoke(float[]) method on Kotlin callbacks.
                // Kotlin 2.x/desugaring can produce a bridge with a different signature and abort ART.
                // The direct JNI API avoids this callback path. Cancellation is checked before
                // and after inference; an in-flight native call cannot be interrupted safely.
                job.ensureActive()
                val audio=engine.generate(text=text,sid=0,speed=speed.coerceIn(.65f,1.5f))
                job.ensureActive()
                require(audio.sampleRate in 8000..96000 && audio.samples.isNotEmpty() && audio.samples.size.toLong()<=audio.sampleRate.toLong()*120){"Locución vacía o superior a 120 segundos"}
                require(audio.samples.all{it.isFinite()} && audio.samples.any{kotlin.math.abs(it)>.001f}){"La voz generó audio silencioso o inválido. Prueba otra voz o reinstala el modelo."}
                android.util.Log.i("PerifoneaTTS","Modelo ${v.name}: ${audio.samples.size} muestras a ${audio.sampleRate} Hz")
                val raw=if(pitch==1f)target else File.createTempFile("neural_raw",".wav",target.parentFile)
                try{
                    raw.outputStream().buffered().use{out->WavWriter.write(out,audio.sampleRate,audio.samples.size){first,n->
                        job.ensureActive();FloatArray(n*2){audio.samples[first+it/2]}
                    }}
                    if(raw!=target)SonicTransform.render(raw,target,1f,(12*log2(pitch)).coerceIn(-6f,6f))
                    WaveSource(target).use{}
                }finally{if(raw!=target)raw.delete()}
            }finally{engine.release()}
        }catch(e:LinkageError){throw IllegalStateException("Motor neuronal incompatible con este dispositivo",e)}
    }}
}

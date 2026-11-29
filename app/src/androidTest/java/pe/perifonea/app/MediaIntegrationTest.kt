package pe.perifonea.app
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import pe.perifonea.audio.*
import pe.perifonea.model.Project
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.*

@RunWith(AndroidJUnit4::class)
class MediaIntegrationTest{
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private fun tone(file:File,frames:Int=96000){
        file.outputStream().buffered().use{out->
            WavWriter.write(out,48000,frames){first,n->FloatArray(n*2){i->(.2*sin(2*PI*440*(first+i/2)/48000.0)).toFloat()}}
        }
    }
    @Test fun sonicFasterAndSourcePreserved(){
        val source=File.createTempFile("tone",".wav",context.cacheDir);val target=File.createTempFile("sonic",".wav",context.cacheDir)
        try{tone(source);SonicTransform.render(source,target,1.25f,0f)
            WaveSource(source).use{assertEquals(96000,it.outputFrames)}
            WaveSource(target).use{assertTrue(it.outputFrames in 71000..83000);assertTrue(it.peaks().max()>.03f)}
        }finally{source.delete();target.delete()}
    }
    @Test fun aacEncodeAndDecode(){
        val source=File.createTempFile("tone",".wav",context.cacheDir);val aac=File.createTempFile("encoded",".m4a",context.cacheDir);val restored=File.createTempFile("decoded",".wav",context.cacheDir)
        try{tone(source);AacExport.encode(source,aac);assertTrue(aac.length()>1000)
            AudioImport.convert(context,Uri.fromFile(aac),restored)
            WaveSource(restored).use{assertTrue(it.outputFrames in 90000..103000);assertTrue(it.peaks().max()>.05f)}
        }finally{source.delete();aac.delete();restored.delete()}
    }
    @Test fun backupRoundTripPreservesBriefAndVoice(){
        val original=Project(UUID.randomUUID().toString(),"Prueba","Guion",30,offer="Producto",contact="Contacto",slogan="Eslogan",style="OFFER")
        val dir=File(context.filesDir,"studio/"+original.id).apply{mkdirs()}
        val archive=ProjectArchive(context);val zip=File.createTempFile("backup",".zip",context.cacheDir)
        var restored:Project?=null
        try{tone(File(dir,"VOICE.wav"),48000)
            val settings=StudioSettings(ducking=true,voiceFx=VoiceFx(midDb=3f),markers=listOf(1.25f,4.5f))
            assertTrue(StudioSettingsStore(context,original.id).write(settings))
            archive.export(original,Uri.fromFile(zip));val copy=archive.restore(Uri.fromFile(zip));restored=copy
            assertNotEquals(original.id,copy.id);assertEquals(original.offer,copy.offer);assertEquals(original.style,copy.style)
            assertEquals(settings,StudioSettingsStore(context,copy.id).read())
            WaveSource(File(context.filesDir,"studio/"+copy.id+"/VOICE.wav")).use{assertEquals(48000,it.outputFrames)}
        }finally{restored?.let{archive.discardRestored(it)};archive.discardRestored(original);zip.delete()}
    }
    @Test fun rejectsUnsafeZipPath(){
        val zip=File.createTempFile("unsafe",".zip",context.cacheDir)
        try{ZipOutputStream(zip.outputStream()).use{out->out.putNextEntry(ZipEntry("../escape.wav"));out.write(byteArrayOf(1));out.closeEntry()}
            assertTrue(runCatching{ProjectArchive(context).restore(Uri.fromFile(zip))}.isFailure)
        }finally{zip.delete()}
    }
    @Test fun pronunciationIsLiteralAndWholeWord(){
        val store=PronunciationStore(context);val old=store.read()
        try{assertTrue(store.write(mapOf("NOW" to "nau","A+B" to "a más be")))
            assertEquals("nau, KNOW, a más be",store.apply("NOW, KNOW, A+B"))
        }finally{store.write(old)}
    }
    @Test fun alignedStemsContainThreeWaves(){
        val id=UUID.randomUUID().toString()
        val dir=File(context.filesDir,"studio/"+id).apply{mkdirs()}
        val zip=File.createTempFile("stems",".zip",context.cacheDir)
        val tmp=File.createTempFile("stem",".wav",context.cacheDir)
        try{
            tone(File(dir,"VOICE.wav"),48000)
            val files=StudioFiles(context,id)
            files.exportStems(StudioSettings(exactDuration=true),2,Uri.fromFile(zip))
            java.util.zip.ZipFile(zip).use{z->
                assertEquals(setOf("voice.wav","music.wav","effect.wav"),z.entries().asSequence().map{it.name}.toSet())
                for(name in listOf("voice.wav","music.wav","effect.wav")){
                    z.getInputStream(z.getEntry(name)).use{input->tmp.outputStream().use{input.copyTo(it)}}
                    WaveSource(tmp).use{w->assertEquals(96000,w.outputFrames);if(name=="voice.wav")assertTrue(w.peaks().max()>.05f)else assertEquals(0f,w.peaks().max(),0f)}
                }
            }
        }finally{dir.deleteRecursively();zip.delete();tmp.delete()}
    }
    @Test fun sharedProviderOnlyExposesSpotCache(){
        val dir=File(context.cacheDir,"shared_spots").apply{mkdirs()}
        val shared=File.createTempFile("shared",".m4a",dir)
        val privateFile=File.createTempFile("private",".wav",context.filesDir)
        try{
            val authority=context.packageName+".files"
            val uri=androidx.core.content.FileProvider.getUriForFile(context,authority,shared)
            assertEquals("content",uri.scheme)
            assertTrue(runCatching{androidx.core.content.FileProvider.getUriForFile(context,authority,privateFile)}.isFailure)
        }finally{shared.delete();privateFile.delete()}
    }
}

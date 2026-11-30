package pe.perifonea.app
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CancellationException
import pe.perifonea.audio.WavWriter

@RunWith(AndroidJUnit4::class)
class ArchiveAdversarialTest{
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private fun zip(vararg entries:Pair<String,ByteArray>,level:Int=0,mutate:(File)->Unit={}):File{
        val f=File.createTempFile("adversarial",".zip",context.cacheDir)
        ZipOutputStream(f.outputStream()).use{z->z.setLevel(level);entries.forEach{(name,data)->z.putNextEntry(ZipEntry(name));z.write(data);z.closeEntry()}}
        mutate(f);return f
    }
    private fun rejects(f:File,expected:String?=null){
        try{
            val result=runCatching{ProjectArchive(context).restore(Uri.fromFile(f))}
            assertTrue("Archive must be rejected",result.isFailure)
            if(expected!=null)assertTrue(result.exceptionOrNull()?.message.orEmpty().contains(expected,true))
        }finally{f.delete()}
    }
    @Test fun rejectsTraversal()=rejects(zip("../escape.wav" to byteArrayOf(1)))
    @Test fun rejectsEntrySize()=rejects(zip("project.json" to ByteArray(1000001)),"Tamaño")
    @Test fun rejectsExpansionRatio()=rejects(zip("project.json" to ByteArray(200000),level=9),"Ratio")
    @Test fun rejectsDuplicateNames(){
        val f=zip("project.json" to byteArrayOf(1),"project.jsox" to byteArrayOf(2),mutate={file->
            val bytes=file.readBytes();val from="project.jsox".toByteArray();val to="project.json".toByteArray()
            for(i in 0..bytes.size-from.size)if(from.indices.all{bytes[i+it]==from[it]})to.copyInto(bytes,i)
            file.writeBytes(bytes)
        })
        rejects(f) // Android ZIP reader may reject duplicate central directory entries before our check.
    }
    @Test fun rejectsCumulativeExpansion(){
        val wave=File.createTempFile("small",".wav",context.cacheDir)
        try{
            wave.outputStream().use{out->WavWriter.write(out,48000,1000){_,n->FloatArray(n*2)}}
            val data=wave.readBytes()
            val f=zip("VOICE.wav" to data,"MUSIC.wav" to data)
            try{
                val result=runCatching{ProjectArchive(context,maxExpandedBytes=5000L).restore(Uri.fromFile(f))}
                assertTrue(result.isFailure)
                assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("Tamaño"))
            }finally{f.delete()}
        }finally{wave.delete()}
    }
    @Test fun rejectsCorruptedCrc(){
        val meta=org.json.JSONObject().put("schema",1).put("title","CRC test").put("script","Prueba").put("seconds",30).put("settings",org.json.JSONObject()).toString().toByteArray()
        val f=zip("project.json" to meta,mutate={file->
            val data=file.readBytes()
            val central=(0..data.size-46).first{data[it]==0x50.toByte()&&data[it+1]==0x4b.toByte()&&data[it+2]==0x01.toByte()&&data[it+3]==0x02.toByte()}
            // CRC32 at byte 16 of the central-directory record; leave the payload unchanged.
            data[central+16]=(data[central+16].toInt() xor 1).toByte()
            file.writeBytes(data)
        })
        rejects(f)
    }
    @Test fun rejectsLegacyCompressedSilenceWithoutChangingSource(){
        val source=File.createTempFile("legacy-silence",".wav",context.cacheDir)
        try{
            source.outputStream().use{out->WavWriter.write(out,48000,48000){_,n->FloatArray(n*2)}}
            val original=source.readBytes()
            val meta=org.json.JSONObject().put("schema",1).put("title","Legacy").put("script","Prueba").put("seconds",30)
                .put("settings",org.json.JSONObject()).toString().toByteArray()
            val f=zip("project.json" to meta,"VOICE.wav" to original,level=9)
            rejects(f,"Ratio")
            assertArrayEquals(original,source.readBytes())
        }finally{source.delete()}
    }
    @Test fun rejectsTruncatedWave(){
        val temp=File.createTempFile("tone",".wav",context.cacheDir)
        try{
            temp.outputStream().use{out->WavWriter.write(out,48000,1000){_,n->FloatArray(n*2)}}
            val truncated=temp.readBytes().dropLast(8).toByteArray()
            rejects(zip("VOICE.wav" to truncated),"WAV")
        }finally{temp.delete()}
    }
    @Test fun simulatedDiskWriteFailureDuringRestorePreservesExistingFolders(){
        val root=File(context.filesDir,"studio").apply{mkdirs()}
        val existing=File(root,java.util.UUID.randomUUID().toString()).apply{mkdirs()}
        val sentinel=File(existing,"VOICE.wav").apply{writeBytes(byteArrayOf(1,2,3,4))}
        val before=root.list()?.toSet().orEmpty()
        val f=zip("project.json" to ByteArray(200000))
        try{
            var checks=0
            val error=runCatching{ProjectArchive(context).restore(Uri.fromFile(f)){
                if(++checks==4)throw java.io.IOException("Simulated ENOSPC")
            }}.exceptionOrNull()
            assertTrue(error is java.io.IOException)
            assertEquals("Simulated ENOSPC",error?.message)
            assertEquals(before,root.list()?.toSet().orEmpty())
            assertArrayEquals(byteArrayOf(1,2,3,4),sentinel.readBytes())
        }finally{f.delete();existing.deleteRecursively()}
    }
    @Test fun staleInterruptedRestoreCleanupKeepsCataloguedAndUnmarkedFolders(){
        val root=File(context.filesDir,"studio").apply{mkdirs()}
        val orphanId=java.util.UUID.randomUUID().toString()
        val keptId=java.util.UUID.randomUUID().toString()
        val stageId=java.util.UUID.randomUUID().toString()
        val originalId=java.util.UUID.randomUUID().toString()
        val orphan=File(root,orphanId).apply{mkdirs()}
        val kept=File(root,keptId).apply{mkdirs()}
        val stage=File(root,".restore-"+stageId).apply{mkdirs()}
        val original=File(root,originalId).apply{mkdirs()}
        try{
            File(orphan,".restore-pending").writeText(orphanId)
            File(kept,".restore-pending").writeText(keptId)
            File(stage,"incoming.zip").writeBytes(byteArrayOf(0))
            val source=File(original,"VOICE.wav").apply{writeBytes(byteArrayOf(7,8,9))}
            val old=System.currentTimeMillis()-172800000L
            listOf(orphan,kept,stage,original).forEach{assertTrue(it.setLastModified(old))}
            // Isolate recovery from other user data by using a temporary ContextWrapper root.
            val isolated=File(context.cacheDir,"recovery-"+java.util.UUID.randomUUID()).apply{mkdirs()}
            val testRoot=File(isolated,"studio").apply{mkdirs()}
            try{
                listOf(orphan,kept,stage,original).forEach{src->
                    val dst=File(testRoot,src.name);assertTrue(src.copyRecursively(dst));assertTrue(dst.setLastModified(old))
                }
                val wrapped=object:android.content.ContextWrapper(context){override fun getFilesDir():File=isolated}
                ProjectArchive(wrapped).cleanupInterruptedRestores(setOf(keptId))
                assertFalse(File(testRoot,orphanId).exists())
                assertFalse(File(testRoot,".restore-"+stageId).exists())
                assertTrue(File(testRoot,keptId).isDirectory)
                assertFalse(File(testRoot,keptId+"/.restore-pending").exists())
                assertArrayEquals(source.readBytes(),File(testRoot,originalId+"/VOICE.wav").readBytes())
            }finally{isolated.deleteRecursively()}
        }finally{listOf(orphan,kept,stage,original).forEach{it.deleteRecursively()}}
    }
    @Test fun cancellationRemovesStagingAndKeepsExistingFolders(){
        val root=File(context.filesDir,"studio").apply{mkdirs()}
        val before=root.list()?.toSet().orEmpty()
        val f=zip("project.json" to ByteArray(200000))
        try{
            var checks=0
            val error=runCatching{ProjectArchive(context).restore(Uri.fromFile(f)){if(++checks==3)throw CancellationException("test")}}.exceptionOrNull()
            assertTrue(error is CancellationException)
            assertEquals(before,root.list()?.toSet().orEmpty())
        }finally{f.delete()}
    }
}

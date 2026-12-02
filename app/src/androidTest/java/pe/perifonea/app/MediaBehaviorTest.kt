package pe.perifonea.app

import android.net.Uri
import android.speech.tts.UtteranceProgressListener
import androidx.media3.common.MediaItem
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import pe.perifonea.audio.WavWriter
import java.io.File

class MediaBehaviorTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun localTtsMatchesCallbacksToUtterance(){
        val events=mutableListOf<String>()
        val listener=LocalTts.completionListener("spot",{events.add("done")},{events.add(it)})
        val fakeEngine:(UtteranceProgressListener)->Unit={it.onDone("old");it.onError("old",1);it.onDone("spot")}
        fakeEngine(listener)
        assertEquals(listOf("done"),events)
        listener.onError("spot",7)
        assertTrue(events.last().contains("7"))
    }

    @Test fun importedAudioCanBeRenamedFavoritedAndRemoved(){
        val library=AudioLibrary(context)
        val source=File.createTempFile("incoming",".wav",context.cacheDir)
        try{
            source.outputStream().use{WavWriter.write(it,48000,4800){_,n->FloatArray(n*2)}}
            val item=library.add(Uri.fromFile(source),"Entrada","Música")
            try{
                library.rename(item,"Anuncio","Locución")
                library.favorite(item)
                val saved=AudioLibrary(context).list().single{it.id==item.id}
                assertEquals("Anuncio",saved.title);assertEquals("Locución",saved.category);assertTrue(saved.favorite)
                val file=library.materialize(saved)
                library.remove(saved)
                assertFalse(file.exists());assertFalse(library.list().any{it.id==item.id})
            }finally{if(library.list().any{it.id==item.id})library.remove(item)}
        }finally{source.delete()}
    }

    @Test fun broadcastChecksCallerAndEveryUri(){
        val root=context.filesDir
        fun item(uri:Uri)=MediaItem.fromUri(uri)
        val ok=listOf(item(Uri.parse("content://audio/1")),item(Uri.fromFile(File(root,"broadcast_gaps/gap.wav"))))
        assertEquals(2,resolveQueue("app","app",root,ok).size)
        assertTrue(runCatching{resolveQueue("other","app",root,ok)}.isFailure)
        assertTrue(runCatching{resolveQueue("app","app",root,ok+item(Uri.fromFile(File(root,"broadcast_gaps/../private.wav"))))}.isFailure)
    }
}

package pe.perifonea.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class LocalTts(context:Context,onReady:(List<Voice>,String)->Unit):AutoCloseable{
    private val handler=Handler(Looper.getMainLooper())
    private var closed=false
    private val tts:TextToSpeech=TextToSpeech(context.applicationContext){status->
        handler.post{
            if(!closed){
                if(status==TextToSpeech.SUCCESS){
                    val voices=runCatching{available()}.getOrDefault(emptyList())
                    onReady(voices,if(voices.isEmpty())"Instala una voz española offline en los ajustes de texto a voz de Android." else "")
                }else onReady(emptyList(),"Motor de voz no disponible.")
            }
        }
    }
    private fun available():List<Voice> = tts.voices.orEmpty().filter{
        it.locale.language=="es" && !it.isNetworkConnectionRequired && !it.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
    }.sortedWith(compareBy<Voice> { if(it.locale.country=="PE") 0 else if(it.locale.country in listOf("MX","US","AR","CO","CL","419")) 1 else 2 }.thenByDescending{it.quality}.thenBy{it.name})
    suspend fun generate(text:String,voice:Voice,rate:Float,pitch:Float,target:File):Unit = suspendCancellableCoroutine{continuation->
        val done=AtomicBoolean(false)
        val id=UUID.randomUUID().toString()
        fun fail(message:String){if(done.compareAndSet(false,true))continuation.resumeWithException(IllegalStateException(message))}
        if(closed || text.isBlank() || text.length>TextToSpeech.getMaxSpeechInputLength()){fail("Guion vacío o demasiado largo para el motor de voz.");return@suspendCancellableCoroutine}
        if(voice.isNetworkConnectionRequired || tts.setVoice(voice)!=TextToSpeech.SUCCESS || tts.setSpeechRate(rate)!=TextToSpeech.SUCCESS || tts.setPitch(pitch)!=TextToSpeech.SUCCESS){fail("Voz o ajustes no disponibles.");return@suspendCancellableCoroutine}
        tts.setOnUtteranceProgressListener(object:UtteranceProgressListener(){
            override fun onStart(utteranceId:String?){}
            override fun onDone(utteranceId:String?){if(utteranceId==id && done.compareAndSet(false,true))continuation.resume(Unit)}
            @Deprecated("Android legacy callback")
            override fun onError(utteranceId:String?){if(utteranceId==id)fail("Error al sintetizar la locución.")}
            override fun onError(utteranceId:String?,errorCode:Int){if(utteranceId==id)fail("Error de síntesis: "+errorCode)}
            override fun onStop(utteranceId:String?,interrupted:Boolean){if(utteranceId==id)fail("Locución interrumpida.")}
        })
        continuation.invokeOnCancellation{done.set(true);handler.post{if(!closed)tts.stop()}}
        if(tts.synthesizeToFile(text,android.os.Bundle(),target,id)!=TextToSpeech.SUCCESS)fail("No se pudo iniciar la locución.")
    }
    override fun close(){closed=true;tts.stop();tts.shutdown()}
}

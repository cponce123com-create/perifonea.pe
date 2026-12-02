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

class LocalTts(context:Context,private val requestedEngine:String?=null,onReady:(List<Voice>,String)->Unit):AutoCloseable{
    private val handler=Handler(Looper.getMainLooper())
    private var closed=false
    private val tts:TextToSpeech=TextToSpeech(context.applicationContext,{status->
        handler.post{
            if(!closed){
                if(status==TextToSpeech.SUCCESS){
                    val voices=runCatching{available()}.getOrDefault(emptyList())
                    onReady(voices,if(voices.none{isInstalledVoice(it)})"Instala una voz española offline en los ajustes de texto a voz de Android." else "")
                }else onReady(emptyList(),"Motor de voz no disponible.")
            }
        }
    },requestedEngine)
    private fun available():List<Voice> = tts.voices.orEmpty().filter{
        isLatinSpanish(it.locale) && !it.isNetworkConnectionRequired
    }.sortedWith(compareBy<Voice> { if(it.locale.country=="PE") 0 else if(it.locale.country in listOf("MX","US","AR","CO","CL","419")) 1 else 2 }.thenByDescending{it.quality}.thenBy{it.name})
    fun enginePackage():String?=requestedEngine?:runCatching{tts.defaultEngine}.getOrNull()
    fun engines():List<TextToSpeech.EngineInfo> = runCatching{tts.engines}.getOrDefault(emptyList())
    fun stop(){if(!closed)tts.stop()}
    suspend fun generate(text:String,voice:Voice,rate:Float,pitch:Float,target:File)=synthesize(text,voice,rate,pitch){id->tts.synthesizeToFile(text,android.os.Bundle(),target,id)}
    suspend fun preview(text:String,voice:Voice,rate:Float,pitch:Float)=synthesize(text,voice,rate,pitch){id->tts.speak(text,TextToSpeech.QUEUE_FLUSH,android.os.Bundle(),id)}
    private suspend fun synthesize(text:String,voice:Voice,rate:Float,pitch:Float,start:(String)->Int):Unit = suspendCancellableCoroutine{continuation->
        if(closed || text.isBlank() || text.length>TextToSpeech.getMaxSpeechInputLength()){
            continuation.resumeWithException(IllegalStateException("Guion vacío o demasiado largo para el motor de voz."));return@suspendCancellableCoroutine
        }
        if(!isInstalledVoice(voice) || tts.setVoice(voice)!=TextToSpeech.SUCCESS || tts.setSpeechRate(rate)!=TextToSpeech.SUCCESS || tts.setPitch(pitch)!=TextToSpeech.SUCCESS){
            continuation.resumeWithException(IllegalStateException("Voz o ajustes no disponibles."));return@suspendCancellableCoroutine
        }
        val id=UUID.randomUUID().toString()
        val done=AtomicBoolean(false)
        fun fail(message:String){if(done.compareAndSet(false,true))continuation.resumeWithException(IllegalStateException(message))}
        val listener=completionListener(id,{if(done.compareAndSet(false,true))continuation.resume(Unit)},::fail)
        tts.setOnUtteranceProgressListener(listener)
        continuation.invokeOnCancellation{done.set(true);handler.post{if(!closed)tts.stop()}}
        if(start(id)!=TextToSpeech.SUCCESS)fail("No se pudo iniciar la locución.")
    }
    internal companion object {
        fun completionListener(id:String,complete:()->Unit,fail:(String)->Unit):UtteranceProgressListener=
            object:UtteranceProgressListener(){
            override fun onStart(utteranceId:String?){}
            override fun onDone(utteranceId:String?){if(utteranceId==id)complete()}
            @Deprecated("Android legacy callback")
            override fun onError(utteranceId:String?){if(utteranceId==id)fail("Error al sintetizar la locución.")}
            override fun onError(utteranceId:String?,errorCode:Int){if(utteranceId==id)fail("Error de síntesis: "+errorCode)}
            override fun onStop(utteranceId:String?,interrupted:Boolean){if(utteranceId==id)fail("Locución interrumpida.")}
        }
    }
    override fun close(){closed=true;tts.stop();tts.shutdown()}
}

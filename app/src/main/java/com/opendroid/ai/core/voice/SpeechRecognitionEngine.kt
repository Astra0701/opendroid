package com.opendroid.ai.core.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

class SpeechRecognitionEngine(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private var recognizerIntent: Intent? = null
    private var activeSessionId = 0

    init {
        initializeRecognizer()
    }

    private fun initializeRecognizer() {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.forLanguageTag("fa-IR"))
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 3000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
            }
        }
    }

    fun startListening(
        onResult: (String) -> Unit,
        onPartialResult: (String) -> Unit = {},
        onError: (String) -> Unit
    ) {
        if (speechRecognizer == null) {
            onError("تشخیص گفتار روی این دستگاه در دسترس نیست")
            return
        }

        activeSessionId += 1
        val sessionId = activeSessionId

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                if (sessionId != activeSessionId) return
                val message = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "خطا در ضبط صدا"
                    SpeechRecognizer.ERROR_CLIENT -> "خطای تشخیص گفتار"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "مجوز میکروفون داده نشده است"
                    SpeechRecognizer.ERROR_NETWORK -> "خطا در اتصال شبکه"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "مهلت اتصال تمام شد"
                    SpeechRecognizer.ERROR_NO_MATCH -> "صدایی تشخیص داده نشد"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "موتور تشخیص گفتار مشغول است"
                    SpeechRecognizer.ERROR_SERVER -> "خطای سرویس تشخیص گفتار"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "صدایی دریافت نشد"
                    else -> "خطای ناشناخته ($error)"
                }
                onError(message)
            }

            override fun onResults(results: Bundle?) {
                if (sessionId != activeSessionId) return
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    onResult(matches[0])
                } else {
                    onError("گفتار قابل تشخیصی پیدا نشد")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (sessionId != activeSessionId) return
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) onPartialResult(matches[0])
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        try {
            speechRecognizer?.startListening(recognizerIntent)
        } catch (e: Exception) {
            if (sessionId == activeSessionId) onError("شروع تشخیص گفتار ممکن نشد")
        }
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
    }

    fun cancel() {
        activeSessionId += 1
        speechRecognizer?.cancel()
    }

    fun destroy() {
        activeSessionId += 1
        speechRecognizer?.destroy()
        speechRecognizer = null
    }
}

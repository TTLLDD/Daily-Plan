package com.example.todayvoiceplan.speech

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService

enum class TranscriptionStatus {
    LOADING,
    READY,
    RECORDING,
    PROCESSING,
    ERROR,
}

data class TranscriptionState(
    val status: TranscriptionStatus = TranscriptionStatus.LOADING,
    val liveText: String = "",
    val message: String = "正在准备离线中文语音模型...",
)

/**
 * Owns Vosk model extraction and microphone recognition for one voice screen session.
 */
class OfflineSpeechTranscriber(private val context: Context) : RecognitionListener {
    private val mutableState = MutableStateFlow(TranscriptionState())
    val state: StateFlow<TranscriptionState> = mutableState.asStateFlow()

    private var model: Model? = null
    private var speechService: SpeechService? = null
    private var onCompleted: ((String) -> Unit)? = null
    private val finalizedParts = mutableListOf<String>()
    private var closed = false

    init {
        loadModel()
    }

    fun startRecording(onTextReady: (String) -> Unit) {
        val readyModel = model ?: return
        if (mutableState.value.status == TranscriptionStatus.RECORDING) return

        finalizedParts.clear()
        onCompleted = onTextReady
        val recognizer = Recognizer(readyModel, SAMPLE_RATE)
        speechService = SpeechService(recognizer, SAMPLE_RATE).also { service ->
            mutableState.value = TranscriptionState(
                status = TranscriptionStatus.RECORDING,
                message = "正在录音，点击停止后解析计划",
            )
            service.startListening(this)
        }
    }

    fun stopRecording() {
        if (mutableState.value.status != TranscriptionStatus.RECORDING) return
        mutableState.value = mutableState.value.copy(
            status = TranscriptionStatus.PROCESSING,
            message = "正在完成离线转写...",
        )
        speechService?.stop()
    }

    override fun onPartialResult(hypothesis: String?) {
        if (mutableState.value.status != TranscriptionStatus.RECORDING) return
        val partial = jsonText(hypothesis, "partial")
        mutableState.value = mutableState.value.copy(
            liveText = normalizedText(finalizedParts + partial),
        )
    }

    override fun onResult(hypothesis: String?) {
        val text = jsonText(hypothesis, "text")
        if (text.isNotBlank()) finalizedParts += text
        mutableState.value = mutableState.value.copy(liveText = normalizedText(finalizedParts))
    }

    override fun onFinalResult(hypothesis: String?) {
        val finalText = jsonText(hypothesis, "text")
        if (finalText.isNotBlank()) finalizedParts += finalText
        val transcript = normalizedText(finalizedParts)
        releaseSpeechService()
        mutableState.value = TranscriptionState(
            status = TranscriptionStatus.READY,
            message = if (transcript.isBlank()) "没有识别到内容，请再试一次" else "离线转写完成",
        )
        onCompleted?.invoke(transcript)
        onCompleted = null
    }

    override fun onError(exception: Exception?) {
        releaseSpeechService()
        mutableState.value = TranscriptionState(
            status = TranscriptionStatus.READY,
            message = "录音识别失败：${exception?.message ?: "未知错误"}",
        )
        onCompleted = null
    }

    override fun onTimeout() {
        stopRecording()
    }

    fun close() {
        closed = true
        speechService?.cancel()
        releaseSpeechService()
        model?.close()
        model = null
    }

    private fun loadModel() {
        StorageService.unpack(
            context,
            ASSET_MODEL_PATH,
            INSTALLED_MODEL_PATH,
            { unpackedModel ->
                if (closed) {
                    unpackedModel.close()
                } else {
                    model = unpackedModel
                    mutableState.value = TranscriptionState(
                        status = TranscriptionStatus.READY,
                        message = "离线中文识别已就绪，不依赖手机识别服务",
                    )
                }
            },
            { exception ->
                if (!closed) {
                    mutableState.value = TranscriptionState(
                        status = TranscriptionStatus.ERROR,
                        message = "离线语音模型载入失败：${exception.message ?: "未知错误"}",
                    )
                }
            },
        )
    }

    private fun releaseSpeechService() {
        speechService?.shutdown()
        speechService = null
    }

    private fun jsonText(hypothesis: String?, key: String): String =
        runCatching { JSONObject(hypothesis.orEmpty()).optString(key).trim() }.getOrDefault("")

    private fun normalizedText(parts: List<String>): String =
        parts.filter { it.isNotBlank() }.joinToString("").replace("\\s+".toRegex(), "")

    private companion object {
        const val SAMPLE_RATE = 16_000.0f
        const val ASSET_MODEL_PATH = "model-cn"
        const val INSTALLED_MODEL_PATH = "vosk-model-cn"
    }
}

package io.github.world303.ios27calculator.notes

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.Ink

/**
 * Offline-ish handwriting recognition through ML Kit Digital Ink.
 * The math symbol model ("zxx-Zsym-x-math") is preferred; English is a fallback.
 * Models are downloaded once through Google Play services.
 */
object Handwriting {
    private val languageTags = listOf("zxx-Zsym-x-math", "en-US")

    fun recognize(
        strokes: List<List<Pair<Float, Float>>>,
        scale: Float,
        onResult: (text: String?, error: String?) -> Unit,
    ) {
        if (strokes.isEmpty()) {
            onResult(null, "empty")
            return
        }
        var identifier: DigitalInkRecognitionModelIdentifier? = null
        var lastNameError: String? = null
        for (tag in languageTags) {
            try {
                val id = DigitalInkRecognitionModelIdentifier.fromLanguageTag(tag)
                if (id != null) {
                    identifier = id
                    break
                }
            } catch (e: Exception) {
                lastNameError = e.message
            }
        }
        if (identifier == null) {
            onResult(null, lastNameError ?: "no model")
            return
        }
        val model = DigitalInkRecognitionModel.builder(identifier).build()
        val inkBuilder = Ink.builder()
        var timestamp = 0L
        for (stroke in strokes) {
            val sb = Ink.Stroke.builder()
            for ((x, y) in stroke) {
                sb.addPoint(Ink.Point.create(x / scale, y / scale, timestamp))
                timestamp += 8
            }
            inkBuilder.addStroke(sb.build())
        }
        val ink = inkBuilder.build()
        val manager = RemoteModelManager.getInstance()
        val safe = { scaleValue: Float -> if (scaleValue <= 0f) 1f else scaleValue }

        manager.isModelDownloaded(model)
            .addOnSuccessListener { downloaded ->
                if (downloaded) {
                    runRecognition(model, ink, onResult)
                } else {
                    manager.download(model, DownloadConditions.Builder().build())
                        .addOnSuccessListener { runRecognition(model, ink, onResult) }
                        .addOnFailureListener { e -> onResult(null, e.message ?: "download failed") }
                }
            }
            .addOnFailureListener { e -> onResult(null, e.message ?: "model check failed") }
    }

    private fun runRecognition(
        model: DigitalInkRecognitionModel,
        ink: Ink,
        onResult: (String?, String?) -> Unit,
    ) {
        val recognizer = DigitalInkRecognition.getClient(DigitalInkRecognizerOptions.builder(model).build())
        recognizer.recognize(ink)
            .addOnSuccessListener { result ->
                val text = result.candidates.firstOrNull()?.text
                if (text.isNullOrBlank()) onResult(null, "no match") else onResult(text, null)
            }
            .addOnFailureListener { e -> onResult(null, e.message ?: "recognition failed") }
    }
}

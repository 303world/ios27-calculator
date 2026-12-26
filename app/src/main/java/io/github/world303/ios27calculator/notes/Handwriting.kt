package io.github.world303.ios27calculator.notes

import android.util.Log
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.recognition.Ink

/**
 * Offline-ish handwriting recognition through ML Kit Digital Ink.
 * The math symbol model ("zxx-Zsym-x-math") is preferred; English is a fallback.
 * Models are downloaded once through Google Play services.
 */
object Handwriting {
    private val languageTags = listOf("zxx-Zsym-x-math", "en-US")

    private const val TAG = "InkRecog"

    fun recognize(
        strokes: List<List<Pair<Float, Float>>>,
        scale: Float,
        onResult: (candidates: List<String>?, error: String?) -> Unit,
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
            Log.w(TAG, "no model identifier: $lastNameError")
            onResult(null, lastNameError ?: "no model")
            return
        }
        Log.i(TAG, "model=${identifier.languageTag} strokes=${strokes.size}")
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
        manager.isModelDownloaded(model)
            .addOnSuccessListener { downloaded ->
                Log.i(TAG, "downloaded=$downloaded")
                if (downloaded) {
                    runRecognition(model, ink, onResult)
                } else {
                    manager.download(model, DownloadConditions.Builder().build())
                        .addOnSuccessListener {
                            Log.i(TAG, "download ok")
                            runRecognition(model, ink, onResult)
                        }
                        .addOnFailureListener { e ->
                            Log.w(TAG, "download failed: ${e.message}")
                            onResult(null, e.message ?: "download failed")
                        }
                }
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "check failed: ${e.message}")
                onResult(null, e.message ?: "model check failed")
            }
    }

    private fun runRecognition(
        model: DigitalInkRecognitionModel,
        ink: Ink,
        onResult: (List<String>?, String?) -> Unit,
    ) {
        val recognizer = DigitalInkRecognition.getClient(DigitalInkRecognizerOptions.builder(model).build())
        recognizer.recognize(ink)
            .addOnSuccessListener { result ->
                val texts = result.candidates.map { it.text }.filter { it.isNotBlank() }
                Log.i(TAG, "candidates=$texts")
                if (texts.isEmpty()) onResult(null, "no match") else onResult(texts, null)
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "recognize failed: ${e.message}")
                onResult(null, e.message ?: "recognition failed")
            }
    }
}

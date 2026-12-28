package com.northfield.brinevault.cloud

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.northfield.brinevault.domain.AiCheckMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AiInspectionResult(
    val mode: AiCheckMode,
    val title: String,
    val summary: String,
    val guidance: String,
    val usedLiveGemini: Boolean,
)

class FirebaseAiAssistant(private val context: Context) {
    private val appContext = context.applicationContext

    suspend fun analyzeJarPhoto(
        mode: AiCheckMode,
        bitmap: Bitmap?,
        fermentLabel: String,
    ): AiInspectionResult = withContext(Dispatchers.IO) {
        val prompt = buildPrompt(mode, fermentLabel)
        val firebaseAvailable = runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)

        if (firebaseAvailable && bitmap != null) {
            val liveText = runCatching {
                val model = Firebase.ai.generativeModel("gemini-2.5-flash")
                val scaled = scaleBitmapForAi(bitmap)
                val response = model.generateContent(
                    content {
                        image(scaled)
                        text(prompt)
                    },
                )
                response.text?.trim()
            }.getOrNull()

            if (!liveText.isNullOrBlank()) {
                return@withContext AiInspectionResult(
                    mode = mode,
                    title = if (mode == AiCheckMode.SURFACE_FILM) {
                        "Gemini Surface Film Check"
                    } else {
                        "Gemini pH Strip Check"
                    },
                    summary = liveText,
                    guidance = SAFETY_DISCLAIMER,
                    usedLiveGemini = true,
                )
            }
        }

        offlineHeuristicFallback(mode, bitmap, fermentLabel)
    }

    private fun buildPrompt(mode: AiCheckMode, fermentLabel: String): String = when (mode) {
        AiCheckMode.SURFACE_FILM ->
            "You are a conservative food-fermentation assistant inspecting a $fermentLabel jar surface photo. " +
                "Distinguish flat, wrinkled white/cream kahm yeast from fuzzy, hairy, green, " +
                    "black, pink, or blue mold. " +
                "Never give medical advice; always recommend discarding if fuzzy mold or foul odor is present. " +
                "Reply in 3 concise bullet points: Observation, Risk Level (Low/Caution/Discard), Next Step."
        AiCheckMode.PH_STRIP ->
            "You are a culinary fermentation pH-strip assistant for $fermentLabel. " +
                "Estimate the approximate pH band from the indicator strip colors relative to the 4.6 pH FDA safety " +
                "threshold and 4.2 pH shelf-stable zone. State lighting caveats and recommend a calibrated pH meter " +
                "for borderline readings."
    }

    private fun offlineHeuristicFallback(
        mode: AiCheckMode,
        bitmap: Bitmap?,
        fermentLabel: String,
    ): AiInspectionResult {
        val toneHint = bitmap?.let { sampleDominantTone(it) }
        return when (mode) {
            AiCheckMode.SURFACE_FILM -> {
                val observation = toneHint ?: "Sample inspection mode (offline preview)"
                AiInspectionResult(
                    mode = mode,
                    title = "Offline Surface Assessment — $fermentLabel",
                    summary = "$observation. Flat, matte white/cream web-like film sitting evenly on brine " +
                        "usually indicates benign kahm yeast, whereas raised fuzzy tufts or green/black/pink " +
                        "colonies indicate mold spoilage.",
                    guidance = "Skim only flat non-fuzzy film if aroma is clean & tangy; discard entire batch " +
                        "if any fuzzy spots or putrid odor appear. $SAFETY_DISCLAIMER",
                    usedLiveGemini = false,
                )
            }
            AiCheckMode.PH_STRIP -> {
                val observation = toneHint ?: "Standard indicator strip reference"
                AiInspectionResult(
                    mode = mode,
                    title = "Offline pH Strip Reference — $fermentLabel",
                    summary = "$observation. Red/deep orange strips typically map to pH 3.2–4.2 (safe range); " +
                        "yellow-green transitions indicate pH 4.6+ requiring longer acidification or refrigeration.",
                    guidance = "Compare in neutral daylight against your strip chart and verify borderline (>4.4) " +
                        "batches with a calibrated digital pH probe. $SAFETY_DISCLAIMER",
                    usedLiveGemini = false,
                )
            }
        }
    }

    private fun scaleBitmapForAi(bitmap: Bitmap): Bitmap {
        val maxDim = 1024
        if (bitmap.width <= maxDim && bitmap.height <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private fun sampleDominantTone(bitmap: Bitmap): String {
        val cx = bitmap.width / 2
        val cy = bitmap.height / 2
        val pixel = bitmap.getPixel(cx.coerceIn(0, bitmap.width - 1), cy.coerceIn(0, bitmap.height - 1))
        val r = Color.red(pixel)
        val g = Color.green(pixel)
        val b = Color.blue(pixel)
        return when {
            r > 190 && g > 190 && b > 190 -> "High-luminance pale/white surface region detected"
            g > r + 25 && g > b + 20 -> "Green-tinted colony or pigment detected — inspect closely for mold"
            r > g + 35 && r > b + 35 -> "Warm red/amber pigment detected (gochugaru or acidic strip tone)"
            else -> "Balanced amber/earth tone sampled at center ($r,$g,$b)"
        }
    }

    companion object {
        const val SAFETY_DISCLAIMER =
            "Informational visual assist only — not medical or lab safety certification. When in doubt, throw it out."
    }
}

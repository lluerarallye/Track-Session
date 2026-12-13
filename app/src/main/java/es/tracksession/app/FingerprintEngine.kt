
package es.tracksession.app

import org.json.JSONObject
import java.io.File

object FingerprintEngine {

    fun createFingerprint(wav: File): Pair<String, Int> {

        val classNames = listOf(
            "com.github.quicklyric.fpcalcandroid.FpCalc",
            "com.quicklyric.fpcalcandroid.FpCalc",
            "com.github.quicklyric.fpcalc.FpCalc"
        )

        var lastError: Throwable? = null

        for (name in classNames) {
            try {
                val cls = Class.forName(name)

                val method = cls.methods.first {
                    it.name == "fpCalc" &&
                    it.parameterTypes.size == 1
                }

                val args = arrayOf(
                    "-length",
                    "20",
                    wav.absolutePath
                )

                val output = method.invoke(null, args as Any) as String

                val json = runCatching {
                    JSONObject(output)
                }.getOrNull()

                if (json != null) {
                    val fingerprint =
                        json.optString("fingerprint")

                    val duration =
                        json.optDouble("duration", 20.0).toInt()

                    if (fingerprint.isNotBlank()) {
                        return fingerprint to duration
                    }
                }

                val fingerprint = Regex(
                    "(?m)^FINGERPRINT=(.+)$"
                ).find(output)?.groupValues?.get(1)?.trim()

                val duration = Regex(
                    "(?m)^DURATION=([0-9.]+)$"
                ).find(output)?.groupValues?.get(1)
                    ?.toDoubleOrNull()?.toInt() ?: 20

                if (!fingerprint.isNullOrBlank()) {
                    return fingerprint to duration
                }

                throw IllegalStateException(
                    "Formato de huella no reconocido"
                )

            } catch (e: Throwable) {
                lastError = e
            }
        }

        throw IllegalStateException(
            "No se pudo cargar Chromaprint: ${lastError?.message}"
        )
    }
}

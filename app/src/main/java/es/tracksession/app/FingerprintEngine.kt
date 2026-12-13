
package es.tracksession.app

import com.geecko.fpcalc.FpCalc
import java.io.File

object FingerprintEngine {

    fun createFingerprint(wav: File): Pair<String, Int> {

        val args = arrayOf(
            "-length",
            "20",
            wav.absolutePath
        )

        val output = FpCalc.fpCalc(args)

        val fingerprint = Regex(
            "(?m)^FINGERPRINT=(.+)$"
        ).find(output)?.groupValues?.get(1)?.trim()

        val duration = Regex(
            "(?m)^DURATION=([0-9.]+)$"
        ).find(output)?.groupValues?.get(1)
            ?.toDoubleOrNull()?.toInt() ?: 20

        if (fingerprint.isNullOrBlank()) {
            throw IllegalStateException(
                "Chromaprint no ha generado la huella musical"
            )
        }

        return fingerprint to duration
    }
}

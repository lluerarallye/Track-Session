
package es.tracksession.app

import android.app.*
import android.content.Intent
import android.media.*
import android.os.Build
import android.os.IBinder
import android.util.Log
import kotlin.concurrent.thread
import java.io.*
import java.text.SimpleDateFormat
import java.util.*

class ListenService : Service() {

    @Volatile private var running = false
    private var recorder: AudioRecord? = null
    private var worker: Thread? = null

    private val sampleRate = 44100
    private val chunkSeconds = 20

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        startForeground(9, notification())
        if (!running) beginCapture()
        return START_NOT_STICKY
    }

    private fun beginCapture() {
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        if (minBuffer <= 0) {
            stopSelf()
            return
        }

        recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBuffer * 2, sampleRate * 2)
        )

        if (recorder?.state != AudioRecord.STATE_INITIALIZED) {
            stopSelf()
            return
        }

        running = true
        recorder?.startRecording()

        worker = thread(name = "TrackSessionRecognition") {
            val chunk = ShortArray(sampleRate * chunkSeconds)

            while (running) {
                var offset = 0

                while (offset < chunk.size && running) {
                    val n = recorder?.read(
                        chunk,
                        offset,
                        chunk.size - offset
                    ) ?: -1

                    if (n <= 0) break
                    offset += n
                }

                if (!running || offset < sampleRate * 12) continue

                try {
                    val wav = File(
                        cacheDir,
                        "tracksession_${System.currentTimeMillis()}.wav"
                    )

                    writeWav(wav, chunk, offset)
                    recognize(wav, offset / sampleRate)
                    wav.delete()

                } catch (t: Throwable) {
                    Log.e("TRACK_SESSION", "Recognition failed", t)
                    saveStatus("Error: ${t.message}")
                }
            }
        }
    }

    private fun recognize(wav: File, seconds: Int) {
        val prefs = getSharedPreferences(
            "track_session",
            MODE_PRIVATE
        )

        val appKey = prefs.getString("app_key", "").orEmpty()
        val userKey = prefs.getString("user_key", "").orEmpty()

        val (fingerprint, duration) =
            FingerprintEngine.createFingerprint(wav)

        val match = AcoustIdClient.lookup(
            fingerprint,
            duration.coerceAtLeast(seconds),
            appKey,
            userKey.ifBlank { null }
        )

        if (match == null || match.score < 0.55) {
            saveStatus("Sin coincidencia · ${timeNow()}")
            return
        }

        val line = "${timeNow()} · ${match.artist} — ${match.title} (${(match.score * 100).toInt()}%)"

        val old = prefs.getString("history", "").orEmpty()

        if (!old.contains("${match.artist} — ${match.title}")) {
            prefs.edit().putString(
                "history",
                (line + if (old.isBlank()) "" else "\n$old").take(12000)
            ).apply()
        }

        saveStatus("Identificada: ${match.artist} — ${match.title}")
    }

    private fun saveStatus(value: String) {
        getSharedPreferences("track_session", MODE_PRIVATE)
            .edit()
            .putString("last_status", value)
            .apply()
    }

    private fun timeNow() =
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

    private fun writeWav(file: File, samples: ShortArray, count: Int) {
        val dataBytes = count * 2

        DataOutputStream(
            BufferedOutputStream(FileOutputStream(file))
        ).use { out ->
            out.writeBytes("RIFF")
            writeLeInt(out, 36 + dataBytes)
            out.writeBytes("WAVE")
            out.writeBytes("fmt ")
            writeLeInt(out, 16)
            writeLeShort(out, 1)
            writeLeShort(out, 1)
            writeLeInt(out, sampleRate)
            writeLeInt(out, sampleRate * 2)
            writeLeShort(out, 2)
            writeLeShort(out, 16)
            out.writeBytes("data")
            writeLeInt(out, dataBytes)

            for (i in 0 until count) {
                writeLeShort(out, samples[i].toInt())
            }
        }
    }

    private fun writeLeInt(out: DataOutputStream, v: Int) {
        out.writeByte(v and 255)
        out.writeByte((v shr 8) and 255)
        out.writeByte((v shr 16) and 255)
        out.writeByte((v shr 24) and 255)
    }

    private fun writeLeShort(out: DataOutputStream, v: Int) {
        out.writeByte(v and 255)
        out.writeByte((v shr 8) and 255)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                "track_session",
                "TRACK SESSION",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun notification(): Notification {
        val builder =
            if (Build.VERSION.SDK_INT >= 26)
                Notification.Builder(this, "track_session")
            else
                Notification.Builder(this)

        return builder
            .setContentTitle("TRACK SESSION está escuchando")
            .setContentText("Analizando música cada 20 segundos")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        running = false

        try {
            recorder?.stop()
        } catch (_: Exception) {}

        recorder?.release()
        recorder = null
        worker?.join(700)

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}


package es.tracksession.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.widget.*
import android.graphics.Color

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var appKey: EditText
    private lateinit var userKey: EditText
    private lateinit var history: TextView
    private val requestCode = 41
    private val prefs by lazy {
        getSharedPreferences("track_session", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(30, 34, 30, 24)
            setBackgroundColor(Color.rgb(16, 21, 29))
        }

        fun text(value: String, size: Float, color: Int = Color.WHITE) =
            TextView(this).apply {
                this.text = value
                textSize = size
                setTextColor(color)
            }

        root.addView(text("TRACK SESSION", 27f))
        root.addView(text("RECONOCIMIENTO MUSICAL", 14f))

        status = text("LISTO PARA CONFIGURAR", 17f)
        root.addView(status)

        root.addView(text("Application API Key", 14f))

        appKey = EditText(this).apply {
            hint = "Clave AcoustID"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setText(prefs.getString("app_key", ""))
        }
        root.addView(appKey)

        root.addView(text("User API Key", 14f))

        userKey = EditText(this).apply {
            hint = "Clave personal (opcional)"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setText(prefs.getString("user_key", ""))
        }
        root.addView(userKey)

        root.addView(Button(this).apply {
            text = "GUARDAR CLAVES"
            setOnClickListener {
                prefs.edit()
                    .putString("app_key", appKey.text.toString().trim())
                    .putString("user_key", userKey.text.toString().trim())
                    .apply()
                Toast.makeText(
                    this@MainActivity,
                    "Claves guardadas",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })

        root.addView(Button(this).apply {
            text = "INICIAR SESIÓN"
            setOnClickListener { checkAndStart() }
        })

        root.addView(Button(this).apply {
            text = "DETENER ESCUCHA"
            setOnClickListener {
                stopService(Intent(this@MainActivity, ListenService::class.java))
                status.text = "ESCUCHA DETENIDA"
            }
        })

        root.addView(text("CANCIONES IDENTIFICADAS", 18f))

        history = text("Todavía no hay canciones reconocidas.", 14f)
        root.addView(history)

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        val saved = prefs.getString("history", "").orEmpty()
        history.text = if (saved.isBlank())
            "Todavía no hay canciones reconocidas."
        else saved
    }

    private fun checkAndStart() {
        if (appKey.text.toString().isBlank()) {
            status.text = "FALTA LA CLAVE ACOUSTID"
            return
        }

        prefs.edit()
            .putString("app_key", appKey.text.toString().trim())
            .putString("user_key", userKey.text.toString().trim())
            .apply()

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                requestCode
            )
            return
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                requestCode + 1
            )
            return
        }

        val intent = Intent(this, ListenService::class.java)

        if (Build.VERSION.SDK_INT >= 26)
            startForegroundService(intent)
        else
            startService(intent)

        status.text = "ESCUCHANDO MÚSICA"
    }

    override fun onRequestPermissionsResult(
        code: Int,
        permissions: Array<out String>,
        results: IntArray
    ) {
        super.onRequestPermissionsResult(code, permissions, results)

        if (results.isNotEmpty() &&
            results.all { it == PackageManager.PERMISSION_GRANTED }) {
            checkAndStart()
        } else {
            Toast.makeText(
                this,
                "Necesitamos permiso de micrófono",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}

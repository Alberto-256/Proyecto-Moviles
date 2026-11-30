package com.example.calendario

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment

class HomeActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_DESTINO = "destino"
    }

    private lateinit var navCalendario: View
    private lateinit var navRutinas: View
    private lateinit var navNotas: View
    private lateinit var navMas: View

    private var destinoActual: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_home)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        navCalendario = findViewById(R.id.navCalendario)
        navRutinas = findViewById(R.id.navRutinas)
        navNotas = findViewById(R.id.navNotas)
        navMas = findViewById(R.id.navMas)

        navCalendario.setOnClickListener { mostrar("calendario") }
        navRutinas.setOnClickListener { mostrar("rutinas") }
        navNotas.setOnClickListener { mostrar("notas") }
        navMas.setOnClickListener { mostrar("mas") }

        val destinoExtra = intent?.getStringExtra(EXTRA_DESTINO)
        if (destinoExtra != null) {
            mostrar(destinoExtra)
        } else if (savedInstanceState == null) {
            mostrar("calendario")
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_DESTINO)?.let { destino ->
            mostrar(destino)
        }
    }

    private fun mostrar(destino: String) {
        if (destino == destinoActual && supportFragmentManager.findFragmentById(R.id.fragmentContainer) != null) {
            actualizarAlpha(destino)
            return
        }

        destinoActual = destino
        actualizarAlpha(destino)

        val fragment: Fragment = when (destino) {
            "rutinas" -> RutinasFragment()
            "notas" -> NotasFragment()
            "mas" -> MasFragment()
            else -> CalendarFragment()
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    private fun actualizarAlpha(destino: String) {
        val botones = listOf(
            "calendario" to navCalendario,
            "rutinas" to navRutinas,
            "notas" to navNotas,
            "mas" to navMas
        )

        botones.forEach { (clave, vista) ->
            val activo = clave == destino
            vista.alpha = if (activo) 1f else 0.5f
            vista.isSelected = activo
            vista.invalidate()
        }
    }
}
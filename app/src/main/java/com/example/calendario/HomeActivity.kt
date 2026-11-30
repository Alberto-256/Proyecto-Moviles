package com.example.calendario

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment

class HomeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_home)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<View>(R.id.navCalendario).setOnClickListener {
            mostrar("calendario")
        }

        findViewById<View>(R.id.navRutinas).setOnClickListener {
            mostrar("rutinas")
        }

        findViewById<View>(R.id.navNotas).setOnClickListener {
            mostrar("notas")
        }

        findViewById<View>(R.id.navMas).setOnClickListener {
            mostrar("mas")
        }

        if (savedInstanceState == null)
            mostrar("calendario")
    }

    private fun mostrar(destino: String) {
        val navCalendario = findViewById<View>(R.id.navCalendario)
        val navRutinas = findViewById<View>(R.id.navRutinas)
        val navNotas = findViewById<View>(R.id.navNotas)
        val navMas = findViewById<View>(R.id.navMas)

        navCalendario.alpha = 0.5f
        navRutinas.alpha = 0.5f
        navNotas.alpha = 0.5f
        navMas.alpha = 0.5f

        val fragment: Fragment
        val botonActivo: View

        when (destino) {
            "rutinas" -> {
                fragment = RutinasFragment()
                botonActivo = navRutinas
            }

            "notas" -> {
                fragment = NotasFragment()
                botonActivo = navNotas
            }

            "mas" -> {
                fragment = MasFragment()
                botonActivo = navMas
            }

            else -> {
                fragment = CalendarFragment()
                botonActivo = navCalendario
            }
        }

        botonActivo.alpha = 1f

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment).commit()
    }
}
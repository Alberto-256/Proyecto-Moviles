package com.example.calendario

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment

class RutinasFragment : Fragment(R.layout.fragment_rutinas) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<View>(R.id.btnMisRutinas).setOnClickListener {
            val intent = Intent(requireContext(), MisRutinasActivity::class.java).apply {
                putExtra(MisRutinasActivity.EXTRA_MODO, MisRutinasActivity.MODO_MIAS)
            }
            startActivity(intent)
        }

        view.findViewById<View>(R.id.btnCompartidas).setOnClickListener {
            val intent = Intent(requireContext(), MisRutinasActivity::class.java).apply {
                putExtra(MisRutinasActivity.EXTRA_MODO, MisRutinasActivity.MODO_COMPARTIDAS)
            }
            startActivity(intent)
        }

        view.findViewById<View>(R.id.btnUnirme).setOnClickListener {
            startActivity(Intent(requireContext(), UnirmeCodigoActivity::class.java))
        }

        view.findViewById<View>(R.id.btnCrear).setOnClickListener {
            startActivity(Intent(requireContext(), CrearRutinaActivity::class.java))
        }
    }
}
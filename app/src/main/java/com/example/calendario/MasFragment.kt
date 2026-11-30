package com.example.calendario

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RatingBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.content.Intent

class MasFragment : Fragment(R.layout.fragment_mas) {

    private enum class SubvistaMas {
        PRINCIPAL,
        CONTACTO,
        CALIFICAR
    }

    private enum class TipoContacto {
        COMENTARIO,
        REPORTE
    }

    private lateinit var layoutVistaMas: LinearLayout
    private lateinit var layoutVistaContacto: ScrollView
    private lateinit var layoutVistaCalificar: ScrollView

    private lateinit var tvInicialPerfil: TextView
    private lateinit var tvNombrePerfil: TextView
    private lateinit var tvCorreoPerfil: TextView
    private lateinit var cardPerfilMas: MaterialCardView
    private lateinit var cardOpcionContacto: MaterialCardView
    private lateinit var cardOpcionCalificar: MaterialCardView
    private lateinit var cardCerrarSesion: MaterialCardView

    private lateinit var btnVolverDesdeContacto: ImageView
    private lateinit var etAsuntoContacto: EditText
    private lateinit var btnTipoComentario: MaterialButton
    private lateinit var btnTipoReporte: MaterialButton
    private lateinit var etMensajeContacto: EditText
    private lateinit var btnEnviarContacto: MaterialButton

    private lateinit var btnVolverDesdeCalificar: ImageView
    private lateinit var ratingBar: RatingBar
    private lateinit var etComentarioCalificacion: EditText
    private lateinit var btnEnviarCalificacion: MaterialButton

    private lateinit var overlayGraciasCalificacion: View
    private lateinit var cardModalGraciasCalificacion: MaterialCardView
    private lateinit var btnEntendidoGracias: MaterialButton

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private var subvistaActual = SubvistaMas.PRINCIPAL
    private var tipoContactoSeleccionado = TipoContacto.COMENTARIO

    private val azulPrimario = Color.parseColor("#1176A8")
    private val grisTextoSecundario = Color.parseColor("#5E6A75")
    private val grisBorde = Color.parseColor("#CBD5E1")
    private val blanco = Color.WHITE

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        vincularVistas(view)
        configurarListeners()
        configurarBotonAtras()

        mostrarSubvista(SubvistaMas.PRINCIPAL)
        ocultarModalGracias()
        cargarUsuarioEnSesion()
    }

    private fun vincularVistas(view: View) {
        layoutVistaMas = view.findViewById(R.id.layoutVistaMas)
        layoutVistaContacto = view.findViewById(R.id.layoutVistaContacto)
        layoutVistaCalificar = view.findViewById(R.id.layoutVistaCalificar)

        tvInicialPerfil = view.findViewById(R.id.tvInicialPerfil)
        tvNombrePerfil = view.findViewById(R.id.tvNombrePerfil)
        tvCorreoPerfil = view.findViewById(R.id.tvCorreoPerfil)
        cardPerfilMas = view.findViewById(R.id.cardPerfilMas)
        cardOpcionContacto = view.findViewById(R.id.cardOpcionContacto)
        cardOpcionCalificar = view.findViewById(R.id.cardOpcionCalificar)
        cardCerrarSesion = view.findViewById(R.id.cardCerrarSesion)

        btnVolverDesdeContacto = view.findViewById(R.id.btnVolverDesdeContacto)
        etAsuntoContacto = view.findViewById(R.id.etAsuntoContacto)
        btnTipoComentario = view.findViewById(R.id.btnTipoComentario)
        btnTipoReporte = view.findViewById(R.id.btnTipoReporte)
        etMensajeContacto = view.findViewById(R.id.etMensajeContacto)
        btnEnviarContacto = view.findViewById(R.id.btnEnviarContacto)

        btnVolverDesdeCalificar = view.findViewById(R.id.btnVolverDesdeCalificar)
        ratingBar = view.findViewById(R.id.ratingBar)
        etComentarioCalificacion = view.findViewById(R.id.etComentarioCalificacion)
        btnEnviarCalificacion = view.findViewById(R.id.btnEnviarCalificacion)

        overlayGraciasCalificacion = view.findViewById(R.id.overlayGraciasCalificacion)
        cardModalGraciasCalificacion = view.findViewById(R.id.cardModalGraciasCalificacion)
        btnEntendidoGracias = view.findViewById(R.id.btnEntendidoGracias)
    }

    private fun cargarUsuarioEnSesion() {
        val user = auth.currentUser
        val fallbackNombre = user?.displayName?.takeIf { it.isNotBlank() }
            ?: getString(R.string.user_name)
        val fallbackCorreo = user?.email?.takeIf { it.isNotBlank() }
            ?: getString(R.string.user_mail)

        pintarPerfil(fallbackNombre, fallbackCorreo)

        val uid = user?.uid ?: return
        db.collection("users").document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (!isAdded || !doc.exists()) return@addOnSuccessListener

                val nombreDoc = (doc.getString("name") ?: doc.getString("nombre"))
                    ?.trim()
                    .orEmpty()
                val correoDoc = (doc.getString("email") ?: doc.getString("correo"))
                    ?.trim()
                    .orEmpty()

                pintarPerfil(
                    nombre = nombreDoc.ifEmpty { fallbackNombre },
                    correo = correoDoc.ifEmpty { fallbackCorreo }
                )
            }
    }

    private fun pintarPerfil(nombre: String, correo: String) {
        tvNombrePerfil.text = nombre
        tvCorreoPerfil.text = correo

        val fuenteInicial = nombre.trim().ifEmpty { correo.trim() }
        tvInicialPerfil.text = fuenteInicial.firstOrNull()
            ?.uppercaseChar()
            ?.toString()
            ?: "U"
    }

    private fun configurarListeners() {
        cardPerfilMas.setOnClickListener {
            Toast.makeText(
                requireContext(),
                "${tvNombrePerfil.text} (${tvCorreoPerfil.text})",
                Toast.LENGTH_SHORT
            ).show()
        }

        cardOpcionContacto.setOnClickListener {
            actualizarEstiloTipoContacto(TipoContacto.COMENTARIO)
            mostrarSubvista(SubvistaMas.CONTACTO)
        }

        cardOpcionCalificar.setOnClickListener {
            mostrarSubvista(SubvistaMas.CALIFICAR)
        }

        cardCerrarSesion.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.close_sesion)
                .setMessage("¿Seguro que quieres cerrar tu sesión actual?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton(R.string.close_sesion) { _, _ ->
                    auth.signOut()
                    val intent = Intent(requireContext(), MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    requireActivity().finish()
                }
                .show()
        }

        btnVolverDesdeContacto.setOnClickListener {
            mostrarSubvista(SubvistaMas.PRINCIPAL)
        }

        btnTipoComentario.setOnClickListener {
            actualizarEstiloTipoContacto(TipoContacto.COMENTARIO)
        }

        btnTipoReporte.setOnClickListener {
            actualizarEstiloTipoContacto(TipoContacto.REPORTE)
        }

        btnEnviarContacto.setOnClickListener {
            val asunto = etAsuntoContacto.text.toString().trim()
            val mensaje = etMensajeContacto.text.toString().trim()

            if (asunto.isEmpty()) {
                etAsuntoContacto.error = "Escribe un asunto"
                etAsuntoContacto.requestFocus()
                return@setOnClickListener
            }

            if (mensaje.isEmpty()) {
                etMensajeContacto.error = "Escribe un mensaje"
                etMensajeContacto.requestFocus()
                return@setOnClickListener
            }

            Toast.makeText(
                requireContext(),
                "Mensaje enviado (${if (tipoContactoSeleccionado == TipoContacto.COMENTARIO) "Comentario" else "Reporte"})",
                Toast.LENGTH_SHORT
            ).show()

            etAsuntoContacto.text.clear()
            etMensajeContacto.text.clear()
            mostrarSubvista(SubvistaMas.PRINCIPAL)
        }

        btnVolverDesdeCalificar.setOnClickListener {
            mostrarSubvista(SubvistaMas.PRINCIPAL)
        }

        btnEnviarCalificacion.setOnClickListener {
            mostrarModalGracias()
        }

        btnEntendidoGracias.setOnClickListener {
            ocultarModalGracias()
            etComentarioCalificacion.text.clear()
            mostrarSubvista(SubvistaMas.PRINCIPAL)
        }

        overlayGraciasCalificacion.setOnClickListener {
            ocultarModalGracias()
        }
    }

    private fun configurarBotonAtras() {
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    when {
                        cardModalGraciasCalificacion.visibility == View.VISIBLE -> {
                            ocultarModalGracias()
                        }
                        subvistaActual != SubvistaMas.PRINCIPAL -> {
                            mostrarSubvista(SubvistaMas.PRINCIPAL)
                        }
                        else -> {
                            isEnabled = false
                            requireActivity().onBackPressedDispatcher.onBackPressed()
                        }
                    }
                }
            }
        )
    }

    private fun mostrarSubvista(subvista: SubvistaMas) {
        subvistaActual = subvista
        layoutVistaMas.visibility = if (subvista == SubvistaMas.PRINCIPAL) View.VISIBLE else View.GONE
        layoutVistaContacto.visibility = if (subvista == SubvistaMas.CONTACTO) View.VISIBLE else View.GONE
        layoutVistaCalificar.visibility = if (subvista == SubvistaMas.CALIFICAR) View.VISIBLE else View.GONE
    }

    private fun actualizarEstiloTipoContacto(tipo: TipoContacto) {
        tipoContactoSeleccionado = tipo

        if (tipo == TipoContacto.COMENTARIO) {
            btnTipoComentario.backgroundTintList = ColorStateList.valueOf(azulPrimario)
            btnTipoComentario.setTextColor(blanco)
            btnTipoComentario.strokeWidth = 0

            btnTipoReporte.backgroundTintList = ColorStateList.valueOf(blanco)
            btnTipoReporte.setTextColor(grisTextoSecundario)
            btnTipoReporte.strokeColor = ColorStateList.valueOf(grisBorde)
            btnTipoReporte.strokeWidth = dp(1)
        } else {
            btnTipoReporte.backgroundTintList = ColorStateList.valueOf(azulPrimario)
            btnTipoReporte.setTextColor(blanco)
            btnTipoReporte.strokeWidth = 0

            btnTipoComentario.backgroundTintList = ColorStateList.valueOf(blanco)
            btnTipoComentario.setTextColor(grisTextoSecundario)
            btnTipoComentario.strokeColor = ColorStateList.valueOf(grisBorde)
            btnTipoComentario.strokeWidth = dp(1)
        }
    }

    private fun mostrarModalGracias() {
        overlayGraciasCalificacion.visibility = View.VISIBLE
        cardModalGraciasCalificacion.visibility = View.VISIBLE
    }

    private fun ocultarModalGracias() {
        cardModalGraciasCalificacion.visibility = View.GONE
        overlayGraciasCalificacion.visibility = View.GONE
    }

    private fun dp(valor: Int): Int = (valor * resources.displayMetrics.density).toInt()
}
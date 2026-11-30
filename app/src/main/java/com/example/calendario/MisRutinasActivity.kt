package com.example.calendario

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MisRutinasActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_MODO = "modo_rutinas"
        const val MODO_MIAS = "mias"
        const val MODO_COMPARTIDAS = "compartidas"
    }

    data class RutinaResumen(
        val id: String,
        val name: String,
        val color: String,
        val role: String,
        val scheduleSummary: String,
        val createdAtMillis: Long
    )

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    private lateinit var tvTitulo: TextView
    private lateinit var btnOrden: MaterialButton
    private lateinit var rvRutinas: RecyclerView
    private lateinit var tvEstado: TextView

    private var modo: String = MODO_MIAS
    private var ordenarPorNombre: Boolean = false
    private var rutinasCargadas: List<RutinaResumen> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_mis_rutinas)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        modo = intent.getStringExtra(EXTRA_MODO)?.lowercase() ?: MODO_MIAS
        if (modo != MODO_MIAS && modo != MODO_COMPARTIDAS) {
            modo = MODO_MIAS
        }

        tvTitulo = findViewById(R.id.tvTituloMisRutinas)
        btnOrden = findViewById(R.id.btnOrdenRutinas)
        rvRutinas = findViewById(R.id.rvMisRutinas)
        tvEstado = findViewById(R.id.tvEstadoMisRutinas)

        configurarTextosPorModo()

        rvRutinas.layoutManager = LinearLayoutManager(this)

        findViewById<ImageButton>(R.id.btnBackMisRutinas).setOnClickListener {
            finish()
        }

        btnOrden.setOnClickListener {
            ordenarPorNombre = !ordenarPorNombre
            btnOrden.text = if (ordenarPorNombre) "A-Z" else "Recientes"
            renderizarLista()
        }
    }

    override fun onResume() {
        super.onResume()
        cargarRutinas()
    }

    private fun configurarTextosPorModo() {
        if (modo == MODO_COMPARTIDAS) {
            tvTitulo.text = "Rutinas compartidas"
            tvEstado.text = "Aún no te has unido a rutinas por código."
        } else {
            tvTitulo.text = getString(R.string.routines_mine)
            tvEstado.text = "Aún no tienes rutinas creadas."
        }
    }

    private fun cargarRutinas() {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            mostrarEstadoVacio("Inicia sesión para ver tus rutinas.")
            return
        }

        tvEstado.visibility = View.GONE

        val baseQuery = db.collectionGroup("members")
            .whereEqualTo("uid", uid)

        val consultaMembresias = if (modo == MODO_COMPARTIDAS) {
            baseQuery.whereIn("role", listOf("guest", "moderator"))
        } else {
            baseQuery.whereEqualTo("role", "owner")
        }

        consultaMembresias.get()
            .addOnSuccessListener { snap ->
                val membresiasFiltradas = snap.documents.mapNotNull { doc ->
                    val role = doc.getString("role") ?: "guest"
                    val routineId = doc.reference.parent.parent?.id
                    if (routineId.isNullOrBlank()) return@mapNotNull null
                    routineId to role
                }.distinctBy { it.first }

                if (membresiasFiltradas.isEmpty()) {
                    rutinasCargadas = emptyList()
                    renderizarLista()
                    return@addOnSuccessListener
                }

                val resultados = mutableListOf<RutinaResumen>()
                var completados = 0

                membresiasFiltradas.forEach { (routineId, role) ->
                    db.collection("routines").document(routineId).get()
                        .addOnSuccessListener { routineDoc ->
                            if (routineDoc.exists()) {
                                val name = routineDoc.getString("name").orEmpty().ifBlank { "Sin nombre" }
                                val color = routineDoc.getString("color") ?: "#137AAE"
                                @Suppress("UNCHECKED_CAST")
                                val schedule = routineDoc.get("schedule") as? Map<String, Map<String, String>>
                                val scheduleSummary = formatearResumenHorario(schedule)
                                val createdAt = (routineDoc.get("createdAt") as? Timestamp)?.toDate()?.time ?: 0L
                                resultados.add(
                                    RutinaResumen(
                                        id = routineDoc.id,
                                        name = name,
                                        color = color,
                                        role = role,
                                        scheduleSummary = scheduleSummary,
                                        createdAtMillis = createdAt
                                    )
                                )
                            }
                        }
                        .addOnCompleteListener {
                            completados++
                            if (completados == membresiasFiltradas.size) {
                                rutinasCargadas = resultados
                                renderizarLista()
                            }
                        }
                }
            }
            .addOnFailureListener { e ->
                mostrarEstadoVacio(e.localizedMessage ?: "No se pudieron cargar las rutinas.")
            }
    }

    private fun formatearResumenHorario(schedule: Map<String, Map<String, String>>?): String {
        if (schedule.isNullOrEmpty()) return "Sin horario"
        val ordenDias = listOf(
            "lunes" to "L",
            "martes" to "M",
            "miercoles" to "Mi",
            "jueves" to "J",
            "viernes" to "V",
            "sabado" to "S",
            "domingo" to "D"
        )
        val partes = ordenDias.mapNotNull { (clave, etiqueta) ->
            val tramo = schedule[clave] ?: return@mapNotNull null
            val inicio = tramo["startTime"].orEmpty()
            val fin = tramo["endTime"].orEmpty()
            if (inicio.isBlank() || fin.isBlank()) null else "$etiqueta $inicio - $fin"
        }
        return if (partes.isEmpty()) "Sin horario" else partes.joinToString(" · ")
    }

    private fun renderizarLista() {
        val listaOrdenada = if (ordenarPorNombre) {
            rutinasCargadas.sortedBy { it.name.lowercase() }
        } else {
            rutinasCargadas.sortedByDescending { it.createdAtMillis }
        }

        if (listaOrdenada.isEmpty()) {
            configurarTextosPorModo()
            tvEstado.visibility = View.VISIBLE
            rvRutinas.adapter = null
            return
        }

        tvEstado.visibility = View.GONE
        rvRutinas.adapter = RutinasAdapter(listaOrdenada) { rutina ->
            val intent = Intent(this, DetalleRutinaActivity::class.java).apply {
                putExtra(DetalleRutinaActivity.EXTRA_ROUTINE_ID, rutina.id)
            }
            startActivity(intent)
        }
    }

    private fun mostrarEstadoVacio(mensaje: String) {
        rvRutinas.adapter = null
        tvEstado.text = mensaje
        tvEstado.visibility = View.VISIBLE
    }
}
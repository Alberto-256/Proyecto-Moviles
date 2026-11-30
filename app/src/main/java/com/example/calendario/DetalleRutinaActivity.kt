package com.example.calendario

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.util.UUID

class DetalleRutinaActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ROUTINE_ID = "routine_id"
    }

    private data class MiembroItem(
        val uid: String,
        val nombre: String,
        val role: String
    )

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    private lateinit var routineId: String
    private var currentUid: String? = null

    private lateinit var tvNombreRutina: TextView
    private lateinit var tvRolBadge: TextView
    private lateinit var viewColor: View
    private lateinit var tvHorario: TextView
    private lateinit var tvCodigoInvitacion: TextView
    private lateinit var tvEstadoCodigo: TextView
    private lateinit var btnCopiarCodigo: TextView
    private lateinit var btnCambiarCodigo: TextView
    private lateinit var btnToggleCodigo: TextView
    private lateinit var llListaMiembros: LinearLayout
    private lateinit var btnAccionInferior: TextView

    private var codigoActual: String? = null
    private var codigoActivo: Boolean = false
    private var miembrosActuales: List<MiembroItem> = emptyList()
    private var miRolActual: String = "guest"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_detalle_rutina)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        routineId = intent.getStringExtra(EXTRA_ROUTINE_ID).orEmpty()
        if (routineId.isBlank()) {
            finish()
            return
        }

        currentUid = auth.currentUser?.uid

        tvNombreRutina = findViewById(R.id.tvNombreRutinaDetalle)
        tvRolBadge = findViewById(R.id.tvRolBadgeDetalle)
        viewColor = findViewById(R.id.viewColorDetalle)
        tvHorario = findViewById(R.id.tvHorarioDetalle)
        tvCodigoInvitacion = findViewById(R.id.tvCodigoInvitacion)
        tvEstadoCodigo = findViewById(R.id.tvEstadoCodigo)
        btnCopiarCodigo = findViewById(R.id.btnCopiarCodigo)
        btnCambiarCodigo = findViewById(R.id.btnCambiarCodigo)
        btnToggleCodigo = findViewById(R.id.btnToggleCodigo)
        llListaMiembros = findViewById(R.id.llListaMiembros)
        btnAccionInferior = findViewById(R.id.btnAccionInferiorRutina)

        findViewById<ImageButton>(R.id.btnBackDetalle).setOnClickListener { finish() }

        btnCopiarCodigo.setOnClickListener { copiarCodigo() }
        btnToggleCodigo.setOnClickListener { alternarEstadoCodigo() }
        btnCambiarCodigo.setOnClickListener { cambiarCodigo() }
        btnAccionInferior.setOnClickListener { manejarAccionInferior() }

        cargarDetalleRutina()
        cargarCodigoInvitacion()
        cargarMiembros()
    }

    private fun cargarDetalleRutina() {
        db.collection("routines").document(routineId).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    finish()
                    return@addOnSuccessListener
                }
                tvNombreRutina.text = doc.getString("name").orEmpty()
                val colorHex = doc.getString("color") ?: "#137AAE"
                val drawable = viewColor.background as? GradientDrawable
                val parsed = runCatching { Color.parseColor(colorHex) }.getOrElse { Color.parseColor("#137AAE") }
                drawable?.setColor(parsed) ?: viewColor.setBackgroundColor(parsed)

                @Suppress("UNCHECKED_CAST")
                val schedule = doc.get("schedule") as? Map<String, Map<String, String>>
                tvHorario.text = formatearResumenHorario(schedule)
            }
    }

    private fun cargarCodigoInvitacion() {
        db.collection("inviteCodes")
            .whereEqualTo("routineId", routineId)
            .limit(1)
            .get()
            .addOnSuccessListener { snap ->
                val doc = snap.documents.firstOrNull()
                if (doc == null) {
                    codigoActual = null
                    codigoActivo = false
                    tvCodigoInvitacion.text = "Sin código"
                    tvEstadoCodigo.text = "Inactivo"
                    btnToggleCodigo.text = "Activar"
                } else {
                    codigoActual = doc.id
                    codigoActivo = doc.getBoolean("active") ?: false
                    tvCodigoInvitacion.text = doc.id
                    tvEstadoCodigo.text = if (codigoActivo) "Activo" else "Desactivado"
                    btnToggleCodigo.text = if (codigoActivo) "Desactivar" else "Activar"
                }
            }
            .addOnFailureListener {
                tvCodigoInvitacion.text = "No disponible"
                tvEstadoCodigo.text = ""
            }
    }

    private fun copiarCodigo() {
        val code = codigoActual
        if (code.isNullOrBlank()) {
            Toast.makeText(this, "No hay código para copiar.", Toast.LENGTH_SHORT).show()
            return
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Código de invitación", code))
        Toast.makeText(this, "Código copiado.", Toast.LENGTH_SHORT).show()
    }

    private fun alternarEstadoCodigo() {
        if (miRolActual != "owner") {
            Toast.makeText(this, "Solo el dueño puede modificar el código.", Toast.LENGTH_SHORT).show()
            return
        }
        val code = codigoActual ?: return
        val nuevoEstado = !codigoActivo
        db.collection("inviteCodes").document(code)
            .update("active", nuevoEstado)
            .addOnSuccessListener {
                codigoActivo = nuevoEstado
                tvEstadoCodigo.text = if (codigoActivo) "Activo" else "Desactivado"
                btnToggleCodigo.text = if (codigoActivo) "Desactivar" else "Activar"
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, e.localizedMessage ?: "No se pudo actualizar el código.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun cambiarCodigo() {
        if (miRolActual != "owner") {
            Toast.makeText(this, "Solo el dueño puede cambiar el código.", Toast.LENGTH_SHORT).show()
            return
        }
        val uid = currentUid ?: return
        val nuevoCodigo = UUID.randomUUID().toString().replace("-", "").take(10).uppercase()
        val anteriorCodigo = codigoActual

        val nuevoDocRef = db.collection("inviteCodes").document(nuevoCodigo)
        val datos = hashMapOf(
            "routineId" to routineId,
            "active" to true,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp()
        )

        nuevoDocRef.set(datos)
            .addOnSuccessListener {
                if (anteriorCodigo != null && anteriorCodigo != nuevoCodigo) {
                    db.collection("inviteCodes").document(anteriorCodigo).delete()
                }
                cargarCodigoInvitacion()
                Toast.makeText(this, "Código actualizado.", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, e.localizedMessage ?: "No se pudo cambiar el código.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun cargarMiembros() {
        db.collection("routines").document(routineId)
            .collection("members")
            .get()
            .addOnSuccessListener { snap ->
                val baseMiembros = snap.documents.map { doc ->
                    val uid = doc.getString("uid") ?: doc.id
                    val role = doc.getString("role") ?: "guest"
                    MiembroItem(uid = uid, nombre = uid, role = role)
                }

                miRolActual = baseMiembros.firstOrNull { it.uid == currentUid }?.role ?: "guest"
                tvRolBadge.text = etiquetaRol(miRolActual)

                if (baseMiembros.isEmpty()) {
                    miembrosActuales = emptyList()
                    renderizarMiembros()
                    return@addOnSuccessListener
                }

                val resueltos = mutableListOf<MiembroItem>()
                var listos = 0

                baseMiembros.forEach { miembro ->
                    db.collection("users").document(miembro.uid).get()
                        .addOnSuccessListener { userDoc ->
                            val nombreUsuario = userDoc.getString("name")?.trim()
                                ?: userDoc.getString("email")?.trim()
                            resueltos.add(
                                miembro.copy(
                                    nombre = if (!nombreUsuario.isNullOrBlank()) nombreUsuario else miembro.uid
                                )
                            )
                        }
                        .addOnFailureListener {
                            resueltos.add(miembro)
                        }
                        .addOnCompleteListener {
                            listos++
                            if (listos == baseMiembros.size) {
                                miembrosActuales = resueltos.sortedByDescending { it.role == "owner" }
                                renderizarMiembros()
                            }
                        }
                }
            }
    }

    private fun renderizarMiembros() {
        llListaMiembros.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val soyDueno = miRolActual == "owner"

        miembrosActuales.forEach { miembro ->
            val vista = inflater.inflate(R.layout.item_miembro_rutina, llListaMiembros, false)
            val tvNombre = vista.findViewById<TextView>(R.id.tvNombreMiembro)
            val tvRol = vista.findViewById<TextView>(R.id.tvRolMiembro)
            val llAcciones = vista.findViewById<LinearLayout>(R.id.llAccionesMiembro)
            val btnRolMod = vista.findViewById<TextView>(R.id.btnRolModerador)
            val btnExpulsar = vista.findViewById<TextView>(R.id.btnExpulsarMiembro)

            tvNombre.text = miembro.nombre
            tvRol.text = etiquetaRol(miembro.role)

            val esYo = miembro.uid == currentUid
            if (soyDueno && !esYo && miembro.role != "owner") {
                llAcciones.visibility = View.VISIBLE
                val esModerador = miembro.role == "moderator"
                btnRolMod.text = if (esModerador) "Quitar moderador" else "Hacer moderador"

                btnRolMod.setOnClickListener {
                    val nuevoRol = if (esModerador) "guest" else "moderator"
                    db.collection("routines").document(routineId)
                        .collection("members").document(miembro.uid)
                        .update("role", nuevoRol)
                        .addOnSuccessListener { cargarMiembros() }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, e.localizedMessage ?: "No se pudo cambiar el rol.", Toast.LENGTH_SHORT).show()
                        }
                }

                btnExpulsar.setOnClickListener {
                    AlertDialog.Builder(this)
                        .setTitle("¿Expulsar a ${miembro.nombre} de la rutina?")
                        .setNegativeButton(R.string.action_cancel, null)
                        .setPositiveButton(R.string.action_confirm) { _, _ ->
                            db.collection("routines").document(routineId)
                                .collection("members").document(miembro.uid)
                                .delete()
                                .addOnSuccessListener { cargarMiembros() }
                                .addOnFailureListener { e ->
                                    Toast.makeText(this, e.localizedMessage ?: "No se pudo expulsar.", Toast.LENGTH_SHORT).show()
                                }
                        }
                        .show()
                }
            } else {
                llAcciones.visibility = View.GONE
            }

            llListaMiembros.addView(vista)
        }

        val soloEstaElDueno = miembrosActuales.size == 1 && soyDueno
        btnAccionInferior.text = if (soloEstaElDueno) {
            "Eliminar rutina"
        } else {
            getString(R.string.routine_leave)
        }
    }

    private fun manejarAccionInferior() {
        val uid = currentUid ?: return
        val soloEstaElDueno = miembrosActuales.size == 1 && miRolActual == "owner"

        if (soloEstaElDueno) {
            AlertDialog.Builder(this)
                .setTitle("¿Eliminar esta rutina?")
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete) { _, _ ->
                    eliminarRutinaCompleta()
                }
                .show()
            return
        }

        val otrosDuenos = miembrosActuales.filter { it.role == "owner" && it.uid != uid }
        if (miRolActual == "owner" && otrosDuenos.isEmpty()) {
            val candidatos = miembrosActuales.filter { it.uid != uid }
            if (candidatos.isEmpty()) {
                AlertDialog.Builder(this)
                    .setMessage("Eres el único dueño. Nombra a otro dueño antes de salir de la rutina.")
                    .setPositiveButton("Entendido", null)
                    .show()
                return
            }

            AlertDialog.Builder(this)
                .setTitle("Eres el único dueño")
                .setMessage("Nombra a otro miembro como dueño antes de salir de la rutina:")
                .setItems(candidatos.map { it.nombre }.toTypedArray()) { _, index ->
                    val nuevoDueno = candidatos[index]
                    db.collection("routines").document(routineId)
                        .collection("members").document(nuevoDueno.uid)
                        .update("role", "owner")
                        .addOnSuccessListener {
                            salirDeRutina(uid)
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, e.localizedMessage ?: "No se pudo asignar dueño.", Toast.LENGTH_SHORT).show()
                        }
                }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
        } else {
            AlertDialog.Builder(this)
                .setTitle("¿Salir de esta rutina?")
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_confirm) { _, _ ->
                    salirDeRutina(uid)
                }
                .show()
        }
    }

    private fun salirDeRutina(uid: String) {
        db.collection("routines").document(routineId)
            .collection("members").document(uid)
            .delete()
            .addOnSuccessListener { finish() }
            .addOnFailureListener { e ->
                Toast.makeText(this, e.localizedMessage ?: "No se pudo salir de la rutina.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun eliminarRutinaCompleta() {
        val membersRef = db.collection("routines").document(routineId).collection("members")
        membersRef.get()
            .addOnSuccessListener { snap ->
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.delete(db.collection("routines").document(routineId))
                batch.commit()
                    .addOnSuccessListener { finish() }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, e.localizedMessage ?: "No se pudo eliminar.", Toast.LENGTH_SHORT).show()
                    }
            }
    }

    private fun etiquetaRol(role: String): String = when (role) {
        "owner" -> "Dueño"
        "moderator" -> "Moderador"
        else -> "Invitado"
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
}
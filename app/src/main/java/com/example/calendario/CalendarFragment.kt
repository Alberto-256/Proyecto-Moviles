package com.example.calendario

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.CalendarView
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CalendarFragment : Fragment(R.layout.fragment_calendario) {

    private lateinit var tvMesActual: TextView
    private lateinit var btnMesAnterior: ImageButton
    private lateinit var btnMesSiguiente: ImageButton
    private lateinit var btnHoy: MaterialButton
    private lateinit var calendarView: CalendarView

    private lateinit var overlayOscuro: View
    private lateinit var menuAccionesFab: LinearLayout
    private lateinit var cardNuevaNota: MaterialCardView
    private lateinit var cardNuevoRecordatorio: MaterialCardView
    private lateinit var fabAgregar: FloatingActionButton

    private lateinit var panelDetalleDia: MaterialCardView
    private lateinit var tvFechaSeleccionada: TextView
    private lateinit var btnCerrarDetalleDia: ImageButton
    private lateinit var tvAgregarRecordatorioDia: TextView
    private lateinit var rvRecordatoriosDia: RecyclerView
    private lateinit var tvNotasDia: TextView
    private lateinit var tvAgregarNotaDia: TextView

    private lateinit var recordatorioAdapter: RecordatorioDiaAdapter

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private val localeEs = Locale("es", "ES")
    private val mesVisibleCal: Calendar = Calendar.getInstance()
    private val fechaSeleccionadaCal: Calendar = Calendar.getInstance()
    private var menuFabAbierto = false

    private data class RecordatorioDoc(
        val id: String,
        val hora: String,
        val titulo: String,
        val subtitulo: String
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        vincularVistas(view)
        configurarRecyclerRecordatorios()
        configurarCalendario()
        configurarFabYOverlay()
        configurarPanelDetalle()

        // Asegura estado limpio al entrar al fragmento
        menuAccionesFab.visibility = View.GONE
        panelDetalleDia.visibility = View.GONE
        overlayOscuro.visibility = View.GONE

        actualizarEtiquetaMes()
    }

    private fun vincularVistas(view: View) {
        tvMesActual = view.findViewById(R.id.tvMesActual)
        btnMesAnterior = view.findViewById(R.id.btnMesAnterior)
        btnMesSiguiente = view.findViewById(R.id.btnMesSiguiente)
        btnHoy = view.findViewById(R.id.btnHoy)
        calendarView = view.findViewById(R.id.calendarView)

        overlayOscuro = view.findViewById(R.id.overlayOscuro)
        menuAccionesFab = view.findViewById(R.id.menuAccionesFab)
        cardNuevaNota = view.findViewById(R.id.cardNuevaNota)
        cardNuevoRecordatorio = view.findViewById(R.id.cardNuevoRecordatorio)
        fabAgregar = view.findViewById(R.id.fabAgregar)

        panelDetalleDia = view.findViewById(R.id.panelDetalleDia)
        tvFechaSeleccionada = view.findViewById(R.id.tvFechaSeleccionada)
        btnCerrarDetalleDia = view.findViewById(R.id.btnCerrarDetalleDia)
        tvAgregarRecordatorioDia = view.findViewById(R.id.tvAgregarRecordatorioDia)
        rvRecordatoriosDia = view.findViewById(R.id.rvRecordatoriosDia)
        tvNotasDia = view.findViewById(R.id.tvNotasDia)
        tvAgregarNotaDia = view.findViewById(R.id.tvAgregarNotaDia)
    }

    private fun configurarRecyclerRecordatorios() {
        recordatorioAdapter = RecordatorioDiaAdapter(
            onToggleCompletado = { item -> alternarCompletadoRecordatorio(item) },
            onItemClick = { item ->
                Toast.makeText(
                    requireContext(),
                    "${item.hora} · ${item.titulo}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
        rvRecordatoriosDia.layoutManager = LinearLayoutManager(requireContext())
        rvRecordatoriosDia.adapter = recordatorioAdapter
    }

    private fun configurarCalendario() {
        calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            fechaSeleccionadaCal.set(year, month, dayOfMonth)
            mesVisibleCal.set(year, month, 1)
            actualizarEtiquetaMes()
            cerrarMenuFab()
            abrirPanelDetalleDia()
        }

        btnMesAnterior.setOnClickListener {
            moverMes(-1)
        }

        btnMesSiguiente.setOnClickListener {
            moverMes(1)
        }

        btnHoy.setOnClickListener {
            val ahora = Calendar.getInstance()
            mesVisibleCal.time = ahora.time
            fechaSeleccionadaCal.time = ahora.time
            calendarView.date = ahora.timeInMillis
            actualizarEtiquetaMes()
            cerrarMenuFab()
            abrirPanelDetalleDia()
        }
    }

    private fun moverMes(deltaMes: Int) {
        mesVisibleCal.add(Calendar.MONTH, deltaMes)
        val diaObjetivo = minOf(
            fechaSeleccionadaCal.get(Calendar.DAY_OF_MONTH),
            mesVisibleCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        )
        fechaSeleccionadaCal.set(
            mesVisibleCal.get(Calendar.YEAR),
            mesVisibleCal.get(Calendar.MONTH),
            diaObjetivo
        )
        calendarView.date = fechaSeleccionadaCal.timeInMillis
        actualizarEtiquetaMes()
    }

    private fun actualizarEtiquetaMes() {
        val mes = mesVisibleCal.get(Calendar.MONTH)
        val nombresMeses = DateFormatSymbols(localeEs).months
        val nombreCapitalizado = nombresMeses[mes].replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(localeEs) else it.toString()
        }
        tvMesActual.text = nombreCapitalizado
    }

    private fun configurarFabYOverlay() {
        fabAgregar.setOnClickListener {
            if (panelDetalleDia.visibility == View.VISIBLE) {
                cerrarPanelDetalleDia()
            }
            if (menuFabAbierto) cerrarMenuFab() else abrirMenuFab()
        }

        overlayOscuro.setOnClickListener {
            if (menuFabAbierto) {
                cerrarMenuFab()
            } else if (panelDetalleDia.visibility == View.VISIBLE) {
                cerrarPanelDetalleDia()
            }
        }

        cardNuevaNota.setOnClickListener {
            cerrarMenuFab()
            mostrarDialogoNuevaNota()
        }

        cardNuevoRecordatorio.setOnClickListener {
            cerrarMenuFab()
            mostrarDialogoNuevoRecordatorio()
        }
    }

    private fun configurarPanelDetalle() {
        btnCerrarDetalleDia.setOnClickListener {
            cerrarPanelDetalleDia()
        }

        tvAgregarRecordatorioDia.setOnClickListener {
            mostrarDialogoNuevoRecordatorio()
        }

        tvAgregarNotaDia.setOnClickListener {
            mostrarDialogoNuevaNota()
        }
    }

    private fun abrirMenuFab() {
        menuFabAbierto = true
        overlayOscuro.visibility = View.VISIBLE
        menuAccionesFab.visibility = View.VISIBLE
    }

    private fun cerrarMenuFab() {
        menuFabAbierto = false
        menuAccionesFab.visibility = View.GONE
        if (panelDetalleDia.visibility != View.VISIBLE) {
            overlayOscuro.visibility = View.GONE
        }
    }

    private fun abrirPanelDetalleDia() {
        val formatoTitulo = SimpleDateFormat("EEEE d 'de' MMMM", localeEs)
        val titulo = formatoTitulo.format(fechaSeleccionadaCal.time).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(localeEs) else it.toString()
        }
        tvFechaSeleccionada.text = titulo

        overlayOscuro.visibility = View.VISIBLE
        panelDetalleDia.visibility = View.VISIBLE

        cargarContenidoDelDia()
    }

    private fun cerrarPanelDetalleDia() {
        panelDetalleDia.visibility = View.GONE
        if (!menuFabAbierto) {
            overlayOscuro.visibility = View.GONE
        }
    }

    private fun claveFechaActual(): String {
        val y = fechaSeleccionadaCal.get(Calendar.YEAR)
        val m = fechaSeleccionadaCal.get(Calendar.MONTH) + 1
        val d = fechaSeleccionadaCal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    private fun cargarContenidoDelDia() {
        val uid = auth.currentUser?.uid ?: return
        val fechaClave = claveFechaActual()

        // 1. Cargar notas personales del día
        db.collection("notes")
            .whereEqualTo("ownerId", uid)
            .whereEqualTo("dateKey", fechaClave)
            .get()
            .addOnSuccessListener { snapshot ->
                if (!isAdded) return@addOnSuccessListener
                val resumenNotas = snapshot.documents.mapNotNull { doc ->
                    val titulo = doc.getString("title")?.trim().orEmpty()
                    val contenido = doc.getString("content")?.trim().orEmpty()
                    when {
                        titulo.isNotEmpty() && contenido.isNotEmpty() -> "$titulo · $contenido"
                        titulo.isNotEmpty() -> titulo
                        contenido.isNotEmpty() -> contenido
                        else -> null
                    }
                }

                if (resumenNotas.isEmpty()) {
                    tvNotasDia.text = ""
                    tvNotasDia.visibility = View.GONE
                    tvAgregarNotaDia.visibility = View.VISIBLE
                } else {
                    tvNotasDia.text = resumenNotas.joinToString("\n")
                    tvNotasDia.visibility = View.VISIBLE
                    tvAgregarNotaDia.visibility = View.GONE
                }
            }

        // 2. Cargar recordatorios del día y su estado de completado para `uid`
        db.collection("reminders")
            .whereEqualTo("ownerId", uid)
            .whereEqualTo("dateKey", fechaClave)
            .get()
            .addOnSuccessListener { snapshot ->
                if (!isAdded) return@addOnSuccessListener
                val baseItems = snapshot.documents.map { doc ->
                    RecordatorioDoc(
                        id = doc.id,
                        hora = doc.getString("time")?.trim().orEmpty().ifEmpty { "09:00" },
                        titulo = doc.getString("title")?.trim().orEmpty().ifEmpty { "Recordatorio" },
                        subtitulo = doc.getString("routineLabel")?.trim().orEmpty().ifEmpty { "Sin rutina" }
                    )
                }.sortedBy { it.hora }

                if (baseItems.isEmpty()) {
                    recordatorioAdapter.submitList(emptyList())
                    return@addOnSuccessListener
                }

                val resultado = mutableListOf<RecordatorioDiaItem>()
                var pendientes = baseItems.size

                for (rec in baseItems) {
                    db.collection("reminders")
                        .document(rec.id)
                        .collection("completions")
                        .document(uid)
                        .get()
                        .addOnSuccessListener { compDoc ->
                            if (!isAdded) return@addOnSuccessListener
                            val completado = compDoc.getBoolean("completed") == true
                            resultado.add(
                                RecordatorioDiaItem(
                                    id = rec.id,
                                    hora = rec.hora,
                                    titulo = rec.titulo,
                                    subtitulo = rec.subtitulo,
                                    completado = completado
                                )
                            )
                        }
                        .addOnCompleteListener {
                            pendientes--
                            if (pendientes == 0 && isAdded) {
                                recordatorioAdapter.submitList(resultado.sortedBy { it.hora })
                            }
                        }
                }
            }
    }

    private fun alternarCompletadoRecordatorio(item: RecordatorioDiaItem) {
        val uid = auth.currentUser?.uid
        val nuevoEstado = !item.completado

        if (uid == null) {
            Toast.makeText(requireContext(), "Inicia sesión para guardar cambios", Toast.LENGTH_SHORT).show()
            return
        }

        val datos = hashMapOf(
            "completed" to nuevoEstado,
            "updatedAt" to System.currentTimeMillis()
        )

        db.collection("reminders")
            .document(item.id)
            .collection("completions")
            .document(uid)
            .set(datos)
            .addOnSuccessListener {
                if (isAdded) cargarContenidoDelDia()
            }
            .addOnFailureListener {
                if (isAdded) {
                    Toast.makeText(requireContext(), "No se pudo actualizar el estado", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun mostrarDialogoNuevaNota() {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            Toast.makeText(requireContext(), "Inicia sesión para crear una nota", Toast.LENGTH_SHORT).show()
            return
        }

        val context = requireContext()
        val contenedor = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (18 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, 0)
        }

        val etTitulo = EditText(context).apply {
            hint = "Título de la nota"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        val etContenido = EditText(context).apply {
            hint = "Escribe tu nota..."
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
                    android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 3
        }

        contenedor.addView(etTitulo)
        contenedor.addView(etContenido)

        val dialog = AlertDialog.Builder(context)
            .setTitle("Nueva nota · ${tvFechaSeleccionada.text}")
            .setView(contenedor)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar", null)
            .create()

        dialog.setOnShowListener {
            val btnGuardar: Button = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            btnGuardar.setOnClickListener {
                val titulo = etTitulo.text.toString().trim()
                val contenido = etContenido.text.toString().trim()

                if (titulo.isEmpty() && contenido.isEmpty()) {
                    etTitulo.error = "Escribe un título o contenido"
                    return@setOnClickListener
                }

                val notaMap = hashMapOf(
                    "ownerId" to uid,
                    "routineId" to "",
                    "dateKey" to claveFechaActual(),
                    "title" to titulo,
                    "content" to contenido,
                    "createdAt" to System.currentTimeMillis()
                )

                btnGuardar.isEnabled = false
                db.collection("notes")
                    .add(notaMap)
                    .addOnSuccessListener {
                        if (!isAdded) return@addOnSuccessListener
                        dialog.dismiss()
                        Toast.makeText(context, "Nota guardada", Toast.LENGTH_SHORT).show()
                        if (panelDetalleDia.visibility == View.VISIBLE) {
                            cargarContenidoDelDia()
                        }
                    }
                    .addOnFailureListener { e ->
                        btnGuardar.isEnabled = true
                        Toast.makeText(
                            context,
                            "Error al guardar nota: ${e.localizedMessage}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
        }

        dialog.show()
    }

    private fun mostrarDialogoNuevoRecordatorio() {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            Toast.makeText(requireContext(), "Inicia sesión para crear un recordatorio", Toast.LENGTH_SHORT).show()
            return
        }

        val context = requireContext()
        val contenedor = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (18 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, 0)
        }

        val etTitulo = EditText(context).apply {
            hint = "Título del recordatorio"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        val etHora = EditText(context).apply {
            hint = "Hora (ej. 14:30)"
            inputType = android.text.InputType.TYPE_CLASS_DATETIME
        }
        val etEtiqueta = EditText(context).apply {
            hint = "Rutina o etiqueta (opcional)"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }

        contenedor.addView(etTitulo)
        contenedor.addView(etHora)
        contenedor.addView(etEtiqueta)

        val dialog = AlertDialog.Builder(context)
            .setTitle("Nuevo recordatorio · ${tvFechaSeleccionada.text}")
            .setView(contenedor)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar", null)
            .create()

        dialog.setOnShowListener {
            val btnGuardar: Button = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            btnGuardar.setOnClickListener {
                val titulo = etTitulo.text.toString().trim()
                val hora = etHora.text.toString().trim().ifEmpty { "09:00" }
                val etiqueta = etEtiqueta.text.toString().trim().ifEmpty { "Sin rutina" }

                if (titulo.isEmpty()) {
                    etTitulo.error = "Escribe un título"
                    return@setOnClickListener
                }

                val recordatorioMap = hashMapOf(
                    "ownerId" to uid,
                    "routineId" to "",
                    "dateKey" to claveFechaActual(),
                    "title" to titulo,
                    "time" to hora,
                    "routineLabel" to etiqueta,
                    "createdAt" to System.currentTimeMillis()
                )

                btnGuardar.isEnabled = false
                db.collection("reminders")
                    .add(recordatorioMap)
                    .addOnSuccessListener {
                        if (!isAdded) return@addOnSuccessListener
                        dialog.dismiss()
                        Toast.makeText(context, "Recordatorio guardado", Toast.LENGTH_SHORT).show()
                        if (panelDetalleDia.visibility == View.VISIBLE) {
                            cargarContenidoDelDia()
                        }
                    }
                    .addOnFailureListener { e ->
                        btnGuardar.isEnabled = true
                        Toast.makeText(
                            context,
                            "Error al guardar recordatorio: ${e.localizedMessage}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
        }

        dialog.show()
    }
}
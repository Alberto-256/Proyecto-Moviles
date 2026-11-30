package com.example.calendario

import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale

class CrearRutinaActivity : AppCompatActivity() {

    private data class FilaDia(
        val clave: String,
        val nombre: String,
        val checkBox: CheckBox,
        val contenedorHoras: LinearLayout,
        val tvInicio: TextView,
        val tvFin: TextView
    )

    private val auth by lazy {
        FirebaseAuth.getInstance()
    }
    private val db by lazy {
        FirebaseFirestore.getInstance()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_crear_rutina)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<View>(R.id.btnBackRutina).setOnClickListener {
            irAHomeRutinas()
        }

        val etNombre = findViewById<EditText>(R.id.etNombreRutina)
        val rgColor = findViewById<RadioGroup>(R.id.rgColor)
        val tvErrorRutina = findViewById<TextView>(R.id.tvErrorRutina)
        val tvErrorHorarios = findViewById<TextView>(R.id.tvErrorHorarios)
        val btnGuardar = findViewById<Button>(R.id.btnCrearRutina)

        val dias = listOf(
            FilaDia("lunes", "Lunes", findViewById(R.id.cbLunes), findViewById(R.id.llHorasLunes), findViewById(R.id.tvInicioLunes), findViewById(R.id.tvFinLunes)),
            FilaDia("martes", "Martes", findViewById(R.id.cbMartes), findViewById(R.id.llHorasMartes), findViewById(R.id.tvInicioMartes), findViewById(R.id.tvFinMartes)),
            FilaDia("miercoles", "Miércoles", findViewById(R.id.cbMiercoles), findViewById(R.id.llHorasMiercoles), findViewById(R.id.tvInicioMiercoles), findViewById(R.id.tvFinMiercoles)),
            FilaDia("jueves", "Jueves", findViewById(R.id.cbJueves), findViewById(R.id.llHorasJueves), findViewById(R.id.tvInicioJueves), findViewById(R.id.tvFinJueves)),
            FilaDia("viernes", "Viernes", findViewById(R.id.cbViernes), findViewById(R.id.llHorasViernes), findViewById(R.id.tvInicioViernes), findViewById(R.id.tvFinViernes)),
            FilaDia("sabado", "Sábado", findViewById(R.id.cbSabado), findViewById(R.id.llHorasSabado), findViewById(R.id.tvInicioSabado), findViewById(R.id.tvFinSabado)),
            FilaDia("domingo", "Domingo", findViewById(R.id.cbDomingo), findViewById(R.id.llHorasDomingo), findViewById(R.id.tvInicioDomingo), findViewById(R.id.tvFinDomingo))
        )

        dias.forEach { fila ->
            fila.tvInicio.setOnClickListener { mostrarSelectorHora(fila.tvInicio) }
            fila.tvFin.setOnClickListener { mostrarSelectorHora(fila.tvFin) }

            fila.checkBox.setOnCheckedChangeListener { _, isChecked ->
                fila.contenedorHoras.alpha = if (isChecked) 1f else 0.35f
                fila.tvInicio.isEnabled = isChecked
                fila.tvFin.isEnabled = isChecked

                if (!isChecked) {
                    fila.tvInicio.text = ""
                    fila.tvFin.text = ""
                }
            }
        }

        btnGuardar.setOnClickListener {
            val nombre = etNombre.text.toString().trim()
            val nombreValido = nombre.isNotEmpty()
            tvErrorRutina.text = if (!nombreValido) "Escribe un nombre." else ""
            tvErrorRutina.visibility = if (!nombreValido) View.VISIBLE else View.INVISIBLE

            val mensajeErrorHorario = validarHorarios(dias)
            tvErrorHorarios.text = mensajeErrorHorario ?: ""
            tvErrorHorarios.visibility = if (mensajeErrorHorario != null) View.VISIBLE else View.INVISIBLE

            if (!nombreValido || mensajeErrorHorario != null) return@setOnClickListener

            val uid = auth.currentUser?.uid
            if (uid == null) {
                Toast.makeText(this, "Inicia sesión para crear una rutina.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val colorHex = obtenerColorSeleccionado(rgColor)
            val horariosMap = dias.filter { it.checkBox.isChecked }.associate { fila ->
                fila.clave to mapOf(
                    "startTime" to fila.tvInicio.text.toString().trim(),
                    "endTime" to fila.tvFin.text.toString().trim()
                )
            }

            guardarRutinaEnFirestore(
                uid = uid,
                nombre = nombre,
                color = colorHex,
                horarios = horariosMap,
                btnGuardar = btnGuardar
            )
        }
    }

    private fun obtenerColorSeleccionado(rgColor: RadioGroup): String {
        val checkedId = rgColor.checkedRadioButtonId
        val radioButton = findViewById<RadioButton?>(checkedId)
        return radioButton?.tag?.toString() ?: "#E08A2E"
    }

    private fun guardarRutinaEnFirestore(
        uid: String,
        nombre: String,
        color: String,
        horarios: Map<String, Map<String, String>>,
        btnGuardar: Button
    ) {
        btnGuardar.isEnabled = false

        val rutinaRef = db.collection("routines").document()
        val miembroRef = rutinaRef.collection("members").document(uid)

        val rutinaData = hashMapOf(
            "name" to nombre,
            "color" to color,
            "schedule" to horarios,
            "ownerId" to uid,
            "createdAt" to FieldValue.serverTimestamp()
        )

        val miembroData = hashMapOf(
            "uid" to uid,
            "role" to "owner",
            "joinedAt" to FieldValue.serverTimestamp()
        )

        db.runBatch { batch ->
            batch.set(rutinaRef, rutinaData)
            batch.set(miembroRef, miembroData)
        }.addOnSuccessListener {
            irAHomeRutinas()
        }.addOnFailureListener { e ->
            btnGuardar.isEnabled = true
            Toast.makeText(
                this,
                e.localizedMessage ?: "No se pudo guardar la rutina.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun irAHomeRutinas() {
        val intent = Intent(this, HomeActivity::class.java).apply {
            putExtra(HomeActivity.EXTRA_DESTINO, "rutinas")
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
        finish()
    }

    private fun validarHorarios(dias: List<FilaDia>): String? {
        val seleccionados = dias.filter { it.checkBox.isChecked }
        if (seleccionados.isEmpty()) {
            return "Selecciona al menos un día y su horario."
        }

        for (fila in seleccionados) {
            val inicioTexto = fila.tvInicio.text.toString().trim()
            val finTexto = fila.tvFin.text.toString().trim()

            if (inicioTexto.isEmpty() || finTexto.isEmpty()) {
                return "Completa hora inicial y final."
            }

            val inicioMinutos = horaAMinutos(inicioTexto) ?: return "Completa hora inicial y final."
            val finMinutos = horaAMinutos(finTexto) ?: return "Completa hora inicial y final."

            if (finMinutos <= inicioMinutos) {
                return "La hora final debe ser mayor que la inicial."
            }
        }

        return null
    }

    private fun horaAMinutos(horaTexto: String): Int? {
        val partes = horaTexto.split(":")
        if (partes.size != 2) return null
        val horas = partes[0].toIntOrNull() ?: return null
        val minutos = partes[1].toIntOrNull() ?: return null
        if (horas !in 0..23 || minutos !in 0..59) return null
        return horas * 60 + minutos
    }

    private fun mostrarSelectorHora(destino: TextView) {
        val actual = destino.text.toString().split(":")
        val horaInicial = actual.getOrNull(0)?.toIntOrNull() ?: 9
        val minutoInicial = actual.getOrNull(1)?.toIntOrNull() ?: 0

        TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                destino.text = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute)
            },
            horaInicial,
            minutoInicial,
            true
        ).show()
    }
}
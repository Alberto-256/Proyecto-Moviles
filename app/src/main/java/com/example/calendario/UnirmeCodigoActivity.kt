package com.example.calendario

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class UnirmeCodigoActivity : AppCompatActivity() {

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    private lateinit var etCodigo: EditText
    private lateinit var tvError: TextView
    private lateinit var btnUnirme: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_unirme_codigo)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageButton>(R.id.btnBackUnirme).setOnClickListener {
            finish()
        }

        etCodigo = findViewById(R.id.etCodigoInvitacion)
        tvError = findViewById(R.id.tvErrorCodigo)
        btnUnirme = findViewById(R.id.btnUnirmeCodigo)

        btnUnirme.setOnClickListener {
            intentarUnirse()
        }
    }

    private fun mostrarError(mensaje: String) {
        tvError.text = mensaje
        tvError.visibility = View.VISIBLE
    }

    private fun limpiarError() {
        tvError.text = ""
        tvError.visibility = View.INVISIBLE
    }

    private fun intentarUnirse() {
        limpiarError()

        val codigo = etCodigo.text.toString().trim().uppercase()
        if (codigo.isEmpty()) {
            mostrarError("Código inválido. Revisa que esté bien escrito.")
            return
        }

        val uid = auth.currentUser?.uid
        if (uid == null) {
            Toast.makeText(this, "Inicia sesión para unirte a una rutina.", Toast.LENGTH_SHORT).show()
            return
        }

        btnUnirme.isEnabled = false

        db.collection("inviteCodes").document(codigo).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    btnUnirme.isEnabled = true
                    mostrarError("Código inválido. Revisa que esté bien escrito.")
                    return@addOnSuccessListener
                }

                val active = doc.getBoolean("active") ?: false
                if (!active) {
                    btnUnirme.isEnabled = true
                    mostrarError("Este código está desactivado. Pide uno nuevo al creador.")
                    return@addOnSuccessListener
                }

                val routineId = doc.getString("routineId").orEmpty()
                if (routineId.isBlank()) {
                    btnUnirme.isEnabled = true
                    mostrarError("Código inválido. Revisa que esté bien escrito.")
                    return@addOnSuccessListener
                }

                val memberRef = db.collection("routines")
                    .document(routineId)
                    .collection("members")
                    .document(uid)

                val miembroData = hashMapOf(
                    "uid" to uid,
                    "role" to "guest",
                    "joinedWith" to codigo,
                    "joinedAt" to FieldValue.serverTimestamp()
                )

                memberRef.set(miembroData)
                    .addOnSuccessListener {
                        val intent = Intent(this, DetalleRutinaActivity::class.java).apply {
                            putExtra(DetalleRutinaActivity.EXTRA_ROUTINE_ID, routineId)
                        }
                        startActivity(intent)
                        finish()
                    }
                    .addOnFailureListener { e ->
                        btnUnirme.isEnabled = true
                        val msg = e.localizedMessage.orEmpty()
                        if (msg.contains("PERMISSION_DENIED", ignoreCase = true)) {
                            mostrarError("Ya eres miembro de esta rutina.")
                        } else {
                            Toast.makeText(
                                this,
                                msg.ifBlank { "No se pudo unir a la rutina." },
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
            }
            .addOnFailureListener { e ->
                btnUnirme.isEnabled = true
                Toast.makeText(
                    this,
                    e.localizedMessage ?: "No se pudo validar el código.",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }
}
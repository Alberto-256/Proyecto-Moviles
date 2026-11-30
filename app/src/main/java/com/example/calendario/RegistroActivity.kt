package com.example.calendario

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class RegistroActivity : AppCompatActivity() {
    var etNombre: EditText?=null
    var etCorreo: EditText?=null
    var etPassword: EditText?=null
    var tvmsgERRNombre: TextView?=null
    var tvmsgERRCorreo: TextView?=null
    var tvmsgERRPassword: TextView?=null
    var tvMensaje: TextView?=null
    var auth: FirebaseAuth?=null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_registro)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        etNombre=findViewById(R.id.etNombre)
        etCorreo=findViewById(R.id.etCorreo)
        etPassword=findViewById(R.id.etPassword)
        tvmsgERRNombre=findViewById(R.id.tvmsgERRNombre)
        tvmsgERRCorreo=findViewById(R.id.tvmsgERRCorreo)
        tvmsgERRPassword=findViewById(R.id.tvmsgERRPassword)
        tvMensaje=findViewById(R.id.tvMensaje)
        auth=FirebaseAuth.getInstance()
    }

    fun crearCuenta(view: View) {
        tvmsgERRNombre?.visibility=View.INVISIBLE
        tvmsgERRCorreo?.visibility=View.INVISIBLE
        tvmsgERRPassword?.visibility=View.INVISIBLE

        val nombre=etNombre?.text.toString().trim()
        val correo=etCorreo?.text.toString().trim()
        val password=etPassword?.text.toString()
        var valido=true

        if (nombre.isEmpty()) {
            tvmsgERRNombre?.visibility=View.VISIBLE
            valido=false
        }

        if (correo.isEmpty()) {
            tvmsgERRCorreo?.setText(R.string.error_email_empty)
            tvmsgERRCorreo?.visibility=View.VISIBLE
            valido=false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            tvmsgERRCorreo?.setText(R.string.error_email_invalid)
            tvmsgERRCorreo?.visibility=View.VISIBLE
            valido=false
        }

        val passwordValido = password.length >= 8 &&
                password.any {
                    it.isLetter()
                } && password.any {
                    it.isDigit()
                }

        if (!passwordValido) {
            tvmsgERRPassword?.visibility=View.VISIBLE
            valido=false
        }

        if (!valido) {
            tvMensaje?.visibility=View.INVISIBLE
            return
        }

        view.isEnabled=false
        auth?.createUserWithEmailAndPassword(correo, password)
            ?.addOnSuccessListener { resultado ->
                val usuario=resultado.user ?: return@addOnSuccessListener

                // Nombre en el perfil de Authentication
                val cambios=UserProfileChangeRequest.Builder()
                    .setDisplayName(nombre)
                    .build()
                usuario.updateProfile(cambios)

                // Documento del usuario en Firestore: users/{uid}
                val perfil=hashMapOf(
                    "displayName" to nombre,
                    "email" to correo,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(usuario.uid)
                    .set(perfil)
                    .addOnCompleteListener {
                        startActivity(Intent(this, CalendarActivity::class.java))
                        finishAffinity()
                    }
            }
            ?.addOnFailureListener { error ->
                view.isEnabled=true
                if (error is FirebaseAuthUserCollisionException) {
                    tvmsgERRCorreo?.setText(R.string.error_email_taken)
                    tvmsgERRCorreo?.visibility=View.VISIBLE
                    tvMensaje?.visibility=View.INVISIBLE
                } else {
                    tvMensaje?.setText(R.string.register_error_general)
                    tvMensaje?.visibility=View.VISIBLE
                }
            }
    }

    fun irLogin(view: View) {
        finish()
    }
}
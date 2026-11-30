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

class LoginActivity : AppCompatActivity() {
    var etCorreo: EditText?=null
    var etPassword: EditText?=null
    var tvmsgERRCorreo: TextView?=null
    var tvmsgERRPassword: TextView?=null
    var tvMensaje: TextView?=null
    var auth: FirebaseAuth?=null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        etCorreo=findViewById(R.id.etCorreo)
        etPassword=findViewById(R.id.etPassword)
        tvmsgERRCorreo=findViewById(R.id.tvmsgERRCorreo)
        tvmsgERRPassword=findViewById(R.id.tvmsgERRPassword)
        tvMensaje=findViewById(R.id.tvMensaje)
        auth=FirebaseAuth.getInstance()
    }

    fun entrar(view: View) {
        tvmsgERRCorreo?.visibility=View.INVISIBLE
        tvmsgERRPassword?.visibility=View.INVISIBLE

        val correo=etCorreo?.text.toString().trim()
        val password=etPassword?.text.toString()
        var valido=true

        if (correo.isEmpty()) {
            tvmsgERRCorreo?.setText(R.string.error_email_empty)
            tvmsgERRCorreo?.visibility=View.VISIBLE
            valido=false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            tvmsgERRCorreo?.setText(R.string.error_email_invalid)
            tvmsgERRCorreo?.visibility=View.VISIBLE
            valido=false
        }

        if (password.isEmpty()) {
            tvmsgERRPassword?.setText(R.string.error_password_empty)
            tvmsgERRPassword?.visibility=View.VISIBLE
            valido=false
        }

        if (!valido) {
            tvMensaje?.visibility=View.INVISIBLE
            return
        }

        view.isEnabled=false
        auth?.signInWithEmailAndPassword(correo, password)
            ?.addOnSuccessListener {
                startActivity(Intent(this, CalendarActivity::class.java))
                finish()
            }
            ?.addOnFailureListener {
                view.isEnabled=true
                tvMensaje?.visibility=View.VISIBLE
            }
    }

    fun irRegistro(view: View) {
        startActivity(Intent(this, RegistroActivity::class.java))
    }
}
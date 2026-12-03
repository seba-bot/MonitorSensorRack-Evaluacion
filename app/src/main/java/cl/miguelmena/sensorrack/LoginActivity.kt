package cl.miguelmena.sensorrack

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var credentialManager: CredentialManager

    private lateinit var btnGoogleSignIn: Button
    private lateinit var tvEstadoLogin: TextView


    private val correoAutorizado = "miguelsebastian.gm@gmail.com"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()
        credentialManager = CredentialManager.create(this)

        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn)
        tvEstadoLogin = findViewById(R.id.tvEstadoLogin)

        btnGoogleSignIn.setOnClickListener {
            iniciarSesionConGoogle()
        }

        val usuarioActual = auth.currentUser
        if (usuarioActual != null) {
            validarYEntrar(usuarioActual.email)
        }
    }

    private fun iniciarSesionConGoogle() {
        btnGoogleSignIn.isEnabled = false
        tvEstadoLogin.text = "Abriendo selector de cuenta de Google..."

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(getString(R.string.default_web_client_id))
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        lifecycleScope.launch {
            try {
                val result = credentialManager.getCredential(
                    context = this@LoginActivity,
                    request = request
                )
                val credential = result.credential
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                autenticarConFirebase(googleIdTokenCredential.idToken)
            } catch (e: GetCredentialCancellationException) {
                btnGoogleSignIn.isEnabled = true
                tvEstadoLogin.text = "Inicio de sesión cancelado"
            } catch (e: GetCredentialException) {
                btnGoogleSignIn.isEnabled = true
                val detalle = e.message ?: "Error al obtener credencial"
                Log.e("LoginActivity", "Error en CredentialManager", e)
                tvEstadoLogin.text = "Inicio de sesión cancelado o fallido: $detalle"
            } catch (e: Exception) {
                btnGoogleSignIn.isEnabled = true
                val detalle = e.localizedMessage ?: "Error inesperado"
                Log.e("LoginActivity", "Error inesperado en Google Sign-In", e)
                tvEstadoLogin.text = "Error: $detalle"
            }
        }
    }

    private fun autenticarConFirebase(idToken: String) {
        val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(firebaseCredential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val correo = auth.currentUser?.email
                    validarYEntrar(correo)
                } else {
                    btnGoogleSignIn.isEnabled = true
                    val detalle = task.exception?.localizedMessage ?: "Error de autenticación"
                    Log.e("LoginActivity", "Error en Firebase Auth", task.exception)
                    tvEstadoLogin.text = "Error en Firebase Auth: $detalle"
                }
            }
    }

    private fun validarYEntrar(correo: String?) {
        val esAutorizado = correo != null && correo.equals(correoAutorizado, ignoreCase = true)
        if (!esAutorizado) {
            val correoDenegado = correo ?: "desconocido"
            auth.signOut()
            btnGoogleSignIn.isEnabled = true
            tvEstadoLogin.text = "Acceso denegado para $correoDenegado. Solo usuario autorizado."
            Toast.makeText(this, "Cuenta no autorizada", Toast.LENGTH_SHORT).show()
            return
        }

        tvEstadoLogin.text = "Acceso autorizado para $correo"
        irADashboard()
    }

    private fun irADashboard() {
        val intent = Intent(this, DashboardActivity::class.java)
        startActivity(intent)
        finish()
    }
}
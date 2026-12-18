package com.example.thesishub

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    // Dialog with an email box. Firebase sends the password reset link to that email.
    private fun showForgotPasswordDialog(typedEmail: String) {
        val view = layoutInflater.inflate(R.layout.dialog_forgot_password, null)
        val editTextResetEmail = view.findViewById<EditText>(R.id.editTextResetEmail)
        editTextResetEmail.setText(typedEmail)   // reuse the email already typed on the login screen

        MaterialAlertDialogBuilder(this)
            .setTitle("Reset Password")
            .setMessage("Enter your email. We will send you a link to reset your password.")
            .setView(view)
            .setPositiveButton("Send Link") { _, _ ->
                val email = editTextResetEmail.text.toString().trim()
                if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    Toast.makeText(this, "Enter a valid email address", Toast.LENGTH_SHORT).show()
                } else {
                    auth.sendPasswordResetEmail(email)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                Toast.makeText(
                                    this,
                                    "Reset link sent to " + email + ". Check your inbox (and spam).",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                Toast.makeText(this, "Error: " + task.exception?.message, Toast.LENGTH_LONG).show()
                            }
                        }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()

        val editTextEmail = findViewById<EditText>(R.id.editTextLoginEmail)
        val editTextPassword = findViewById<EditText>(R.id.editTextLoginPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val textViewRegister = findViewById<TextView>(R.id.textViewRegister)
        val textViewForgot = findViewById<TextView>(R.id.textViewForgotPassword)

        // Forgot password: ask for the email and send a reset link
        textViewForgot.setOnClickListener {
            showForgotPasswordDialog(editTextEmail.text.toString().trim())
        }

        btnLogin.setOnClickListener {
            val email = editTextEmail.text.toString().trim()
            val password = editTextPassword.text.toString()

            // Input validation
            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Enter a valid email address", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnLogin.isEnabled = false

            // Firebase login
            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    btnLogin.isEnabled = true
                    if (task.isSuccessful) {
                        Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this, DashboardActivity::class.java))
                        finish()
                    } else {
                        Toast.makeText(this, "Login failed: " + task.exception?.message, Toast.LENGTH_LONG).show()
                    }
                }
        }

        // Go to Register screen (explicit intent)
        textViewRegister.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }
    }
}
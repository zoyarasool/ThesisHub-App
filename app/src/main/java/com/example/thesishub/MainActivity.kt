package com.example.thesishub

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import android.view.View
import android.view.ViewGroup
class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        addBackArrow()

        // Firebase Authentication object
        auth = FirebaseAuth.getInstance()

        // Grab Views from XML
        val radioGroupRole = findViewById<RadioGroup>(R.id.radioGroupRole)
        val editTextFullName = findViewById<EditText>(R.id.editTextFullName)
        val editTextEmail = findViewById<EditText>(R.id.editTextEmail)
        val editTextPassword = findViewById<EditText>(R.id.editTextPassword)
        val spinnerDepartment = findViewById<Spinner>(R.id.spinnerDepartment)
        val editTextStudentId = findViewById<EditText>(R.id.editTextStudentId)
        val editTextBatch = findViewById<EditText>(R.id.editTextBatch)
        val editTextSection = findViewById<EditText>(R.id.editTextSection)
        val btnCreateAccount = findViewById<Button>(R.id.btnCreateAccount)
        val textViewLogin = findViewById<TextView>(R.id.textViewLogin)

        // Spinner (dropdown)
        val departments = arrayOf("SE", "CS", "CY", "IT", "AI", "DS")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, departments)
        spinnerDepartment.adapter = adapter
        // Hide Student ID, Batch and Section when Supervisor is selected
        val studentOnlyBoxes = listOf<View>(
            findViewById(R.id.tilStudentId),
            findViewById(R.id.tilBatch),
            findViewById(R.id.tilSection)
        )
        radioGroupRole.setOnCheckedChangeListener { _, checkedId ->
            val show = if (checkedId == R.id.radioStudent) View.VISIBLE else View.GONE
            for (box in studentOnlyBoxes) {
                box.visibility = show
            }
        }

        // Create Account button click
        btnCreateAccount.setOnClickListener {
            val fullName = editTextFullName.text.toString().trim()
            val email = editTextEmail.text.toString().trim()
            val password = editTextPassword.text.toString()
            val department = spinnerDepartment.selectedItem.toString()
            val studentId = editTextStudentId.text.toString().trim()
            val batch = editTextBatch.text.toString().trim()
            val section = editTextSection.text.toString().trim()

            val selectedRoleId = radioGroupRole.checkedRadioButtonId
            val role = if (selectedRoleId == R.id.radioStudent) "Student" else "Supervisor"

            // Input validation
            if (fullName.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Enter a valid email address", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password.length < 6) {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (role == "Student" && studentId.isEmpty()) {
                Toast.makeText(this, "Student ID is required", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Stop double clicks while Firebase is working
            btnCreateAccount.isEnabled = false

            // Step 1: create the account in Firebase Authentication
            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val uid = auth.currentUser!!.uid

                        // Step 2: save the user's details in Realtime Database
                        val user = hashMapOf(
                            "uid" to uid,
                            "fullName" to fullName,
                            "email" to email,
                            "role" to role,
                            "department" to department,
                            "studentId" to studentId,
                            "batch" to batch,
                            "section" to section
                        )

                        FirebaseDatabase.getInstance().reference
                            .child("users").child(uid).setValue(user)
                            .addOnCompleteListener { dbTask ->
                                btnCreateAccount.isEnabled = true
                                if (dbTask.isSuccessful) {
                                    Toast.makeText(this, "Account created successfully", Toast.LENGTH_SHORT).show()
                                    startActivity(Intent(this, DashboardActivity::class.java))
                                    finish()
                                } else {
                                    Toast.makeText(this, "Database error: " + dbTask.exception?.message, Toast.LENGTH_LONG).show()
                                }
                            }
                    } else {
                        btnCreateAccount.isEnabled = true
                        Toast.makeText(this, "Error: " + task.exception?.message, Toast.LENGTH_LONG).show()
                    }
                }
        }

        // "Already have an account? Login" click on text
        // The Login screen is already open behind this one, so just close Register
        textViewLogin.setOnClickListener {
            finish()
        }
    }
}
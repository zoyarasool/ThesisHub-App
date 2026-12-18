package com.example.thesishub

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import android.view.View
class ProfileActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)
        addBackArrow()

        val textViewName = findViewById<TextView>(R.id.textViewName)
        val textViewRole = findViewById<TextView>(R.id.textViewRole)
        val textViewEmail = findViewById<TextView>(R.id.textViewEmail)
        val textViewDepartment = findViewById<TextView>(R.id.textViewDepartment)
        val textViewStudentId = findViewById<TextView>(R.id.textViewStudentId)
        val textViewBatchSection = findViewById<TextView>(R.id.textViewBatchSection)
        val btnLogout = findViewById<Button>(R.id.btnLogout)

        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // If a userId was passed, show that user's profile (view only). Otherwise show my own.
        val otherUserId = intent.getStringExtra("userId")
        val viewingOther = !otherUserId.isNullOrEmpty() && otherUserId != user.uid
        val profileUid = if (viewingOther) otherUserId!! else user.uid
        if (viewingOther) {
            btnLogout.visibility = View.GONE
        }

        // Read this user's data from Realtime Database
        FirebaseDatabase.getInstance().reference
            .child("users").child(profileUid).get()
            .addOnSuccessListener { snapshot ->
                val name = snapshot.child("fullName").getValue(String::class.java) ?: "-"
                val role = snapshot.child("role").getValue(String::class.java) ?: "-"
                val email = snapshot.child("email").getValue(String::class.java) ?: "-"
                val dept = snapshot.child("department").getValue(String::class.java) ?: "-"
                val studentId = snapshot.child("studentId").getValue(String::class.java) ?: "-"
                val batch = snapshot.child("batch").getValue(String::class.java) ?: "-"
                val section = snapshot.child("section").getValue(String::class.java) ?: "-"

                textViewName.text = name
                textViewRole.text = role
                textViewEmail.text = "Email: $email"
                textViewDepartment.text = "Department: $dept"
                textViewStudentId.text = "Student ID: $studentId"
                textViewBatchSection.text = "Batch: $batch    Section: $section"
                if (role == "Supervisor") {
                    textViewStudentId.visibility = View.GONE
                    textViewBatchSection.visibility = View.GONE
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Could not load profile", Toast.LENGTH_SHORT).show()
            }

        // Logout
        btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }
}
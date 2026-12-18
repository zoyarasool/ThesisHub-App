package com.example.thesishub

import android.graphics.Color
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AddProposalActivity : AppCompatActivity() {

    private val supervisorIds = ArrayList<String>()
    private val supervisorNames = ArrayList<String>()
    private val documentLinks = ArrayList<String>()

    // Draw the added links, each with a remove (X) button
    private fun showLinks(container: LinearLayout) {
        container.removeAllViews()
        for (link in documentLinks) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setBackgroundResource(R.drawable.card_background)
            row.setPadding(28, 20, 28, 20)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.bottomMargin = 12
            row.layoutParams = params

            val textViewLink = TextView(this)
            textViewLink.text = link
            textViewLink.maxLines = 1
            textViewLink.ellipsize = TextUtils.TruncateAt.END
            textViewLink.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
            textViewLink.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

            val textViewRemove = TextView(this)
            textViewRemove.text = "✕"
            textViewRemove.textSize = 18f
            textViewRemove.setTextColor(Color.parseColor("#DC2626"))
            textViewRemove.setPadding(24, 0, 8, 0)
            textViewRemove.setOnClickListener {
                documentLinks.remove(link)
                showLinks(container)
            }

            row.addView(textViewLink)
            row.addView(textViewRemove)
            container.addView(row)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_proposal)
        addBackArrow()

        val spinnerSupervisor = findViewById<Spinner>(R.id.spinnerSupervisor)
        val editTextTitle = findViewById<EditText>(R.id.editTextTitle)
        val spinnerArea = findViewById<Spinner>(R.id.spinnerArea)
        val editTextDescription = findViewById<EditText>(R.id.editTextDescription)
        val editTextDocLink = findViewById<EditText>(R.id.editTextDocLink)
        val btnSubmit = findViewById<Button>(R.id.btnSubmitProposal)
        val btnAddLink = findViewById<Button>(R.id.btnAddLink)
        val linearLayoutLinks = findViewById<LinearLayout>(R.id.linearLayoutLinks)

        // Add a link to the list shown above the input box
        btnAddLink.setOnClickListener {
            val link = editTextDocLink.text.toString().trim()
            if (link.isEmpty()) {
                Toast.makeText(this, "Paste a link first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!link.startsWith("http")) {
                Toast.makeText(this, "Link must start with http", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (documentLinks.contains(link)) {
                Toast.makeText(this, "This link is already added", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            documentLinks.add(link)
            editTextDocLink.setText("")
            showLinks(linearLayoutLinks)
        }

        val areas = arrayOf("AI", "Web Development", "Mobile Apps", "Cyber Security", "Data Science", "IoT")
        spinnerArea.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, areas)

        val dbRef = FirebaseDatabase.getInstance().reference
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""

        // Load all supervisors into the spinner
        val supervisorAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, supervisorNames)
        spinnerSupervisor.adapter = supervisorAdapter

        dbRef.child("users").get().addOnSuccessListener { snapshot ->
            for (child in snapshot.children) {
                val role = child.child("role").getValue(String::class.java)
                if (role == "Supervisor") {
                    supervisorIds.add(child.key ?: "")
                    supervisorNames.add(child.child("fullName").getValue(String::class.java) ?: "Supervisor")
                }
            }
            supervisorAdapter.notifyDataSetChanged()
        }

        btnSubmit.setOnClickListener {
            val title = editTextTitle.text.toString().trim()
            val description = editTextDescription.text.toString().trim()
            val docLink = editTextDocLink.text.toString().trim()
            val area = spinnerArea.selectedItem.toString()

            // Input validation
            if (supervisorIds.isEmpty()) {
                Toast.makeText(this, "No supervisor available yet", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (title.isEmpty() || description.isEmpty()) {
                Toast.makeText(this, "Please fill title and description", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (description.length < 20) {
                Toast.makeText(this, "Description must be at least 20 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (docLink.isNotEmpty() && !docLink.startsWith("http")) {
                Toast.makeText(this, "Link must start with http", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Links already added + the one still typed in the box (if any)
            val allLinks = ArrayList(documentLinks)
            if (docLink.isNotEmpty() && !allLinks.contains(docLink)) {
                allLinks.add(docLink)
            }

            val selected = spinnerSupervisor.selectedItemPosition
            val supervisorId = supervisorIds[selected]
            val supervisorName = supervisorNames[selected]

            btnSubmit.isEnabled = false

            dbRef.child("users").child(uid).child("fullName").get()
                .addOnSuccessListener { snapshot ->
                    val name = snapshot.getValue(String::class.java) ?: ""
                    val id = dbRef.child("proposals").push().key ?: ""
                    val date = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

                    val proposal = Proposal(
                        id = id,
                        studentId = uid,
                        studentName = name,
                        supervisorId = supervisorId,
                        supervisorName = supervisorName,
                        title = title,
                        description = description,
                        researchArea = area,
                        documentLink = allLinks.firstOrNull() ?: "",
                        documentLinks = allLinks,
                        status = "Pending",
                        date = date
                    )

                    dbRef.child("proposals").child(id).setValue(proposal)
                        .addOnCompleteListener { task ->
                            btnSubmit.isEnabled = true
                            if (task.isSuccessful) {
                                // Notify the supervisor
                                val notificationId = dbRef.child("notifications").child(supervisorId).push().key ?: ""
                                val notification = hashMapOf(
                                    "id" to notificationId,
                                    "proposalId" to id,
                                    "message" to "New proposal from " + name + ": " + title,
                                    "date" to date,
                                    "isRead" to false
                                )
                                dbRef.child("notifications").child(supervisorId)
                                    .child(notificationId).setValue(notification)

                                Toast.makeText(this, "Proposal sent to " + supervisorName, Toast.LENGTH_SHORT).show()
                                finish()
                            } else {
                                Toast.makeText(this, "Error: " + task.exception?.message, Toast.LENGTH_LONG).show()
                            }
                        }
                }
        }
    }
}
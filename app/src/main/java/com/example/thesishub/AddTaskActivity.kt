package com.example.thesishub

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AddTaskActivity : AppCompatActivity() {

    private val studentIds = ArrayList<String>()
    private val studentNames = ArrayList<String>()
    private var pickedDueDate = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_task)
        addBackArrow()

        val spinnerStudent = findViewById<Spinner>(R.id.spinnerTaskStudent)
        val editTextTitle = findViewById<EditText>(R.id.editTextTaskTitle)
        val editTextDescription = findViewById<EditText>(R.id.editTextTaskDescription)
        val btnPickDueDate = findViewById<Button>(R.id.btnPickDueDate)
        val btnSave = findViewById<Button>(R.id.btnSaveTask)

        val dbRef = FirebaseDatabase.getInstance().reference
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""

        // Students whose proposal this supervisor has approved
        val studentAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, studentNames)
        spinnerStudent.adapter = studentAdapter

        dbRef.child("proposals").get().addOnSuccessListener { snapshot ->
            for (child in snapshot.children) {
                val p = child.getValue(Proposal::class.java) ?: continue
                if (p.supervisorId == uid && p.status == "Approved" && !studentIds.contains(p.studentId)) {
                    studentIds.add(p.studentId)
                    studentNames.add(p.studentName)
                }
            }
            studentAdapter.notifyDataSetChanged()
        }

        // Due date picker (no past dates)
        btnPickDueDate.setOnClickListener {
            val cal = Calendar.getInstance()
            val dialog = DatePickerDialog(this, { _, y, m, d ->
                val picked = Calendar.getInstance()
                picked.set(y, m, d)
                pickedDueDate = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(picked.time)
                btnPickDueDate.text = pickedDueDate
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
            dialog.datePicker.minDate = System.currentTimeMillis() - 1000
            dialog.show()
        }

        btnSave.setOnClickListener {
            val title = editTextTitle.text.toString().trim()
            val description = editTextDescription.text.toString().trim()

            // Input validation
            if (studentIds.isEmpty()) {
                Toast.makeText(this, "No approved student yet. Approve a proposal first", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            if (title.isEmpty()) {
                Toast.makeText(this, "Please enter the task title", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (pickedDueDate.isEmpty()) {
                Toast.makeText(this, "Please select a due date", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selected = spinnerStudent.selectedItemPosition
            val studentId = studentIds[selected]
            val studentName = studentNames[selected]

            btnSave.isEnabled = false

            dbRef.child("users").child(uid).child("fullName").get()
                .addOnSuccessListener { snapshot ->
                    val supervisorName = snapshot.getValue(String::class.java) ?: ""
                    val id = dbRef.child("milestones").push().key ?: ""

                    val taskItem = TaskItem(
                        id = id,
                        studentId = studentId,
                        studentName = studentName,
                        supervisorId = uid,
                        supervisorName = supervisorName,
                        title = title,
                        description = description,
                        dueDate = pickedDueDate,
                        status = "Pending"
                    )

                    dbRef.child("milestones").child(id).setValue(taskItem)
                        .addOnCompleteListener { task ->
                            btnSave.isEnabled = true
                            if (task.isSuccessful) {
                                // Notify the student
                                val notificationId = dbRef.child("notifications").child(studentId).push().key ?: ""
                                val notification = hashMapOf(
                                    "id" to notificationId,
                                    "message" to "New task from " + supervisorName + ": " + title +
                                            " (due " + pickedDueDate + ")",
                                    "date" to SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()),
                                    "type" to "task",
                                    "isRead" to false
                                )
                                dbRef.child("notifications").child(studentId)
                                    .child(notificationId).setValue(notification)

                                Toast.makeText(this, "Task added for " + studentName, Toast.LENGTH_SHORT).show()
                                finish()
                            } else {
                                Toast.makeText(this, "Error: " + task.exception?.message, Toast.LENGTH_LONG).show()
                            }
                        }
                }
                .addOnFailureListener {
                    btnSave.isEnabled = true
                    Toast.makeText(this, "Could not load your profile", Toast.LENGTH_SHORT).show()
                }
        }
    }
}

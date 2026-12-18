package com.example.thesishub

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.view.View
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ScheduleMeetingActivity : AppCompatActivity() {

    private val studentIds = ArrayList<String>()
    private val studentNames = ArrayList<String>()
    private var pickedDate = ""
    private var pickedTime = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_schedule_meeting)
        addBackArrow()

        val spinnerStudent = findViewById<Spinner>(R.id.spinnerStudent)
        val editTextTopic = findViewById<EditText>(R.id.editTextMeetingTopic)
        val editTextLocation = findViewById<EditText>(R.id.editTextMeetingLocation)
        val editTextLink = findViewById<EditText>(R.id.editTextMeetingLink)
        val editTextMessage = findViewById<EditText>(R.id.editTextMeetingMessage)
        val radioGroupType = findViewById<RadioGroup>(R.id.radioGroupMeetingType)
        val tilLocation = findViewById<View>(R.id.tilLocation)
        val tilLink = findViewById<View>(R.id.tilLink)
        val btnPickDate = findViewById<Button>(R.id.btnPickDate)
        val btnPickTime = findViewById<Button>(R.id.btnPickTime)
        val btnSave = findViewById<Button>(R.id.btnSaveMeeting)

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

        // Online: show the link field. Face to Face: show the location field
        radioGroupType.setOnCheckedChangeListener { _, checkedId ->
            val online = checkedId == R.id.radioOnline
            tilLink.visibility = if (online) View.VISIBLE else View.GONE
            tilLocation.visibility = if (online) View.GONE else View.VISIBLE
        }

        // Date picker (no past dates)
        btnPickDate.setOnClickListener {
            val cal = Calendar.getInstance()
            val dialog = DatePickerDialog(this, { _, y, m, d ->
                val picked = Calendar.getInstance()
                picked.set(y, m, d)
                pickedDate = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(picked.time)
                btnPickDate.text = pickedDate
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
            dialog.datePicker.minDate = System.currentTimeMillis() - 1000
            dialog.show()
        }

        // Time picker
        btnPickTime.setOnClickListener {
            val cal = Calendar.getInstance()
            TimePickerDialog(this, { _, h, min ->
                val picked = Calendar.getInstance()
                picked.set(Calendar.HOUR_OF_DAY, h)
                picked.set(Calendar.MINUTE, min)
                pickedTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(picked.time)
                btnPickTime.text = pickedTime
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
        }

        btnSave.setOnClickListener {
            val topic = editTextTopic.text.toString().trim()
            val online = radioGroupType.checkedRadioButtonId == R.id.radioOnline
            val type = if (online) "Online" else "Face to Face"
            val location = if (online) "" else editTextLocation.text.toString().trim()
            val link = if (online) editTextLink.text.toString().trim() else ""
            val message = editTextMessage.text.toString().trim()

            // Input validation
            if (studentIds.isEmpty()) {
                Toast.makeText(this, "No approved student yet. Approve a proposal first", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            if (topic.isEmpty()) {
                Toast.makeText(this, "Please fill the topic", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!online && location.isEmpty()) {
                Toast.makeText(this, "Please enter the location", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (online && !link.startsWith("http")) {
                Toast.makeText(this, "Enter a valid meeting link (starts with http)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (pickedDate.isEmpty() || pickedTime.isEmpty()) {
                Toast.makeText(this, "Please select date and time", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selected = spinnerStudent.selectedItemPosition
            val studentId = studentIds[selected]
            val studentName = studentNames[selected]

            btnSave.isEnabled = false

            dbRef.child("users").child(uid).child("fullName").get()
                .addOnSuccessListener { snapshot ->
                    val supervisorName = snapshot.getValue(String::class.java) ?: ""
                    val id = dbRef.child("meetings").push().key ?: ""

                    val meeting = Meeting(
                        id = id,
                        studentId = studentId,
                        studentName = studentName,
                        supervisorId = uid,
                        supervisorName = supervisorName,
                        topic = topic,
                        message = message,
                        type = type,
                        date = pickedDate,
                        time = pickedTime,
                        location = location,
                        link = link,
                        status = "Scheduled"
                    )

                    dbRef.child("meetings").child(id).setValue(meeting)
                        .addOnCompleteListener { task ->
                            btnSave.isEnabled = true
                            if (task.isSuccessful) {
                                // Notify the student
                                val notificationId = dbRef.child("notifications").child(studentId).push().key ?: ""
                                val notification = hashMapOf(
                                    "id" to notificationId,
                                    "message" to "Meeting scheduled by " + supervisorName + ": " + topic +
                                            " (" + type + ") on " + pickedDate + " at " + pickedTime +
                                            (if (message.isNotEmpty()) "\nNote: " + message else ""),
                                    "date" to SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()),
                                    "type" to "meeting",
                                    "isRead" to false
                                )
                                dbRef.child("notifications").child(studentId)
                                    .child(notificationId).setValue(notification)

                                Toast.makeText(this, "Meeting scheduled with " + studentName, Toast.LENGTH_SHORT).show()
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

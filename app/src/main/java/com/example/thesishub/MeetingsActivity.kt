package com.example.thesishub

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MeetingsActivity : AppCompatActivity() {

    private val meetingList = ArrayList<Meeting>()
    private lateinit var adapter: MeetingAdapter
    private lateinit var textViewEmpty: TextView
    private val dbRef = FirebaseDatabase.getInstance().reference
    private val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    private var role = "Student"
    private var meetingsRef: DatabaseReference? = null
    private var meetingsListener: ValueEventListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_meetings)
        addBackArrow()

        val btnSchedule = findViewById<Button>(R.id.btnScheduleMeeting)
        val listViewMeetings = findViewById<ListView>(R.id.listViewMeetings)
        textViewEmpty = findViewById(R.id.textViewNoMeetings)

        adapter = MeetingAdapter(this, meetingList)
        listViewMeetings.adapter = adapter

        btnSchedule.setOnClickListener {
            startActivity(Intent(this, ScheduleMeetingActivity::class.java))
        }

        listViewMeetings.setOnItemClickListener { _, _, position, _ ->
            val m = meetingList[position]
            if (role == "Supervisor") showSupervisorOptions(m) else showDetails(m)
        }

        // First find out if the user is a Student or a Supervisor
        dbRef.child("users").child(uid).child("role").get()
            .addOnSuccessListener { snapshot ->
                role = snapshot.getValue(String::class.java) ?: "Student"
                if (role == "Supervisor") {
                    btnSchedule.visibility = View.VISIBLE
                }
                loadMeetings()
            }
    }

    private fun loadMeetings() {
        meetingsRef = dbRef.child("meetings")
        meetingsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                meetingList.clear()
                for (child in snapshot.children) {
                    val m = child.getValue(Meeting::class.java)
                    if (m != null) {
                        // Supervisor sees meetings he/she created, Student sees own meetings
                        val visible = if (role == "Supervisor") m.supervisorId == uid else m.studentId == uid
                        if (visible) meetingList.add(m)
                    }
                }
                meetingList.reverse()   // newest first
                adapter.notifyDataSetChanged()
                textViewEmpty.visibility = if (meetingList.isEmpty()) View.VISIBLE else View.GONE
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@MeetingsActivity, error.message, Toast.LENGTH_LONG).show()
            }
        }
        meetingsRef?.addValueEventListener(meetingsListener!!)
    }

    private fun showDetails(m: Meeting) {
        var message = "Student: " + m.studentName +
                "\nSupervisor: " + m.supervisorName +
                "\nType: " + m.type +
                "\nDate: " + m.date +
                "\nTime: " + m.time
        message += if (m.type == "Online") "\nLink: " + m.link else "\nLocation: " + m.location
        message += "\nStatus: " + m.status
        if (m.message.isNotEmpty()) {
            message += "\n\nMessage:\n" + m.message
        }

        val builder = AlertDialog.Builder(this)
            .setTitle(m.topic)
            .setMessage(message)
            .setPositiveButton("Close", null)

        // Online meeting: button to open the link
        if (m.type == "Online" && m.link.isNotEmpty()) {
            builder.setNeutralButton("Join Meeting") { _, _ -> openLink(m.link) }
        }
        // Student can view the supervisor's profile
        if (role != "Supervisor") {
            builder.setNegativeButton("Supervisor Profile") { _, _ -> openProfile(m.supervisorId) }
        }
        builder.show()
    }

    private fun showSupervisorOptions(m: Meeting) {
        val options = arrayOf("View Details", "View Student Profile", "Mark Completed", "Cancel Meeting")
        AlertDialog.Builder(this)
            .setTitle(m.topic + "\nWith " + m.studentName)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showDetails(m)
                    1 -> openProfile(m.studentId)
                    2 -> updateStatus(m, "Completed")
                    3 -> updateStatus(m, "Cancelled")
                }
            }
            .show()
    }

    private fun openProfile(userId: String) {
        val intent = Intent(this, ProfileActivity::class.java)
        intent.putExtra("userId", userId)
        startActivity(intent)
    }

    // Implicit intent: open the link in the browser
    private fun openLink(link: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
        } catch (e: Exception) {
            Toast.makeText(this, "Cannot open link", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateStatus(m: Meeting, status: String) {
        dbRef.child("meetings").child(m.id).child("status").setValue(status)

        // Notify the student
        val notificationId = dbRef.child("notifications").child(m.studentId).push().key ?: return
        val notification = hashMapOf(
            "id" to notificationId,
            "message" to "Your meeting \"" + m.topic + "\" on " + m.date + " is now: " + status,
            "date" to SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()),
            "type" to "meeting",
            "isRead" to false
        )
        dbRef.child("notifications").child(m.studentId).child(notificationId).setValue(notification)

        Toast.makeText(this, "Meeting " + status, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        meetingsListener?.let { meetingsRef?.removeEventListener(it) }
    }
}

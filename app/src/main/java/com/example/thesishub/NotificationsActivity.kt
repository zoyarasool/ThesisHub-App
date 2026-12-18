package com.example.thesishub

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotificationsActivity : AppCompatActivity() {

    private val dbRef = FirebaseDatabase.getInstance().reference
    private val notifications = ArrayList<NotificationItem>()
    private var role = "Student"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)
        addBackArrow()

        val listView = findViewById<ListView>(R.id.listViewNotifications)
        val textViewEmpty = findViewById<TextView>(R.id.textViewNoNotifications)

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val ref = dbRef.child("notifications").child(uid)

        val adapter = NotificationAdapter(this, notifications)
        listView.adapter = adapter

        // Find out if the user is a Student or a Supervisor
        dbRef.child("users").child(uid).child("role").get()
            .addOnSuccessListener { snapshot ->
                role = snapshot.getValue(String::class.java) ?: "Student"
            }

        // Load notifications
        ref.get().addOnSuccessListener { snapshot ->
            for (child in snapshot.children) {
                val message = child.child("message").getValue(String::class.java) ?: ""
                val date = child.child("date").getValue(String::class.java) ?: ""
                val proposalId = child.child("proposalId").getValue(String::class.java) ?: ""
                val isRead = child.child("isRead").getValue(Boolean::class.java) ?: false

                // Which kind of notification is it? (old ones have no "type", so guess)
                var type = child.child("type").getValue(String::class.java) ?: ""
                if (type.isEmpty()) {
                    type = if (proposalId.isNotEmpty()) "proposal"
                    else if (message.startsWith("Your proposal") || message.startsWith("New proposal")) "proposal"
                    else if (message.contains("meeting", ignoreCase = true)) "meeting"
                    else if (message.contains("task", ignoreCase = true) ||
                        message.contains("milestone", ignoreCase = true)) "task"
                    else "other"
                }

                notifications.add(NotificationItem(message, date, proposalId, type, !isRead))

                // Mark as read (the count on the dashboard becomes 0)
                if (!isRead) {
                    child.ref.child("isRead").setValue(true)
                }
            }
            notifications.reverse()   // newest first
            adapter.notifyDataSetChanged()
            textViewEmpty.visibility = if (notifications.isEmpty()) View.VISIBLE else View.GONE
        }

        // Tap a notification to open its page (meeting, task or proposal)
        listView.setOnItemClickListener { _, _, position, _ ->
            val item = notifications[position]
            when (item.type) {
                "meeting" -> {
                    startActivity(Intent(this, MeetingsActivity::class.java))
                    return@setOnItemClickListener
                }
                "task" -> {
                    startActivity(Intent(this, ProgressActivity::class.java))
                    return@setOnItemClickListener
                }
            }

            val proposalId = item.proposalId
            if (proposalId.isEmpty()) {
                Toast.makeText(this, "No page linked to this notification", Toast.LENGTH_SHORT).show()
                return@setOnItemClickListener
            }

            dbRef.child("proposals").child(proposalId).get()
                .addOnSuccessListener { snap ->
                    val p = snap.getValue(Proposal::class.java)
                    if (p == null) {
                        Toast.makeText(this, "Proposal not found", Toast.LENGTH_SHORT).show()
                    } else if (role == "Supervisor") {
                        showSupervisorOptions(p)
                    } else {
                        showDetails(p)
                    }
                }
        }
    }

    private fun showSupervisorOptions(p: Proposal) {
        val options = arrayOf("View Proposal Details", "Approve", "Reject", "Request Revision")
        AlertDialog.Builder(this)
            .setTitle(p.title)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showDetails(p)
                    1 -> updateStatus(p, "Approved")
                    2 -> updateStatus(p, "Rejected")
                    3 -> updateStatus(p, "Revision Needed")
                }
            }
            .show()
    }

    private fun showDetails(p: Proposal) {
        val message = "Student: " + p.studentName +
                "\nSupervisor: " + p.supervisorName +
                "\nResearch Area: " + p.researchArea +
                "\nDate: " + p.date +
                "\nStatus: " + p.status +
                "\n\nDescription:\n" + p.description

        val builder = AlertDialog.Builder(this)
            .setTitle(p.title)
            .setMessage(message)
            .setPositiveButton("Close", null)

        // Show the button only if document links were attached
        val links = p.links()
        if (links.isNotEmpty()) {
            val label = if (links.size > 1) "Open Documents" else "Open Document"
            builder.setNeutralButton(label) { _, _ -> DocumentLinks.open(this, links) }
        }
        builder.show()
    }

    private fun updateStatus(p: Proposal, status: String) {
        dbRef.child("proposals").child(p.id).child("status").setValue(status)

        // Notify the student
        val notificationId = dbRef.child("notifications").child(p.studentId).push().key ?: return
        val notification = hashMapOf(
            "id" to notificationId,
            "proposalId" to p.id,
            "message" to "Your proposal \"" + p.title + "\" is now: " + status,
            "date" to SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()),
            "isRead" to false
        )
        dbRef.child("notifications").child(p.studentId).child(notificationId).setValue(notification)

        Toast.makeText(this, "Proposal " + status, Toast.LENGTH_SHORT).show()
    }
}
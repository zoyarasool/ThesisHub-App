package com.example.thesishub

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ListView
import android.widget.ProgressBar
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

class ProgressActivity : AppCompatActivity() {

    private val taskList = ArrayList<TaskItem>()
    private lateinit var adapter: TaskAdapter
    private lateinit var textViewEmpty: TextView
    private lateinit var textViewProgress: TextView
    private lateinit var progressBar: ProgressBar
    private val dbRef = FirebaseDatabase.getInstance().reference
    private val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    private var role = "Student"
    private var tasksRef: DatabaseReference? = null
    private var tasksListener: ValueEventListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_progress)
        addBackArrow()

        val btnAdd = findViewById<Button>(R.id.btnAddTask)
        val listViewTasks = findViewById<ListView>(R.id.listViewTasks)
        textViewEmpty = findViewById(R.id.textViewNoTasks)
        textViewProgress = findViewById(R.id.textViewProgress)
        progressBar = findViewById(R.id.progressBarTasks)

        adapter = TaskAdapter(this, taskList)
        listViewTasks.adapter = adapter

        btnAdd.setOnClickListener {
            startActivity(Intent(this, AddTaskActivity::class.java))
        }

        listViewTasks.setOnItemClickListener { _, _, position, _ ->
            val m = taskList[position]
            if (role == "Supervisor") showSupervisorOptions(m) else showStudentOptions(m)
        }

        // First find out if the user is a Student or a Supervisor
        dbRef.child("users").child(uid).child("role").get()
            .addOnSuccessListener { snapshot ->
                role = snapshot.getValue(String::class.java) ?: "Student"
                if (role == "Supervisor") {
                    btnAdd.visibility = View.VISIBLE
                }
                loadTasks()
            }
    }

    private fun loadTasks() {
        tasksRef = dbRef.child("milestones")
        tasksListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                taskList.clear()
                for (child in snapshot.children) {
                    val m = child.getValue(TaskItem::class.java)
                    if (m != null) {
                        // Supervisor sees tasks he/she created, Student sees own tasks
                        val visible = if (role == "Supervisor") m.supervisorId == uid else m.studentId == uid
                        if (visible) taskList.add(m)
                    }
                }
                taskList.reverse()   // newest first
                adapter.notifyDataSetChanged()
                textViewEmpty.visibility = if (taskList.isEmpty()) View.VISIBLE else View.GONE
                updateProgress()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@ProgressActivity, error.message, Toast.LENGTH_LONG).show()
            }
        }
        tasksRef?.addValueEventListener(tasksListener!!)
    }

    // Progress bar: completed tasks out of all tasks
    private fun updateProgress() {
        val total = taskList.size
        val done = taskList.count { it.status == "Completed" }
        val percent = if (total == 0) 0 else done * 100 / total
        textViewProgress.text = "Progress: $done of $total completed ($percent%)"
        progressBar.progress = percent
    }

    private fun showDetails(m: TaskItem) {
        var message = "Student: " + m.studentName +
                "\nSupervisor: " + m.supervisorName +
                "\nDue Date: " + m.dueDate +
                "\nStatus: " + m.status
        if (m.description.isNotEmpty()) {
            message += "\n\nDescription:\n" + m.description
        }
        AlertDialog.Builder(this)
            .setTitle(m.title)
            .setMessage(message)
            .setPositiveButton("Close", null)
            .show()
    }

    // Student: change the status of the task
    private fun showStudentOptions(m: TaskItem) {
        val options = arrayOf("View Details", "Mark In Progress", "Mark Completed", "Mark Pending")
        AlertDialog.Builder(this)
            .setTitle(m.title)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showDetails(m)
                    1 -> updateStatus(m, "In Progress")
                    2 -> updateStatus(m, "Completed")
                    3 -> updateStatus(m, "Pending")
                }
            }
            .show()
    }

    // Supervisor: view details or delete
    private fun showSupervisorOptions(m: TaskItem) {
        val options = arrayOf("View Details", "Delete TaskItem")
        AlertDialog.Builder(this)
            .setTitle(m.title + "\nFor " + m.studentName)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showDetails(m)
                    1 -> confirmDelete(m)
                }
            }
            .show()
    }

    private fun confirmDelete(m: TaskItem) {
        AlertDialog.Builder(this)
            .setTitle("Delete task?")
            .setMessage("\"" + m.title + "\" will be deleted for " + m.studentName + ". This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                dbRef.child("milestones").child(m.id).removeValue()
                Toast.makeText(this, "Task deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateStatus(m: TaskItem, status: String) {
        if (m.status == status) {
            Toast.makeText(this, "Already " + status, Toast.LENGTH_SHORT).show()
            return
        }
        dbRef.child("milestones").child(m.id).child("status").setValue(status)

        // Notify the supervisor
        val notificationId = dbRef.child("notifications").child(m.supervisorId).push().key ?: return
        val notification = hashMapOf(
            "id" to notificationId,
            "message" to m.studentName + " updated task \"" + m.title + "\" to: " + status,
            "date" to SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()),
            "type" to "task",
            "isRead" to false
        )
        dbRef.child("notifications").child(m.supervisorId).child(notificationId).setValue(notification)

        Toast.makeText(this, "Task " + status, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        tasksListener?.let { tasksRef?.removeEventListener(it) }
    }
}

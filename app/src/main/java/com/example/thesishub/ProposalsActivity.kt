package com.example.thesishub

import android.content.Intent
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
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class ProposalsActivity : AppCompatActivity() {

    private val proposalList = ArrayList<Proposal>()
    private lateinit var adapter: ProposalAdapter
    private lateinit var textViewEmpty: TextView
    private val dbRef = FirebaseDatabase.getInstance().reference
    private val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    private var role = "Student"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_proposals)
        addBackArrow()

        val btnNewProposal = findViewById<Button>(R.id.btnNewProposal)
        val listViewProposals = findViewById<ListView>(R.id.listViewProposals)
        textViewEmpty = findViewById(R.id.textViewEmpty)

        adapter = ProposalAdapter(this, proposalList)
        listViewProposals.adapter = adapter

        btnNewProposal.setOnClickListener {
            startActivity(Intent(this, AddProposalActivity::class.java))
        }

        listViewProposals.setOnItemClickListener { _, _, position, _ ->
            val p = proposalList[position]
            if (role == "Supervisor") {
                showReviewDialog(p)
            } else {
                showStudentOptions(p)
            }
        }

        // First find out if the user is a Student or a Supervisor
        dbRef.child("users").child(uid).child("role").get()
            .addOnSuccessListener { snapshot ->
                role = snapshot.getValue(String::class.java) ?: "Student"
                if (role == "Supervisor") {
                    btnNewProposal.visibility = View.GONE
                }
                loadProposals()
            }
    }

    private fun loadProposals() {
        dbRef.child("proposals").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                proposalList.clear()
                for (child in snapshot.children) {
                    val p = child.getValue(Proposal::class.java)
                    if (p != null) {
                        // Supervisor sees proposals sent to him/her, Student sees own proposals
                        val visible = if (role == "Supervisor") p.supervisorId == uid else p.studentId == uid
                        if (visible) {
                            proposalList.add(p)
                        }
                    }
                }
                proposalList.reverse()   // newest first
                adapter.notifyDataSetChanged()
                textViewEmpty.visibility = if (proposalList.isEmpty()) View.VISIBLE else View.GONE
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@ProposalsActivity, error.message, Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun showReviewDialog(p: Proposal) {
        val options = arrayOf("Approve", "Reject", "Request Revision", "Open Document", "View Student Profile")
        AlertDialog.Builder(this)
            .setTitle(p.title + "\nBy " + p.studentName)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> updateStatus(p, "Approved")
                    1 -> updateStatus(p, "Rejected")
                    2 -> updateStatus(p, "Revision Needed")
                    3 -> DocumentLinks.open(this, p.links())
                    4 -> openProfile(p.studentId)
                }
            }
            .show()
    }

    private fun showStudentOptions(p: Proposal) {
        val options = arrayOf("Open Document", "View Supervisor Profile")
        AlertDialog.Builder(this)
            .setTitle(p.title + "\nTo " + p.supervisorName)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> DocumentLinks.open(this, p.links())
                    1 -> openProfile(p.supervisorId)
                }
            }
            .show()
    }

    private fun openProfile(userId: String) {
        val intent = Intent(this, ProfileActivity::class.java)
        intent.putExtra("userId", userId)
        startActivity(intent)
    }

    private fun updateStatus(p: Proposal, status: String) {
        dbRef.child("proposals").child(p.id).child("status").setValue(status)

        // Notify the student
        val notificationId = dbRef.child("notifications").child(p.studentId).push().key ?: return
        val notification = hashMapOf(
            "id" to notificationId,
            "message" to "Your proposal \"" + p.title + "\" is now: " + status,
            "date" to java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
                .format(java.util.Date()),
            "isRead" to false
        )
        dbRef.child("notifications").child(p.studentId).child(notificationId).setValue(notification)

        Toast.makeText(this, "Proposal " + status, Toast.LENGTH_SHORT).show()
    }
}
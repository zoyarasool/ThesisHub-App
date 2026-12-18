package com.example.thesishub

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.GridView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class DashboardActivity : AppCompatActivity() {

    private val dbRef = FirebaseDatabase.getInstance().reference
    private var notificationRef: DatabaseReference? = null
    private var notificationListener: ValueEventListener? = null

    // The user's details (loaded once, shown in the profile bottom sheet)
    private var profileLoaded = false
    private var userName = ""
    private var userRole = "Student"
    private var userEmail = ""
    private var userDepartment = ""
    private var userStudentId = ""
    private var userBatch = ""
    private var userSection = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val gridViewDashboard = findViewById<GridView>(R.id.gridViewDashboard)
        val textViewTitle = findViewById<TextView>(R.id.textViewDashboardTitle)
        val textViewProfileCircle = findViewById<TextView>(R.id.textViewProfileCircle)
        val layoutBottomBar = findViewById<View>(R.id.layoutBottomBar)

        // Keep the bottom bar above the system navigation bar
        val bottomPadding = layoutBottomBar.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(layoutBottomBar) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, bottomPadding + bars.bottom)
            insets
        }

        val titles = arrayOf("Proposals", "Progress Tracker", "Meetings", "Notifications")

        val icons = arrayOf(
            R.drawable.ic_proposals,
            R.drawable.ic_progress,
            R.drawable.ic_meetings,
            R.drawable.ic_notifications
        )

        // Red badge counts: only the Notifications card (position 3) uses it
        val badges = IntArray(titles.size)

        val adapter = DashboardAdapter(this, titles, icons, badges)
        gridViewDashboard.adapter = adapter

        // Load the user's details: different dashboard for Student and Supervisor
        dbRef.child("users").child(uid).get()
            .addOnSuccessListener { snapshot ->
                userName = snapshot.child("fullName").getValue(String::class.java) ?: ""
                userRole = snapshot.child("role").getValue(String::class.java) ?: "Student"
                userEmail = snapshot.child("email").getValue(String::class.java) ?: "-"
                userDepartment = snapshot.child("department").getValue(String::class.java) ?: "-"
                userStudentId = snapshot.child("studentId").getValue(String::class.java) ?: "-"
                userBatch = snapshot.child("batch").getValue(String::class.java) ?: "-"
                userSection = snapshot.child("section").getValue(String::class.java) ?: "-"
                profileLoaded = true

                // First letter of the name goes into the circle
                textViewProfileCircle.text = userName.firstOrNull()?.uppercase() ?: "?"

                if (userRole == "Supervisor") {
                    textViewTitle.text = "Supervisor Dashboard"
                    titles[0] = "Student Proposals"
                    titles[1] = "Student Progress"
                } else {
                    textViewTitle.text = "Student Dashboard"
                }
                adapter.notifyDataSetChanged()
            }

        // Live count of unread notifications (shown as a red badge)
        notificationRef = dbRef.child("notifications").child(uid)
        notificationListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var unread = 0
                for (child in snapshot.children) {
                    val isRead = child.child("isRead").getValue(Boolean::class.java) ?: false
                    if (!isRead) unread++
                }
                badges[3] = unread
                adapter.notifyDataSetChanged()
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        notificationRef?.addValueEventListener(notificationListener!!)

        gridViewDashboard.setOnItemClickListener { _, _, position, _ ->
            when (position) {
                0 -> startActivity(Intent(this, ProposalsActivity::class.java))
                1 -> startActivity(Intent(this, ProgressActivity::class.java))
                2 -> startActivity(Intent(this, MeetingsActivity::class.java))
                3 -> startActivity(Intent(this, NotificationsActivity::class.java))
            }
        }

        // Tap the circle: show details and logout
        textViewProfileCircle.setOnClickListener { showProfileSheet() }
    }

    private fun showProfileSheet() {
        if (!profileLoaded) {
            Toast.makeText(this, "Loading profile...", Toast.LENGTH_SHORT).show()
            return
        }

        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_profile, null)

        view.findViewById<TextView>(R.id.textViewSheetCircle).text =
            userName.firstOrNull()?.uppercase() ?: "?"
        view.findViewById<TextView>(R.id.textViewSheetName).text = userName
        view.findViewById<TextView>(R.id.textViewSheetRole).text = userRole
        view.findViewById<TextView>(R.id.textViewSheetEmail).text = "Email: $userEmail"
        view.findViewById<TextView>(R.id.textViewSheetDepartment).text = "Department: $userDepartment"

        val textViewStudentId = view.findViewById<TextView>(R.id.textViewSheetStudentId)
        val textViewBatchSection = view.findViewById<TextView>(R.id.textViewSheetBatchSection)
        if (userRole == "Supervisor") {
            textViewStudentId.visibility = View.GONE
            textViewBatchSection.visibility = View.GONE
        } else {
            textViewStudentId.text = "Student ID: $userStudentId"
            textViewBatchSection.text = "Batch: $userBatch    Section: $userSection"
        }

        // Dark mode switch: save the choice and change the theme of the whole app
        val switchDarkMode = view.findViewById<MaterialSwitch>(R.id.switchDarkMode)
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        switchDarkMode.isChecked = prefs.getBoolean("dark_mode", false)
        switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("dark_mode", isChecked).apply()
            dialog.dismiss()
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        // Logout: go back to the Login screen and clear the other screens
        view.findViewById<Button>(R.id.btnSheetLogout).setOnClickListener {
            dialog.dismiss()
            FirebaseAuth.getInstance().signOut()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }

        dialog.setContentView(view)
        dialog.show()
    }

    override fun onDestroy() {
        super.onDestroy()
        notificationListener?.let { notificationRef?.removeEventListener(it) }
    }
}

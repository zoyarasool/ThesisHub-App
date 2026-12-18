package com.example.thesishub

data class TaskItem(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val supervisorId: String = "",
    val supervisorName: String = "",
    val title: String = "",
    val description: String = "",
    val dueDate: String = "",
    val status: String = "Pending"   // "Pending", "In Progress" or "Completed"
)

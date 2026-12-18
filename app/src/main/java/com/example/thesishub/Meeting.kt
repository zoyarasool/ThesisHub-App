package com.example.thesishub

data class Meeting(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val supervisorId: String = "",
    val supervisorName: String = "",
    val topic: String = "",
    val message: String = "",
    val type: String = "Face to Face",   // "Face to Face" or "Online"
    val date: String = "",
    val time: String = "",
    val location: String = "",           // venue, used for Face to Face
    val link: String = "",               // meeting link, used for Online
    val status: String = "Scheduled"
)

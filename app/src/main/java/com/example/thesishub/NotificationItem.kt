package com.example.thesishub

// One notification shown as a card.
// type is "meeting", "task", "proposal" or "other"
data class NotificationItem(
    val message: String,
    val date: String,
    val proposalId: String,
    val type: String,
    val isUnread: Boolean
)

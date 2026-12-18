package com.example.thesishub

data class Proposal(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val supervisorId: String = "",
    val supervisorName: String = "",
    val title: String = "",
    val description: String = "",
    val researchArea: String = "",
    val documentLink: String = "",                  // first link (kept for old proposals)
    val documentLinks: List<String> = emptyList(),  // all links
    val status: String = "Pending",
    val date: String = ""
) {
    // All document links of this proposal (also works for old proposals with one link)
    fun links(): List<String> {
        return if (documentLinks.isNotEmpty()) documentLinks
        else if (documentLink.isNotEmpty()) listOf(documentLink)
        else emptyList()
    }
}

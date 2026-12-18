package com.example.thesishub

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.appcompat.app.AlertDialog

object DocumentLinks {

    // One link: open it directly. Many links: let the user choose one.
    fun open(context: Context, links: List<String>) {
        when {
            links.isEmpty() ->
                Toast.makeText(context, "No document attached", Toast.LENGTH_SHORT).show()
            links.size == 1 -> view(context, links[0])
            else -> {
                val items = links.mapIndexed { i, link -> "Document " + (i + 1) + "\n" + link }.toTypedArray()
                AlertDialog.Builder(context)
                    .setTitle("Documents")
                    .setItems(items) { _, which -> view(context, links[which]) }
                    .setNegativeButton("Close", null)
                    .show()
            }
        }
    }

    // Implicit intent: open the link in the browser
    private fun view(context: Context, link: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot open link", Toast.LENGTH_SHORT).show()
        }
    }
}

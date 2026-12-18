package com.example.thesishub

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView

class NotificationAdapter(
    private val context: Context,
    private val notifications: List<NotificationItem>
) : BaseAdapter() {

    override fun getCount(): Int = notifications.size
    override fun getItem(position: Int): Any = notifications[position]
    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView
            ?: LayoutInflater.from(context).inflate(R.layout.item_notification, parent, false)

        val n = notifications[position]

        // Each type has its own icon, name and color
        val label: String
        val color: Int
        val icon: Int
        when (n.type) {
            "meeting" -> {
                label = "MEETING"; color = Color.parseColor("#0EA5E9"); icon = R.drawable.ic_meetings
            }
            "task" -> {
                label = "TASK"; color = Color.parseColor("#D97706"); icon = R.drawable.ic_progress
            }
            "proposal" -> {
                label = "PROPOSAL"; color = Color.parseColor("#8B5CF6"); icon = R.drawable.ic_proposals
            }
            else -> {
                label = "UPDATE"; color = Color.parseColor("#64748B"); icon = R.drawable.ic_notifications
            }
        }

        val imageViewType = view.findViewById<ImageView>(R.id.imageViewNType)
        imageViewType.setImageResource(icon)
        imageViewType.imageTintList = ColorStateList.valueOf(color)

        val textViewType = view.findViewById<TextView>(R.id.textViewNType)
        textViewType.text = label
        textViewType.setTextColor(color)

        view.findViewById<TextView>(R.id.textViewNMessage).text = n.message
        view.findViewById<TextView>(R.id.textViewNDate).text = n.date
        view.findViewById<TextView>(R.id.textViewNNew).visibility =
            if (n.isUnread) View.VISIBLE else View.GONE

        // Unread cards get a colored border
        (view as MaterialCardView).strokeColor = if (n.isUnread) color
        else ContextCompat.getColor(context, R.color.card_border)

        return view
    }
}

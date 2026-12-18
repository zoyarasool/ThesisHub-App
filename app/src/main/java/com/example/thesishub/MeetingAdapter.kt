package com.example.thesishub

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView

class MeetingAdapter(
    private val context: Context,
    private val meetings: List<Meeting>
) : BaseAdapter() {

    override fun getCount(): Int = meetings.size
    override fun getItem(position: Int): Any = meetings[position]
    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView
            ?: LayoutInflater.from(context).inflate(R.layout.item_meeting, parent, false)

        val m = meetings[position]

        view.findViewById<TextView>(R.id.textViewMTopic).text = m.topic
        view.findViewById<TextView>(R.id.textViewMWith).text =
            "Student: " + m.studentName + "  |  Supervisor: " + m.supervisorName
        val where = if (m.type == "Online") "Online meeting" else m.location
        view.findViewById<TextView>(R.id.textViewMWhen).text =
            m.date + "  at  " + m.time + "\n" + m.type + ": " + where

        val textViewStatus = view.findViewById<TextView>(R.id.textViewMStatus)
        textViewStatus.text = "Status: " + m.status
        val color = when (m.status) {
            "Completed" -> "#16A34A"
            "Cancelled" -> "#DC2626"
            else -> "#4338CA"
        }
        textViewStatus.setTextColor(Color.parseColor(color))

        return view
    }
}

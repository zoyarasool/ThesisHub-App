package com.example.thesishub

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView

class TaskAdapter(
    private val context: Context,
    private val tasks: List<TaskItem>
) : BaseAdapter() {

    override fun getCount(): Int = tasks.size
    override fun getItem(position: Int): Any = tasks[position]
    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView
            ?: LayoutInflater.from(context).inflate(R.layout.item_task, parent, false)

        val m = tasks[position]

        view.findViewById<TextView>(R.id.textViewTaskTitle).text = m.title
        view.findViewById<TextView>(R.id.textViewTaskInfo).text =
            "Student: " + m.studentName + "  |  Supervisor: " + m.supervisorName
        view.findViewById<TextView>(R.id.textViewTaskDue).text = "Due: " + m.dueDate

        val textViewStatus = view.findViewById<TextView>(R.id.textViewTaskStatus)
        textViewStatus.text = "Status: " + m.status
        val color = when (m.status) {
            "Completed" -> "#16A34A"
            "In Progress" -> "#D97706"
            else -> "#64748B"
        }
        textViewStatus.setTextColor(Color.parseColor(color))

        return view
    }
}

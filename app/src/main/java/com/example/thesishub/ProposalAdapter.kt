package com.example.thesishub

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView

class ProposalAdapter(
    private val context: Context,
    private val proposals: List<Proposal>
) : BaseAdapter() {

    override fun getCount(): Int = proposals.size
    override fun getItem(position: Int): Any = proposals[position]
    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView
            ?: LayoutInflater.from(context).inflate(R.layout.item_proposal, parent, false)

        val p = proposals[position]

        view.findViewById<TextView>(R.id.textViewPTitle).text = p.title
        view.findViewById<TextView>(R.id.textViewPInfo).text =
            "By: " + p.studentName + "  |  To: " + p.supervisorName + "\n" + p.researchArea + "  |  " + p.date
        view.findViewById<TextView>(R.id.textViewPDescription).text = p.description

        val textViewStatus = view.findViewById<TextView>(R.id.textViewPStatus)
        var statusText = "Status: " + p.status
        val linkCount = p.links().size
        if (linkCount == 1) {
            statusText += "   |   Document attached"
        } else if (linkCount > 1) {
            statusText += "   |   " + linkCount + " documents attached"
        }
        textViewStatus.text = statusText

        val color = when (p.status) {
            "Approved" -> "#16A34A"
            "Rejected" -> "#DC2626"
            "Revision Needed" -> "#D97706"
            else -> "#64748B"
        }
        textViewStatus.setTextColor(Color.parseColor(color))

        return view
    }
}
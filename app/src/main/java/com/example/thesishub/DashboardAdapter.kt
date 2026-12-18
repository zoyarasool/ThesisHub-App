package com.example.thesishub

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView

class DashboardAdapter(
    private val context: Context,
    private val titles: Array<String>,
    private val icons: Array<Int>,
    private val badges: IntArray   // red badge count for each card (0 = no badge)
) : BaseAdapter() {

    override fun getCount(): Int = titles.size

    override fun getItem(position: Int): Any = titles[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        // Create the card layout (grid_item.xml) if it does not exist yet
        val view = convertView
            ?: LayoutInflater.from(context).inflate(R.layout.grid_item, parent, false)

        val imageViewIcon = view.findViewById<ImageView>(R.id.imageViewIcon)
        val textViewTitle = view.findViewById<TextView>(R.id.textViewTitle)
        val textViewBadge = view.findViewById<TextView>(R.id.textViewBadge)

        // Put the data of this position into the card
        imageViewIcon.setImageResource(icons[position])
        textViewTitle.text = titles[position]

        // Red circle with the count (shows 9+ for big numbers)
        val count = badges[position]
        if (count > 0) {
            textViewBadge.text = if (count > 9) "9+" else count.toString()
            textViewBadge.visibility = View.VISIBLE
        } else {
            textViewBadge.visibility = View.GONE
        }

        return view
    }
}

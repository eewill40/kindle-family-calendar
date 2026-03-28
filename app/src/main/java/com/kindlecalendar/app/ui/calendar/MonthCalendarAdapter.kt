package com.kindlecalendar.app.ui.calendar

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.LinearLayout
import android.widget.TextView
import com.kindlecalendar.app.R
import com.kindlecalendar.app.data.model.Event
import com.kindlecalendar.app.util.isToday
import java.util.*

class MonthCalendarAdapter(
    private val context: Context,
    private var days: List<DayItem>,
    private var events: List<Event>,
    private val onDayClick: (Calendar) -> Unit
) : BaseAdapter() {

    fun updateDays(newDays: List<DayItem>) {
        days = newDays
        notifyDataSetChanged()
    }

    fun updateEvents(newEvents: List<Event>) {
        events = newEvents
        notifyDataSetChanged()
    }

    override fun getCount(): Int = days.size

    override fun getItem(position: Int): Any = days[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_calendar_day, parent, false)

        val dayItem = days[position]
        val tvDay = view.findViewById<TextView>(R.id.tv_day)
        val eventsContainer = view.findViewById<LinearLayout>(R.id.events_container)

        tvDay.text = dayItem.day.toString()
        tvDay.setTextColor(
            if (dayItem.isCurrentMonth) {
                context.getColor(R.color.md_on_surface)
            } else {
                context.getColor(R.color.md_on_surface_variant)
            }
        )

        // Highlight today
        if (dayItem.calendar.isToday()) {
            tvDay.setBackgroundResource(R.drawable.bg_today_indicator)
        } else {
            tvDay.setBackgroundResource(android.R.color.transparent)
        }

        // Clear previous event dots
        eventsContainer.removeAllViews()

        // Add event dots (limit to 3)
        val dayEvents = events.filter { event ->
            val eventDate = Calendar.getInstance().apply { timeInMillis = event.startTime }
            eventDate.set(Calendar.HOUR_OF_DAY, 0)
            eventDate.set(Calendar.MINUTE, 0)
            eventDate.set(Calendar.SECOND, 0)
            eventDate.set(Calendar.MILLISECOND, 0)

            val dayDate = dayItem.calendar.clone() as Calendar
            dayDate.set(Calendar.HOUR_OF_DAY, 0)
            dayDate.set(Calendar.MINUTE, 0)
            dayDate.set(Calendar.SECOND, 0)
            dayDate.set(Calendar.MILLISECOND, 0)

            eventDate.timeInMillis == dayDate.timeInMillis
        }.take(3)

        for (event in dayEvents) {
            val dot = View(context).apply {
                layoutParams = GridView.LayoutParams(
                    dpToPx(6),
                    dpToPx(6)
                )
                setBackgroundColor(event.color)
                setPadding(1, 1, 1, 1)
            }
            eventsContainer.addView(dot)
        }

        view.setOnClickListener {
            onDayClick(dayItem.calendar)
        }

        return view
    }

    private fun dpToPx(dp: Int): Int {
        val density = context.resources.displayMetrics.density
        return (dp * density).toInt()
    }
}

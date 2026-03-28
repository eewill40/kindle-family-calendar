package com.kindlecalendar.app.ui.calendar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridView
import android.widget.ImageButton
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.kindlecalendar.app.R
import com.kindlecalendar.app.data.model.Event
import com.kindlecalendar.app.util.endOfMonth
import com.kindlecalendar.app.util.startOfMonth
import com.kindlecalendar.app.util.toCalendarDate
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import timber.log.Timber
import java.text.SimpleDateFormat
import java.util.*

@AndroidEntryPoint
class MonthFragment : Fragment() {

    private lateinit var tvMonthYear: TextView
    private lateinit var btnPrevMonth: ImageButton
    private lateinit var btnNextMonth: ImageButton
    private lateinit var calendarGrid: GridView

    private var currentDate = Calendar.getInstance()
    private lateinit var monthAdapter: MonthCalendarAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_calendar, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvMonthYear = view.findViewById(R.id.tv_month_year)
        btnPrevMonth = view.findViewById(R.id.btn_prev_month)
        btnNextMonth = view.findViewById(R.id.btn_next_month)
        calendarGrid = view.findViewById(R.id.calendar_grid)

        setupClickListeners()
        setupAdapter()
        loadEvents()
        updateCalendar()
    }

    private fun setupClickListeners() {
        btnPrevMonth.setOnClickListener {
            currentDate.add(Calendar.MONTH, -1)
            updateCalendar()
        }

        btnNextMonth.setOnClickListener {
            currentDate.add(Calendar.MONTH, 1)
            updateCalendar()
        }
    }

    private fun setupAdapter() {
        monthAdapter = MonthCalendarAdapter(requireContext(), emptyList(), emptyList()) { dayCalendar ->
            // Day clicked - navigate to day view or show events
            navigateToDay(dayCalendar)
        }
        calendarGrid.adapter = monthAdapter
    }

    private fun loadEvents() {
        lifecycleScope.launch {
            val start = currentDate.startOfMonth()
            val end = currentDate.endOfMonth()

            // In production, get events from ViewModel
            // For now, using empty list
            monthAdapter.updateEvents(emptyList())
        }
    }

    private fun updateCalendar() {
        val monthName = SimpleDateFormat("MMMM", Locale.getDefault()).format(currentDate.time)
        val year = SimpleDateFormat("yyyy", Locale.getDefault()).format(currentDate.time)
        tvMonthYear.text = "$monthName $year"

        val daysInMonth = currentDate.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOfMonth = currentDate.clone() as Calendar
        firstDayOfMonth.set(Calendar.DAY_OF_MONTH, 1)
        val startDayOfWeek = firstDayOfMonth.get(Calendar.DAY_OF_WEEK)

        val days = mutableListOf<DayItem>()

        // Add empty items for days before the first day of the month
        val prevMonth = currentDate.clone() as Calendar
        prevMonth.set(Calendar.DAY_OF_MONTH, 0)
        val daysInPrevMonth = prevMonth.getActualMaximum(Calendar.DAY_OF_MONTH)

        for (i in (startDayOfWeek - 1) downTo 1) {
            days.add(
                DayItem(
                    day = daysInPrevMonth - i + 1,
                    calendar = getCalendarForDay(prevMonth, daysInPrevMonth - i + 1),
                    isCurrentMonth = false
                )
            )
        }

        // Add days of the current month
        for (day in 1..daysInMonth) {
            days.add(
                DayItem(
                    day = day,
                    calendar = getCalendarForDay(currentDate, day),
                    isCurrentMonth = true
                )
            )
        }

        // Add empty items to fill the grid (up to 6 rows)
        val totalCells = days.size
        val remainingCells = (7 * 6) - totalCells
        val nextMonth = currentDate.clone() as Calendar
        nextMonth.add(Calendar.MONTH, 1)

        for (i in 1..remainingCells) {
            days.add(
                DayItem(
                    day = i,
                    calendar = getCalendarForDay(nextMonth, i),
                    isCurrentMonth = false
                )
            )
        }

        monthAdapter.updateDays(days)
    }

    private fun getCalendarForDay(baseCalendar: Calendar, day: Int): Calendar {
        val calendar = baseCalendar.clone() as Calendar
        calendar.set(Calendar.DAY_OF_MONTH, day)
        return calendar
    }

    private fun navigateToDay(calendar: Calendar) {
        // In production, navigate to DayFragment with the selected date
        val dayFragment = DayFragment.newInstance(calendar.timeInMillis)
        parentFragmentManager.beginTransaction()
            .replace(R.id.nav_host_fragment, dayFragment)
            .addToBackStack(null)
            .commit()
    }

    fun refresh() {
        updateCalendar()
        loadEvents()
    }

    fun navigateToToday() {
        currentDate = Calendar.getInstance()
        updateCalendar()
    }
}

data class DayItem(
    val day: Int,
    val calendar: Calendar,
    val isCurrentMonth: Boolean,
    val events: List<Event> = emptyList()
)

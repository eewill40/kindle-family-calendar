package com.kindlecalendar.app.ui.calendar

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.kindlecalendar.app.R
import com.kindlecalendar.app.data.model.Event
import com.kindlecalendar.app.util.formatTime
import com.kindlecalendar.app.util.startOfDay
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import timber.log.Timber
import java.text.SimpleDateFormat
import java.util.*

@AndroidEntryPoint
class DayFragment : Fragment() {

    private lateinit var tvDate: TextView
    private lateinit var btnPrevDay: ImageButton
    private lateinit var btnNextDay: ImageButton
    private lateinit var timelineContainer: LinearLayout

    private var currentDate = Calendar.getInstance()
    private var selectedHour = -1
    private var selectedMinute = -1

    companion object {
        private const val ARG_DATE_MILLIS = "date_millis"

        fun newInstance(dateMillis: Long = System.currentTimeMillis()): DayFragment {
            val fragment = DayFragment()
            val args = Bundle()
            args.putLong(ARG_DATE_MILLIS, dateMillis)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_day, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Set initial date from arguments
        arguments?.getLong(ARG_DATE_MILLIS)?.let {
            currentDate.timeInMillis = it
        }

        tvDate = view.findViewById(R.id.tv_date)
        btnPrevDay = view.findViewById(R.id.btn_prev_day)
        btnNextDay = view.findViewById(R.id.btn_next_day)
        timelineContainer = view.findViewById(R.id.timeline_container)

        setupClickListeners()
        updateDayView()
        loadEvents()
    }

    private fun setupClickListeners() {
        btnPrevDay.setOnClickListener {
            currentDate.add(Calendar.DAY_OF_MONTH, -1)
            updateDayView()
        }

        btnNextDay.setOnClickListener {
            currentDate.add(Calendar.DAY_OF_MONTH, 1)
            updateDayView()
        }

        // Tap on timeline to add event
        timelineContainer.setOnClickListener {
            showTimePicker()
        }
    }

    private fun showTimePicker() {
        val timePickerDialog = TimePickerDialog(
            requireContext(),
            { _, hour, minute ->
                selectedHour = hour
                selectedMinute = minute
                showAddEventDialog(hour, minute)
            },
            Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
            Calendar.getInstance().get(Calendar.MINUTE),
            true
        )
        timePickerDialog.show()
    }

    private fun showAddEventDialog(hour: Int, minute: Int) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_add_event, null)

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.title_add_event)
            .setView(dialogView)
            .setPositiveButton(R.string.event_save) { _, _ ->
                saveEvent(dialogView)
            }
            .setNegativeButton(R.string.event_cancel, null)
            .create()

        dialogView.findViewById<EditText>(R.id.et_title)?.hint = "Event title"
        dialogView.findViewById<EditText>(R.id.et_description)?.hint = "Description (optional)"

        // Setup time pickers
        val startTimePicker = dialogView.findViewById<AutoCompleteTextView>(R.id.et_start_time)
        val endTimePicker = dialogView.findViewById<AutoCompleteTextView>(R.id.et_end_time)

        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        startTimePicker.setText(timeFormat.format(calendar.time))

        calendar.add(Calendar.HOUR, 1)
        endTimePicker.setText(timeFormat.format(calendar.time))

        // Setup calendar dropdown
        // In production, populate from available calendars

        // Setup color picker
        setupColorPicker(dialogView)

        dialog.show()
    }

    private fun setupColorPicker(dialogView: View) {
        val colorContainer = dialogView.findViewById<LinearLayout>(R.id.color_picker_container)
        val colors = listOf(
            R.color.calendar_event_blue,
            R.color.calendar_event_green,
            R.color.calendar_event_red,
            R.color.calendar_event_yellow,
            R.color.calendar_event_purple,
            R.color.calendar_event_orange,
            R.color.calendar_event_pink,
            R.color.calendar_event_brown
        )

        for (colorRes in colors) {
            val colorView = View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dpToPx(40), dpToPx(40)).apply {
                    setMargins(4, 4, 4, 4)
                }
                setBackgroundColor(requireContext().getColor(colorRes))
                setOnClickListener {
                    // Highlight selected color
                    colorContainer.children.forEach { child ->
                        child.background = null
                    }
                    background = android.graphics.drawable.ColorDrawable(
                        requireContext().getColor(R.color.md_primary)
                    )
                }
            }
            colorContainer.addView(colorView)
        }
    }

    private fun saveEvent(dialogView: View) {
        val title = dialogView.findViewById<EditText>(R.id.et_title)?.text.toString().trim()
        if (title.isEmpty()) {
            Toast.makeText(requireContext(), R.string.msg_error_empty_title, Toast.LENGTH_SHORT).show()
            return
        }

        // In production, create and save event
        val event = Event(
            title = title,
            description = dialogView.findViewById<EditText>(R.id.et_description)?.text.toString(),
            startTime = System.currentTimeMillis(),
            endTime = System.currentTimeMillis() + 60 * 60 * 1000, // 1 hour default
            color = R.color.calendar_event_blue
        )

        Timber.d("Event saved: ${event.title}")
    }

    private fun updateDayView() {
        val dateFormat = SimpleDateFormat("EEEE, MMMM dd", Locale.getDefault())
        tvDate.text = dateFormat.format(currentDate.time)

        // Clear and rebuild timeline
        timelineContainer.removeAllViews()
        createTimeline()
    }

    private fun createTimeline() {
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

        for (hour in 0..23) {
            val hourRow = createHourRow(hour)
            timelineContainer.addView(hourRow)
        }
    }

    private fun createHourRow(hour: Int): View {
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dpToPx(60)
            )
        }

        // Time label
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
        }
        val timeLabel = TextView(requireContext()).apply {
            text = timeFormat.format(calendar.time)
            width = dpToPx(50)
            gravity = Gravity.CENTER
            textSize = 12f
        }
        row.addView(timeLabel)

        // Divider line
        val divider = View(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                1
            )
            setBackgroundColor(requireContext().getColor(R.color.divider_color))
        }
        row.addView(divider)

        // Clickable area for adding events
        row.setOnClickListener {
            selectedHour = hour
            selectedMinute = 0
            showAddEventDialog(hour, 0)
        }

        return row
    }

    private fun loadEvents() {
        lifecycleScope.launch {
            // In production, load events for the day
            val start = currentDate.startOfDay()
            val end = start + (24 * 60 * 60 * 1000)

            // Add sample events for demonstration
            addSampleEvents()
        }
    }

    private fun addSampleEvents() {
        // This is a placeholder - in production, events would come from the database
        // and be rendered as blocks on the timeline
    }

    private fun dpToPx(dp: Int): Int {
        val density = requireContext().resources.displayMetrics.density
        return (dp * density).toInt()
    }

    fun refresh() {
        updateDayView()
        loadEvents()
    }

    fun navigateToToday() {
        currentDate = Calendar.getInstance()
        updateDayView()
    }
}

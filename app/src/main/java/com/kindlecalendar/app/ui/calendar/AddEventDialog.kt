package com.kindlecalendar.app.ui.calendar

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import com.kindlecalendar.app.R
import com.kindlecalendar.app.data.model.Event
import com.kindlecalendar.app.data.model.SyncStatus
import java.text.SimpleDateFormat
import java.util.*

class AddEventDialog(
    private val context: Context,
    private val calendars: List<CalendarItem>,
    private val onEventSaved: (Event) -> Unit
) {

    private var selectedColor = R.color.calendar_event_blue
    private var startHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    private var startMinute = Calendar.getInstance().get(Calendar.MINUTE)
    private var endHour = startHour + 1
    private var endMinute = 0
    private var isAllDay = false

    fun show() {
        val dialogView = LayoutInflater.from(context)
            .inflate(R.layout.dialog_add_event, null)

        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.title_add_event)
            .setView(dialogView)
            .setPositiveButton(R.string.event_save) { _, _ ->
                saveEvent(dialogView)
            }
            .setNegativeButton(R.string.event_cancel, null)
            .create()

        setupViews(dialogView, dialog)
        dialog.show()
    }

    private fun setupViews(dialogView: View, dialog: AlertDialog) {
        // Title input
        val titleInput = dialogView.findViewById<EditText>(R.id.et_title)
        titleInput?.hint = context.getString(R.string.event_title_hint)

        // Description input
        val descriptionInput = dialogView.findViewById<EditText>(R.id.et_description)
        descriptionInput?.hint = "Description (optional)"

        // Time pickers
        val startTimePicker = dialogView.findViewById<AutoCompleteTextView>(R.id.et_start_time)
        val endTimePicker = dialogView.findViewById<AutoCompleteTextView>(R.id.et_end_time)

        setupTimePicker(startTimePicker, startHour, startMinute)
        setupTimePicker(endTimePicker, endHour, endMinute)

        // All day checkbox
        val allDayCheckbox = dialogView.findViewById<CheckBox>(R.id.cb_all_day)
        allDayCheckbox?.setOnCheckedChangeListener { _, isChecked ->
            isAllDay = isChecked
            startTimePicker?.isEnabled = !isChecked
            endTimePicker?.isEnabled = !isChecked
        }

        // Calendar dropdown
        val calendarDropdown = dialogView.findViewById<AutoCompleteTextView>(R.id.et_calendar)
        val calendarNames = calendars.map { it.name }
        val adapter = ArrayAdapter(context, android.R.layout.select_dialog_item, calendarNames)
        calendarDropdown?.setTextAdapter(adapter)

        // Color picker
        setupColorPicker(dialogView)
    }

    private fun setupTimePicker(
        autoCompleteTextView: AutoCompleteTextView?,
        hour: Int,
        minute: Int
    ) {
        if (autoCompleteTextView == null) return

        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        autoCompleteTextView.setText(timeFormat.format(calendar.time))

        autoCompleteTextView.setOnClickListener {
            TimePickerDialog(
                context,
                { _, selectedHour, selectedMinute ->
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, selectedHour)
                        set(Calendar.MINUTE, selectedMinute)
                    }
                    autoCompleteTextView.setText(timeFormat.format(cal.time))

                    if (autoCompleteTextView == autoCompleteTextView) {
                        startHour = selectedHour
                        startMinute = selectedMinute
                    } else {
                        endHour = selectedHour
                        endMinute = selectedMinute
                    }
                },
                hour,
                minute,
                true
            ).show()
        }
    }

    private fun setupColorPicker(dialogView: View) {
        val colorContainer = dialogView.findViewById<LinearLayout>(R.id.color_picker_container) ?: return

        val colors = listOf(
            R.color.calendar_event_blue to R.string.event_color,
            R.color.calendar_event_green to R.string.event_color,
            R.color.calendar_event_red to R.string.event_color,
            R.color.calendar_event_yellow to R.string.event_color,
            R.color.calendar_event_purple to R.string.event_color,
            R.color.calendar_event_orange to R.string.event_color,
            R.color.calendar_event_pink to R.string.event_color,
            R.color.calendar_event_brown to R.string.event_color
        )

        for ((colorRes, _) in colors) {
            val colorView = View(context).apply {
                layoutParams = LinearLayout.LayoutParams(dpToPx(40), dpToPx(40)).apply {
                    setMargins(4, 4, 4, 4)
                }
                setBackgroundColor(context.getColor(colorRes))
                isClickable = true
                isFocusable = true
                setBackgroundResource(android.R.drawable.list_selector_background)
                setOnClickListener {
                    selectedColor = colorRes
                    // Update selection visual
                    colorContainer.children.forEach { child ->
                        child.background = null
                    }
                    it.background = android.graphics.drawable.ColorDrawable(
                        context.getColor(R.color.md_primary)
                    )
                }
            }
            colorContainer.addView(colorView)
        }
    }

    private fun saveEvent(dialogView: View) {
        val title = dialogView.findViewById<EditText>(R.id.et_title)?.text.toString().trim()
        if (title.isEmpty()) {
            Toast.makeText(context, R.string.msg_error_empty_title, Toast.LENGTH_SHORT).show()
            return
        }

        val description = dialogView.findViewById<EditText>(R.id.et_description)?.text.toString()
        val calendarDropdown = dialogView.findViewById<AutoCompleteTextView>(R.id.et_calendar)
        val selectedCalendarName = calendarDropdown?.text.toString()

        val selectedCalendar = calendars.find { it.name == selectedCalendarName }

        val startTime = if (isAllDay) {
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        } else {
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, startHour)
                set(Calendar.MINUTE, startMinute)
            }.timeInMillis
        }

        val endTime = if (isAllDay) {
            startTime + (24 * 60 * 60 * 1000)
        } else {
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, endHour)
                set(Calendar.MINUTE, endMinute)
            }.timeInMillis
        }

        if (endTime <= startTime && !isAllDay) {
            Toast.makeText(context, R.string.msg_error_time_range, Toast.LENGTH_SHORT).show()
            return
        }

        val event = Event(
            title = title,
            description = description.ifEmpty { null },
            startTime = startTime,
            endTime = endTime,
            isAllDay = isAllDay,
            location = null,
            color = context.getColor(selectedColor),
            syncStatus = SyncStatus.PENDING_CREATE,
            calendarId = selectedCalendar?.id ?: 1
        )

        onEventSaved(event)
    }

    private fun dpToPx(dp: Int): Int {
        val density = context.resources.displayMetrics.density
        return (dp * density).toInt()
    }
}

data class CalendarItem(
    val id: Long,
    val name: String,
    val color: Int
)

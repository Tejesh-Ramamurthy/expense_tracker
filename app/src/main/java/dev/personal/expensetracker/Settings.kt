package dev.personal.expensetracker

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class Settings(context: Context) {
    private val saved = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val monthStartDay = MutableStateFlow(saved.getInt(MONTH_START, 1))

    /** The day of the month that totals start from: one of [MONTH_STARTS]. */
    val monthStart: StateFlow<Int> get() = monthStartDay

    fun setMonthStart(day: Int) {
        require(day in MONTH_STARTS)
        saved.edit { putInt(MONTH_START, day) }
        monthStartDay.value = day
    }

    companion object {
        val MONTH_STARTS = listOf(1, 8)
        private const val MONTH_START = "monthStart"
    }
}

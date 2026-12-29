package com.ag.sampleadsfirstflow.notification.alarm

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

sealed class Schedule(open val hour: Int, open val minute: Int, open val scheduleId: Int) :
    Parcelable {
    companion object {
        const val MONDAY = 1
        const val TUESDAY = 2
        const val WEDNESDAY = 3
        const val THURSDAY = 4
        const val FRIDAY = 5
        const val SATURDAY = 6
        const val SUNDAY = 7
        const val FULL_WEEK = 0
    }

    @Parcelize
    data class Day(
        override val hour: Int,
        override val minute: Int,
        override val scheduleId: Int,
    ) : Schedule(hour, minute, scheduleId)

    @Parcelize
    data class Hour(
        override val hour: Int,
        override val minute: Int,
        override val scheduleId: Int,
    ) : Schedule(hour, minute, scheduleId)

    @Parcelize
    data class Week(
        override val hour: Int,
        override val minute: Int,
        val dayOfWeek: Int,
        override val scheduleId: Int
    ) :
        Schedule(hour, minute, scheduleId)

    @Parcelize
    data class Month(
        override val hour: Int,
        override val minute: Int,
        val dayOfMonth: Int,
        override val scheduleId: Int,
    ) :
        Schedule(hour, minute, scheduleId)
}

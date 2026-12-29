package com.ag.sampleadsfirstflow.notification.model

import com.ag.sampleadsfirstflow.R

data class ReminderModel(
    val title: Int,
    val cta: Int,
    val image: Int,
)
val listReminder = listOf(
    ReminderModel(
        title = R.string.lockscreen_reminder_1_title,
        cta = R.string.lockscreen_reminder_cta_1,
        image = R.drawable.lock_new_1,
    ),
    ReminderModel(
        title = R.string.lockscreen_reminder_2_title,
        cta = R.string.lockscreen_reminder_cta_2,
        image = R.drawable.lock_new_2,
    ),
    ReminderModel(
        title = R.string.lockscreen_reminder_3_title,
        cta = R.string.lockscreen_reminder_cta_3,
        image = R.drawable.lock_new_3,
    ),
    ReminderModel(
        title = R.string.lockscreen_reminder_4_title,
        cta = R.string.lockscreen_reminder_cta_4,
        image = R.drawable.lock_new_4,
    ),
    ReminderModel(
        title = R.string.lockscreen_reminder_5_title,
        cta = R.string.lockscreen_reminder_cta_5,
        image = R.drawable.lock_new_5,
    ),
)


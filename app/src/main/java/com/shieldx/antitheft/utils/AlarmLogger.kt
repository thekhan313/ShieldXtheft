package com.shieldx.antitheft.utils

import android.content.Context
import com.shieldx.antitheft.data.local.AppDatabase
import com.shieldx.antitheft.data.model.AlarmEvent
import com.shieldx.antitheft.data.repository.AlarmRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Call AlarmLogger.log(context, "Motion") from AlarmService
 * to persist every alarm trigger to the Room database.
 */
object AlarmLogger {

    fun log(context: Context, detectionType: String) {
        val repo = AlarmRepository(AppDatabase.getInstance(context).alarmDao())
        val now = Date()
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(now)
        val time = SimpleDateFormat("HH:mm:ss",   Locale.getDefault()).format(now)
        CoroutineScope(Dispatchers.IO).launch {
            repo.insert(AlarmEvent(detectionType = detectionType, date = date, time = time))
        }
    }
}
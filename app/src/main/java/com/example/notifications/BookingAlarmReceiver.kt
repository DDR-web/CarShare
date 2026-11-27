package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class BookingAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        // Immediately chain the next 10-minute Doze-piercing alarm
        BookingScheduler.scheduleNextAlarm(appContext)

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                // Keep well under Android's 10s BroadcastReceiver ANR timeout
                val completed = withTimeoutOrNull(8_000L) {
                    BookingCheckJobService.checkBookings(appContext)
                    true
                }
                if (completed == null) {
                    android.util.Log.w("BookingAlarmReceiver", "Booking check timed out, scheduling network retry")
                    BookingScheduler.scheduleImmediateNetworkRetry(appContext)
                }
            } catch (e: Exception) {
                android.util.Log.e("BookingAlarmReceiver", "Failed checking bookings, scheduling network retry", e)
                BookingScheduler.scheduleImmediateNetworkRetry(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build

object BookingScheduler {
    private const val JOB_ID = 4201
    private const val ALARM_REQ_CODE = 4202
    private const val RETRY_JOB_ID = 4203

    /** 10-minute Doze-piercing alarm interval so notifications arrive well within 1 hour. */
    const val ALARM_INTERVAL_MS = 10 * 60 * 1000L
    private const val JOB_INTERVAL_MS = 15 * 60 * 1000L

    fun schedule(context: Context) {
        schedulePeriodicJob(context)
        scheduleNextAlarm(context)
    }

    private fun schedulePeriodicJob(context: Context) {
        try {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            if (scheduler.getPendingJob(JOB_ID) != null) return
            val info = JobInfo.Builder(JOB_ID, ComponentName(context, BookingCheckJobService::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(JOB_INTERVAL_MS)
                .setPersisted(true)
                .build()
            scheduler.schedule(info)
        } catch (e: Exception) {
            android.util.Log.e("BookingScheduler", "Failed to schedule periodic job", e)
        }
    }

    /**
     * Schedules a one-shot Doze-piercing alarm (`setExactAndAllowWhileIdle` / `setAndAllowWhileIdle`)
     * for [ALARM_INTERVAL_MS] in the future. Called on startup, on boot, and chained every time
     * [BookingAlarmReceiver] fires so Android Doze mode cannot defer checks for 24 hours.
     */
    fun scheduleNextAlarm(context: Context) {
        try {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, BookingAlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                ALARM_REQ_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = System.currentTimeMillis() + ALARM_INTERVAL_MS
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("BookingScheduler", "Failed to schedule next alarm", e)
        }
    }

    /**
     * Schedules a one-shot network-constrained job that runs as soon as connectivity is available
     * (within 15s - 3min) if an alarm fired while the radio was asleep.
     */
    fun scheduleImmediateNetworkRetry(context: Context) {
        try {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            val builder = JobInfo.Builder(RETRY_JOB_ID, ComponentName(context, BookingCheckJobService::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setMinimumLatency(15_000L)
                .setOverrideDeadline(3 * 60 * 1000L)
            scheduler.schedule(builder.build())
        } catch (e: Exception) {
            android.util.Log.e("BookingScheduler", "Failed to schedule immediate network retry", e)
        }
    }
}

package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Makes sure the periodic booking check is scheduled again after a reboot or app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            BookingScheduler.schedule(context)
            BookingScheduler.scheduleImmediateNetworkRetry(context)
        }
    }
}

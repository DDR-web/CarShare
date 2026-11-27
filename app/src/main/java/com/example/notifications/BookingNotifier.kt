package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.Prenotazione
import com.example.ui.i18n.AppStrings

object BookingNotifier {
    const val CHANNEL_ID = "new_bookings"

    fun ensureChannel(context: Context, strings: AppStrings) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            strings.notificationChannelName,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            enableVibration(true)
            setShowBadge(true)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun notifyNewBooking(context: Context, booking: Prenotazione, strings: AppStrings): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return false

        return try {
            ensureChannel(context, strings)

            val openApp = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val text = strings.newBookingText(
                booking.conducente.trim(),
                booking.data.trim(),
                booking.oraInizio.trim(),
                booking.oraFine.trim()
            )
            android.util.Log.d("BookingNotifier", "notifyNewBooking: id=${booking.id}, text=$text")
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_car)
                .setContentTitle(strings.newBookingTitle)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_EVENT)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build()

            NotificationManagerCompat.from(context).notify(booking.id.hashCode(), notification)
            true
        } catch (e: Exception) {
            android.util.Log.e("BookingNotifier", "Failed posting notification", e)
            false
        }
    }
}

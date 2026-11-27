package com.example.notifications

import com.example.data.Prenotazione
import com.example.ui.CarShareViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingNotificationWorkflowTest {
    private fun b(id: String, who: String, date: String, start: String, end: String) =
        Prenotazione(id, date, start, end, who)

    @Test
    fun subsequentSyncEmitsNotificationsForNewDriverBooking() {
        val initialIds = setOf("b1")
        val currentDeviceUser = "Sarah"
        val incoming = listOf(
            b("b1", "Sarah", "29/10/2026", "08:00", "10:00"),
            b("b2", "Tom", "29/10/2026", "11:00", "14:00")
        )

        val toNotify = BookingNotificationLogic.newBookingsToNotify(incoming, initialIds, currentDeviceUser)
        assertEquals(1, toNotify.size)
        assertEquals("b2", toNotify[0].id)
        assertEquals("Tom", toNotify[0].conducente)
    }

    @Test
    fun selfBookingNeverEmitsNotification() {
        val initialIds = setOf("b1")
        val currentDeviceUser = "Sarah"
        val incoming = listOf(
            b("b1", "Sarah", "29/10/2026", "08:00", "10:00"),
            b("b2", "Sarah", "29/10/2026", "15:00", "17:00")
        )

        val toNotify = BookingNotificationLogic.newBookingsToNotify(incoming, initialIds, currentDeviceUser)
        assertTrue(toNotify.isEmpty())
    }

    @Test
    fun freshSyncDoesNotEmitNotificationsWhenNotSeeded() {
        var isSeeded = false
        var knownIds = emptySet<String>()
        val currentDeviceUser = "Sarah"

        val initialIncoming = listOf(
            b("b1", "Tom", "29/10/2026", "08:00", "10:00")
        )

        val notificationsSent = mutableListOf<Prenotazione>()
        if (isSeeded) {
            notificationsSent.addAll(BookingNotificationLogic.newBookingsToNotify(initialIncoming, knownIds, currentDeviceUser))
        }
        isSeeded = true
        knownIds = initialIncoming.map { it.id }.toSet()

        assertTrue(notificationsSent.isEmpty())

        val nextIncoming = listOf(
            b("b1", "Tom", "29/10/2026", "08:00", "10:00"),
            b("b2", "Tom", "29/10/2026", "11:00", "14:00")
        )
        if (isSeeded) {
            notificationsSent.addAll(BookingNotificationLogic.newBookingsToNotify(nextIncoming, knownIds, currentDeviceUser))
        }
        assertEquals(1, notificationsSent.size)
        assertEquals("b2", notificationsSent[0].id)
    }

    @Test
    fun carShareViewModelHasProcessBookingsAndNotify() {
        val method = CarShareViewModel::class.java.declaredMethods.find {
            it.name == "processBookingsAndNotify"
        }
        assertNotNull("processBookingsAndNotify method must exist on CarShareViewModel", method)
    }

    @Test
    fun carShareViewModelHasPollingLifecycleMethods() {
        val startMethod = CarShareViewModel::class.java.declaredMethods.find {
            it.name == "startPolling"
        }
        assertNotNull("startPolling method must exist on CarShareViewModel", startMethod)

        val stopMethod = CarShareViewModel::class.java.declaredMethods.find {
            it.name == "stopPolling"
        }
        assertNotNull("stopPolling method must exist on CarShareViewModel", stopMethod)

        val foregroundMethod = CarShareViewModel::class.java.declaredMethods.find {
            it.name == "setInForeground" && it.parameterTypes.contentEquals(arrayOf(Boolean::class.javaPrimitiveType))
        }
        assertNotNull("setInForeground(Boolean) method must exist on CarShareViewModel", foregroundMethod)
    }

    @Test
    fun bookingSchedulerHasScheduleMethod() {
        val method = BookingScheduler::class.java.declaredMethods.find {
            it.name == "schedule" && it.parameterTypes.contentEquals(arrayOf(android.content.Context::class.java))
        }
        assertNotNull("schedule(Context) must exist on BookingScheduler", method)
    }

    @Test
    fun bookingAlarmReceiverExistsAndExtendsBroadcastReceiver() {
        assertTrue(
            "BookingAlarmReceiver must extend BroadcastReceiver",
            android.content.BroadcastReceiver::class.java.isAssignableFrom(BookingAlarmReceiver::class.java)
        )
    }

    @Test
    fun bookingSchedulerUsesSubHourDozePiercingIntervalAndChaining() {
        assertTrue(
            "Alarm interval must be <= 10 minutes (well under 1 hour)",
            BookingScheduler.ALARM_INTERVAL_MS <= 10 * 60 * 1000L
        )
        val nextAlarmMethod = BookingScheduler::class.java.declaredMethods.find {
            it.name == "scheduleNextAlarm" && it.parameterTypes.contentEquals(arrayOf(android.content.Context::class.java))
        }
        assertNotNull("scheduleNextAlarm(Context) must exist on BookingScheduler", nextAlarmMethod)

        val retryJobMethod = BookingScheduler::class.java.declaredMethods.find {
            it.name == "scheduleImmediateNetworkRetry" && it.parameterTypes.contentEquals(arrayOf(android.content.Context::class.java))
        }
        assertNotNull("scheduleImmediateNetworkRetry(Context) must exist on BookingScheduler", retryJobMethod)
    }

    @Test
    fun mergeKnownIdsRetainsPreviousIdsAndAddsDeliveredOnes() {
        val previous = setOf("b1", "b2")
        val allCurrent = listOf(
            b("b1", "Sarah", "08/11/2026", "08:00", "10:00"),
            b("b2", "Tom", "08/11/2026", "10:00", "12:00"),
            b("b3", "Sarah", "08/11/2026", "12:00", "14:00"), // self booking
            b("b4", "Tom", "08/11/2026", "14:00", "16:00")    // other user booking
        )
        // Suppose b4 could not be delivered yet (e.g. notification permission temporarily missing):
        // b3 (self) is marked known, b1/b2 remain known, b4 stays un-marked so it retries!
        val updated = BookingNotificationLogic.computeUpdatedKnownIds(
            previousKnownIds = previous,
            allBookings = allCurrent,
            currentDeviceUser = "Sarah",
            deliveredBookingIds = emptySet()
        )
        assertTrue("b1" in updated)
        assertTrue("b2" in updated)
        assertTrue("b3" in updated)
        assertTrue("b4" !in updated)

        // Once b4 is delivered, it is added to knownIds:
        val afterDelivery = BookingNotificationLogic.computeUpdatedKnownIds(
            previousKnownIds = updated,
            allBookings = allCurrent,
            currentDeviceUser = "Sarah",
            deliveredBookingIds = setOf("b4")
        )
        assertTrue("b4" in afterDelivery)
    }
}

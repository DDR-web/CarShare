package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DateLineScrollerTest {

    @Test
    fun testDateToIndexAndBack() {
        val baseDate = LocalDate.of(2026, 10, 28)
        val target = LocalDate.of(2026, 11, 5)

        val index = DateLineScrollerHelper.indexForDate(target, baseDate)
        val resolvedDate = DateLineScrollerHelper.dateForIndex(index, baseDate)

        assertEquals(target, resolvedDate)
    }

    @Test
    fun testPastDateToIndexAndBack() {
        val baseDate = LocalDate.of(2026, 10, 28)
        val target = LocalDate.of(2026, 10, 15)

        val index = DateLineScrollerHelper.indexForDate(target, baseDate)
        val resolvedDate = DateLineScrollerHelper.dateForIndex(index, baseDate)

        assertEquals(target, resolvedDate)
    }

    @Test
    fun testFindCenterItemIndexAccountsForContentPaddingAndDoesNotSelectTwoDaysLater() {
        // Viewport width = 340px, itemWidth = 50px, spacing = 6px (footprint = 56px).
        // sidePadding = (340 - 50) / 2 = 145px.
        // In LazyListLayoutInfo with horizontal contentPadding = 145px:
        // viewportStartOffset = -145, viewportEndOffset = 340 - 145 = 195.
        // The item scrolled to index 365 via animateScrollToItem(365) has offset = 0, size = 50.
        // Item 367 (two days later) has offset = 112, size = 50 (center = 137, close to 340/2 = 170!).
        val items = listOf(
            DateLineScrollerHelper.ItemBounds(index = 363, offset = -112, size = 50),
            DateLineScrollerHelper.ItemBounds(index = 364, offset = -56, size = 50),
            DateLineScrollerHelper.ItemBounds(index = 365, offset = 0, size = 50),
            DateLineScrollerHelper.ItemBounds(index = 366, offset = 56, size = 50),
            DateLineScrollerHelper.ItemBounds(index = 367, offset = 112, size = 50)
        )

        val centerIndex = DateLineScrollerHelper.findCenterItemIndex(
            viewportStartOffset = -145,
            viewportEndOffset = 195,
            items = items
        )

        assertEquals(365, centerIndex)
    }

    @Test
    fun testScrollingAcrossTodayDoesNotSkipCurrentDay() {
        val today = LocalDate.of(2026, 11, 9)
        val yesterday = today.minusDays(1)
        val tomorrow = today.plusDays(1)

        // User scrolled to yesterday, and now scrolls onto today:
        // With updated selectedDate = yesterday, scrolling onto today MUST emit today!
        assertTrue(
            DateLineScrollerHelper.shouldEmitScrolledDate(
                dateAtCenter = today,
                currentSelectedDate = yesterday,
                isProgrammaticScroll = false,
                isScrollInProgress = true
            )
        )

        // User scrolled to tomorrow, and now scrolls back onto today:
        assertTrue(
            DateLineScrollerHelper.shouldEmitScrolledDate(
                dateAtCenter = today,
                currentSelectedDate = tomorrow,
                isProgrammaticScroll = false,
                isScrollInProgress = true
            )
        )

        // Should NOT emit during programmatic scroll
        assertFalse(
            DateLineScrollerHelper.shouldEmitScrolledDate(
                dateAtCenter = today,
                currentSelectedDate = tomorrow,
                isProgrammaticScroll = true,
                isScrollInProgress = true
            )
        )
    }

    @Test
    fun testSingleDoubleAndTripleClickBehavior() {
        val detector = DateLineScrollerHelper.MultiTapDetector(multiTapWindowMs = 350L)
        val today = LocalDate.of(2026, 11, 9)
        val clickedDay = LocalDate.of(2026, 11, 14)
        val otherDay = LocalDate.of(2026, 11, 16)

        // 1st click -> selects the clicked day immediately
        val first = detector.onTap(clickedDate = clickedDay, today = today, nowMs = 1000L)
        assertEquals(DateLineScrollerHelper.TapAction.SelectDate(clickedDay), first)

        // 2nd click within window (double click) -> does nothing!
        val second = detector.onTap(clickedDate = otherDay, today = today, nowMs = 1180L)
        assertEquals(DateLineScrollerHelper.TapAction.IgnoreDoubleTap, second)

        // 3rd click within window (triple click) -> jumps to today!
        val third = detector.onTap(clickedDate = otherDay, today = today, nowMs = 1350L)
        assertEquals(DateLineScrollerHelper.TapAction.SelectToday(today), third)

        // Subsequent single click after window -> selects the newly clicked day
        val nextSingle = detector.onTap(clickedDate = otherDay, today = today, nowMs = 2000L)
        assertEquals(DateLineScrollerHelper.TapAction.SelectDate(otherDay), nextSingle)
    }
}

package com.example.ui.components

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

object DateLineScrollerHelper {
    const val HALF_RANGE = 365L
    val TOTAL_DAYS = (HALF_RANGE * 2 + 1).toInt()

    data class ItemBounds(
        val index: Int,
        val offset: Int,
        val size: Int
    )

    sealed class TapAction {
        data class SelectDate(val date: LocalDate) : TapAction()
        data object IgnoreDoubleTap : TapAction()
        data class SelectToday(val today: LocalDate) : TapAction()
    }

    class MultiTapDetector(private val multiTapWindowMs: Long = 350L) {
        private var tapCount = 0
        private var lastTapTimeMs = -1_000_000L

        fun onTap(clickedDate: LocalDate, today: LocalDate, nowMs: Long): TapAction {
            if (nowMs - lastTapTimeMs <= multiTapWindowMs) {
                tapCount += 1
            } else {
                tapCount = 1
            }
            lastTapTimeMs = nowMs

            return when {
                tapCount == 1 -> TapAction.SelectDate(clickedDate)
                tapCount == 2 -> TapAction.IgnoreDoubleTap
                else -> {
                    tapCount = 0
                    TapAction.SelectToday(today)
                }
            }
        }
    }

    fun indexForDate(date: LocalDate, baseDate: LocalDate): Int {
        val days = ChronoUnit.DAYS.between(baseDate, date)
        return (days + HALF_RANGE).toInt().coerceIn(0, TOTAL_DAYS - 1)
    }

    fun dateForIndex(index: Int, baseDate: LocalDate): LocalDate {
        val offset = index.toLong() - HALF_RANGE
        return baseDate.plusDays(offset)
    }

    /**
     * Finds the item closest to the visual center of the viewport in content-padded coordinates.
     * In Compose LazyListLayoutInfo, [item.offset] is relative to the content start (after contentPadding),
     * while [viewportStartOffset] is `-beforeContentPadding` and [viewportEndOffset] is
     * `viewportWidth - afterContentPadding`. Thus `(viewportStartOffset + viewportEndOffset) / 2`
     * is the exact visual center in the same coordinate space as `item.offset + item.size / 2`.
     */
    fun findCenterItemIndex(
        viewportStartOffset: Int,
        viewportEndOffset: Int,
        items: List<ItemBounds>
    ): Int? {
        if (items.isEmpty()) return null
        val viewportCenter = (viewportStartOffset + viewportEndOffset) / 2
        return items.minByOrNull { item ->
            val itemCenter = item.offset + item.size / 2
            kotlin.math.abs(itemCenter - viewportCenter)
        }?.index
    }

    fun shouldEmitScrolledDate(
        dateAtCenter: LocalDate,
        currentSelectedDate: LocalDate,
        isProgrammaticScroll: Boolean,
        isScrollInProgress: Boolean
    ): Boolean {
        return !isProgrammaticScroll && isScrollInProgress && dateAtCenter != currentSelectedDate
    }
}

val WeekStripItemWidth = 50.dp
val WeekStripDayItemHeight = 56.dp

@Composable
fun WeekStripView(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    locale: Locale = Locale.getDefault()
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Always keep an up-to-date reference to selectedDate for long-lived effects so LocalDate.now() is never skipped
    val currentSelectedDate by rememberUpdatedState(selectedDate)

    // Stable anchor date for continuous indexing
    val baseAnchor = remember { LocalDate.now() }
    val selectedIndex = remember(selectedDate) {
        DateLineScrollerHelper.indexForDate(selectedDate, baseAnchor)
    }

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val itemWidth = WeekStripItemWidth
    val itemSpacing = 6.dp

    var programmaticScrollCount by remember { mutableIntStateOf(0) }
    val multiTapDetector = remember { DateLineScrollerHelper.MultiTapDetector() }

    fun scrollToIndexProgrammatically(targetIndex: Int) {
        coroutineScope.launch {
            programmaticScrollCount++
            try {
                listState.animateScrollToItem(targetIndex)
            } finally {
                programmaticScrollCount--
            }
        }
    }

    // Synchronize scroll when selectedDate is changed externally (e.g. week arrows)
    LaunchedEffect(selectedIndex) {
        if (!listState.isScrollInProgress && programmaticScrollCount == 0) {
            val layoutInfo = listState.layoutInfo
            val centerIndex = DateLineScrollerHelper.findCenterItemIndex(
                viewportStartOffset = layoutInfo.viewportStartOffset,
                viewportEndOffset = layoutInfo.viewportEndOffset,
                items = layoutInfo.visibleItemsInfo.map {
                    DateLineScrollerHelper.ItemBounds(it.index, it.offset, it.size)
                }
            )
            if (centerIndex == null || centerIndex != selectedIndex) {
                programmaticScrollCount++
                try {
                    listState.animateScrollToItem(selectedIndex)
                } finally {
                    programmaticScrollCount--
                }
            }
        }
    }

    // Monitor centered item as list scrolls with finger
    LaunchedEffect(listState) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val centerIdx = DateLineScrollerHelper.findCenterItemIndex(
                viewportStartOffset = layoutInfo.viewportStartOffset,
                viewportEndOffset = layoutInfo.viewportEndOffset,
                items = layoutInfo.visibleItemsInfo.map {
                    DateLineScrollerHelper.ItemBounds(it.index, it.offset, it.size)
                }
            )
            centerIdx to listState.isScrollInProgress
        }
            .distinctUntilChanged()
            .collect { (centerIndex, inProgress) ->
                if (centerIndex != null && centerIndex in 0 until DateLineScrollerHelper.TOTAL_DAYS) {
                    val dateAtCenter = DateLineScrollerHelper.dateForIndex(centerIndex, baseAnchor)
                    if (DateLineScrollerHelper.shouldEmitScrolledDate(
                            dateAtCenter = dateAtCenter,
                            currentSelectedDate = currentSelectedDate,
                            isProgrammaticScroll = programmaticScrollCount > 0,
                            isScrollInProgress = inProgress
                        )
                    ) {
                        VibrationHelper.tick(context)
                        onDateSelected(dateAtCenter)
                    }
                }
            }
    }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        // Month Header with arrows
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 0.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable {
                        VibrationHelper.click(context)
                        val prev = selectedDate.minusDays(7)
                        onDateSelected(prev)
                        scrollToIndexProgrammatically(DateLineScrollerHelper.indexForDate(prev, baseAnchor))
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous Week",
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Text(
                text = "${selectedDate.month.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.uppercase(locale) }} ${selectedDate.year}",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary
            )

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable {
                        VibrationHelper.click(context)
                        val next = selectedDate.plusDays(7)
                        onDateSelected(next)
                        scrollToIndexProgrammatically(DateLineScrollerHelper.indexForDate(next, baseAnchor))
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next Week",
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Continuous 1:1 Horizontal Date Line with Centered Date
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val sidePadding = remember(maxWidth) {
                ((maxWidth - itemWidth) / 2).coerceAtLeast(0.dp)
            }

            LazyRow(
                state = listState,
                flingBehavior = flingBehavior,
                contentPadding = PaddingValues(horizontal = sidePadding),
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(DateLineScrollerHelper.TOTAL_DAYS) { index ->
                    val day = remember(index) { DateLineScrollerHelper.dateForIndex(index, baseAnchor) }
                    val isSelected = day == selectedDate
                    val isToday = day == LocalDate.now()

                    val dayName = remember(day, locale) {
                        day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                            .take(3)
                            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
                    }

                    val shape = RoundedCornerShape(16.dp)
                    val bg = when {
                        isSelected -> if (tokens.isDark) tokens.primaryAccent else Color(0xFFD4E2ED)
                        else -> Color.Transparent
                    }
                    val fg = when {
                        isSelected -> if (tokens.isDark) Color.Black else Color(0xFF1E293B)
                        else -> tokens.textSecondary
                    }

                    Box(
                        modifier = Modifier
                            .width(itemWidth)
                            .height(WeekStripDayItemHeight)
                            .then(
                                if (isSelected) Modifier.shadow(4.dp, shape, spotColor = Color.Black.copy(alpha = 0.2f))
                                else Modifier
                            )
                            .clip(shape)
                            .background(bg)
                            .border(
                                width = if (isToday && !isSelected) 1.dp else 0.dp,
                                color = if (isToday && !isSelected) tokens.primaryAccent.copy(alpha = 0.5f) else Color.Transparent,
                                shape = shape
                            )
                            .clickable {
                                val nowMs = SystemClock.uptimeMillis()
                                when (val action = multiTapDetector.onTap(day, LocalDate.now(), nowMs)) {
                                    is DateLineScrollerHelper.TapAction.SelectDate -> {
                                        VibrationHelper.click(context)
                                        onDateSelected(action.date)
                                        scrollToIndexProgrammatically(
                                            DateLineScrollerHelper.indexForDate(action.date, baseAnchor)
                                        )
                                    }
                                    is DateLineScrollerHelper.TapAction.IgnoreDoubleTap -> {
                                        // Double click intentionally does nothing
                                    }
                                    is DateLineScrollerHelper.TapAction.SelectToday -> {
                                        VibrationHelper.confirm(context)
                                        onDateSelected(action.today)
                                        scrollToIndexProgrammatically(
                                            DateLineScrollerHelper.indexForDate(action.today, baseAnchor)
                                        )
                                    }
                                }
                            }
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = dayName,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = fg
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = day.dayOfMonth.toString(),
                                fontSize = 16.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) fg else tokens.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

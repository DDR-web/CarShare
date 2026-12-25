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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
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
    val currentSelectedDate by rememberUpdatedState(selectedDate)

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

    Column(modifier = modifier.fillMaxWidth()) {
        // Refined month bar with subtle bordered arrow buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.subtleSurface)
                    .border(1.dp, tokens.surfaceBorder, RoundedCornerShape(10.dp))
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
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = "${selectedDate.month.getDisplayName(JavaTextStyle.FULL, locale).replaceFirstChar { it.uppercase(locale) }} ${selectedDate.year}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp,
                color = tokens.textPrimary
            )

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.subtleSurface)
                    .border(1.dp, tokens.surfaceBorder, RoundedCornerShape(10.dp))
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
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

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
                        day.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, locale)
                            .take(3)
                            .uppercase(locale)
                    }

                    val shape = RoundedCornerShape(14.dp)
                    val bg = if (isSelected) tokens.primaryAccent else tokens.subtleSurface.copy(alpha = 0.55f)
                    val fgPrimary = if (isSelected) tokens.onPrimaryAccent else tokens.textPrimary
                    val fgSecondary = if (isSelected) tokens.onPrimaryAccent.copy(alpha = 0.85f) else tokens.textSecondary

                    Box(
                        modifier = Modifier
                            .width(itemWidth)
                            .height(WeekStripDayItemHeight)
                            .clip(shape)
                            .background(bg)
                            .border(
                                width = 1.dp,
                                color = when {
                                    isSelected -> tokens.primaryAccent
                                    isToday -> tokens.primaryAccent.copy(alpha = 0.55f)
                                    else -> Color.Transparent
                                },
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
                                    is DateLineScrollerHelper.TapAction.IgnoreDoubleTap -> {}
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
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = fgSecondary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = day.dayOfMonth.toString(),
                                style = TextStyle(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = fgPrimary,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            if (isToday) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) tokens.onPrimaryAccent else tokens.primaryAccent)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

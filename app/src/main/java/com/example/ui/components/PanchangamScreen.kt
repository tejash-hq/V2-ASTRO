package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.AppLanguage
import com.example.astro.ChandrashtamaInfo
import com.example.astro.DailyTimingCategory
import com.example.astro.DailyTimingSlot
import com.example.astro.HoraSlot
import com.example.astro.PanchangamLimbEntry
import com.example.astro.PanchangamSnapshot
import com.example.ui.BilingualStrings.caps
import com.example.ui.BilingualStrings.capsIfEn
import com.example.ui.BilingualStrings.t
import com.example.ui.PanchangamUiState
import com.example.ui.theme.LocalJyotishColors
import com.example.ui.theme.grahaPillPalette
import java.util.Calendar
import java.util.TimeZone

/**
 * Card 1: Date & City Controls + Tamil Solar Month & Day + Gregorian Header.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PanchangamDateAndCityCard(
    state: PanchangamUiState,
    lang: AppLanguage,
    onStepDay: (Int) -> Unit,
    onToday: () -> Unit,
    onPickDate: (Int, Int, Int) -> Unit,
    onOpenCityPicker: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val snap = state.snapshot
    var showDatePicker by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panchangam_date_city_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Navigation (< PREV | TODAY | NEXT >) + Calendar Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onStepDay(-1) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.border),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("panchangam_prev_day_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = t(lang, "Previous day", "முந்தைய நாள்"),
                        tint = colors.accentGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = caps(lang, "Prev", "முன்"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onToday,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.accentGold.copy(alpha = 0.65f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("panchangam_today_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Today,
                        contentDescription = null,
                        tint = colors.accentGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = caps(lang, "Today", "இன்று"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentGold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = { onStepDay(1) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.border),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("panchangam_next_day_btn")
                ) {
                    Text(
                        text = caps(lang, "Next", "அடு"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = t(lang, "Next day", "அடுத்த நாள்"),
                        tint = colors.accentGold,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(Modifier.weight(1f))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.elevated,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showDatePicker = true }
                        .testTag("panchangam_pick_date_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = t(lang, "Pick date", "தேதி தேர்வு"),
                            tint = colors.accentGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = caps(lang, "Date", "தேதி"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            // City Selector Pill
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.elevated,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenCityPicker)
                    .testTag("panchangam_city_picker_btn")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = t(lang, "Select location", "இடம் தேர்வு"),
                            tint = colors.accentGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = state.cityName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.card,
                        border = BorderStroke(0.8.dp, colors.border)
                    ) {
                        Text(
                            text = state.utcOffsetDisplayText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Solar Date + Gregorian Date + Weekday Hero Strip
            if (snap != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.accentGold.copy(alpha = if (colors.isDark) 0.12f else 0.08f),
                    border = BorderStroke(1.dp, colors.accentGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = capsIfEn(lang, snap.tamilSolarDate.formatted(lang)),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.accentGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (state.isComputing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.accentGold
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.card,
                                    border = BorderStroke(0.8.dp, colors.border)
                                ) {
                                    Text(
                                        text = "${snap.weekday(lang)} • ${snap.weekdayLord.displayName(lang)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = snap.gregorianDateText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "${t(lang, "Sunrise", "சூரிய உதயம்")} ${snap.sunriseText}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "${t(lang, "Sunset", "சூரிய அஸ்தமனம்")} ${snap.sunsetText}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initUtcMs = remember(state.selectedDate) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(state.selectedDate.year, state.selectedDate.month - 1, state.selectedDate.day, 12, 0, 0)
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initUtcMs)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { ms ->
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = ms
                            }
                            onPickDate(
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH) + 1,
                                cal.get(Calendar.DAY_OF_MONTH)
                            )
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(caps(lang, "OK", "சரி"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(caps(lang, "Cancel", "ரத்து"), fontWeight = FontWeight.Bold)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

/**
 * Card 2: Live Running Planetary Hora Banner + Collapsible 24-Hour Day/Night Schedule.
 */
@Composable
fun PanchangamLiveHoraBannerCard(
    snapshot: PanchangamSnapshot,
    isExpanded: Boolean,
    lang: AppLanguage,
    onToggleExpanded: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val activeIdx = snapshot.activeHoraIndex
    val activeSlot = activeIdx?.let { snapshot.horas.getOrNull(it) } ?: snapshot.horas.firstOrNull()

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panchangam_hora_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = colors.accentGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = caps(lang, "Planetary Hora", "கிரக ஓரை"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.elevated,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleExpanded)
                        .testTag("panchangam_hora_expand_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isExpanded) {
                                caps(lang, "Hide 24H", "24 ஓரை மறை")
                            } else {
                                caps(lang, "24H Schedule", "24 ஓரை அட்டவணை")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentGold
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = colors.accentGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Highlighted Running Hora Banner (or Day's 1st Hora when viewing non-today date)
            if (activeSlot != null) {
                val (pillBg, pillFg, pillBorder) = grahaPillPalette(activeSlot.lord, colors.isDark)
                val natureCol = Color(activeSlot.natureColorHex)
                val isLiveNow = activeIdx != null

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.elevated,
                    border = BorderStroke(1.2.dp, if (isLiveNow) colors.accentGold else colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = pillBg,
                                    border = BorderStroke(1.dp, pillBorder)
                                ) {
                                    Text(
                                        text = activeSlot.lord.shortLabel(lang),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = pillFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (isLiveNow) {
                                            "${caps(lang, "Now Running", "தற்போதைய ஓரை")}: ${activeSlot.lord.displayName(lang)} ${t(lang, "Hora", "ஓரை")}"
                                        } else {
                                            "${caps(lang, "Sunrise Hora", "உதய ஓரை")}: ${activeSlot.lord.displayName(lang)} ${t(lang, "Hora", "ஓரை")}"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = activeSlot.timeRangeText,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textSecondary
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = natureCol.copy(alpha = 0.16f),
                                border = BorderStroke(0.8.dp, natureCol.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = activeSlot.nature(lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = natureCol,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (isLiveNow) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                LinearProgressIndicator(
                                    progress = { snapshot.activeHoraProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = colors.accentGold,
                                    trackColor = colors.border
                                )
                                Text(
                                    text = "${(snapshot.activeHoraProgress * 100f).toInt()}% ${t(lang, "elapsed • Hora #${activeSlot.index}/24", "கடந்தது • ஓரை #${activeSlot.index}/24")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Collapsible 24-Row Day/Night Schedule
            if (isExpanded) {
                HorizontalDivider(color = colors.border, thickness = 1.dp)

                // Day Horas (1..12)
                HoraSectionHeader(
                    isDay = true,
                    title = caps(lang, "Day Horas (Sunrise → Sunset)", "பகல் ஓரைகள் (உதயம் → அஸ்தமனம்)"),
                    lang = lang
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    snapshot.horas.take(12).forEachIndexed { idx, slot ->
                        HoraScheduleRow(
                            slot = slot,
                            isActive = activeIdx == idx,
                            lang = lang
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Night Horas (13..24)
                HoraSectionHeader(
                    isDay = false,
                    title = caps(lang, "Night Horas (Sunset → Next Sunrise)", "இரவு ஓரைகள் (அஸ்தமனம் → அடுத்த உதயம்)"),
                    lang = lang
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    snapshot.horas.drop(12).forEachIndexed { offset, slot ->
                        val globalIdx = 12 + offset
                        HoraScheduleRow(
                            slot = slot,
                            isActive = activeIdx == globalIdx,
                            lang = lang
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HoraSectionHeader(isDay: Boolean, title: String, lang: AppLanguage) {
    val colors = LocalJyotishColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Icon(
            imageVector = if (isDay) Icons.Default.WbSunny else Icons.Default.NightsStay,
            contentDescription = null,
            tint = if (isDay) colors.accentGold else colors.accentIndigo,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun HoraScheduleRow(
    slot: HoraSlot,
    isActive: Boolean,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current
    val (pillBg, pillFg, pillBorder) = grahaPillPalette(slot.lord, colors.isDark)
    val natureCol = Color(slot.natureColorHex)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isActive) colors.accentGold.copy(alpha = if (colors.isDark) 0.16f else 0.11f)
                else colors.elevated
            )
            .border(
                width = if (isActive) 1.2.dp else 0.6.dp,
                color = if (isActive) colors.accentGold else colors.border,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "#${slot.index}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary,
                modifier = Modifier.width(24.dp)
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = pillBg,
                border = BorderStroke(0.8.dp, pillBorder)
            ) {
                Text(
                    text = slot.lord.shortLabel(lang),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = pillFg,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Column {
                Text(
                    text = slot.lord.displayName(lang),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = slot.timeRangeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }
        }

        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(natureCol)
        )
    }
}

/**
 * Card 3: The 5 Panchangam Limbs (Tithi + Special Vratam Tags, Vara, Nakshatra, Yoga, Karana).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PanchangamFiveLimbsCard(
    snapshot: PanchangamSnapshot,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panchangam_five_limbs_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = colors.accentGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = caps(lang, "Five Panchangam Limbs", "பஞ்சாங்கத்தின் ஐந்து அங்கங்கள்"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
            }

            // Special Vratam Tags (Amavasai / Pournami / Ekadashi / Pradosham / Sankatahara Chaturthi)
            if (snapshot.vratamTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    snapshot.vratamTags.forEach { tag ->
                        val col = Color(tag.colorHex)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = col.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, col.copy(alpha = 0.65f)),
                            modifier = Modifier.testTag("vratam_tag_${tag.id}")
                        ) {
                            Text(
                                text = tag.label(lang),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = col,
                                letterSpacing = if (lang == AppLanguage.EN) 0.7.sp else 0.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 1. Tithi
            LimbRow(
                limbLabel = caps(lang, "Tithi", "திதி"),
                entry = snapshot.tithi,
                lang = lang
            )
            // 2. Vara (Weekday)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.elevated)
                    .border(0.8.dp, colors.border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = caps(lang, "Vara (Weekday)", "வாரம் (கிழமை)"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.accentGold
                    )
                    Text(
                        text = snapshot.weekday(lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary
                    )
                }
                Text(
                    text = "${t(lang, "Lord", "அதிபதி")}: ${snapshot.weekdayLord.displayName(lang)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textSecondary
                )
            }
            // 3. Nakshatra
            LimbRow(
                limbLabel = caps(lang, "Nakshatra", "நட்சத்திரம்"),
                entry = snapshot.nakshatra,
                lang = lang
            )
            // 4. Yoga
            LimbRow(
                limbLabel = caps(lang, "Yoga", "யோகம்"),
                entry = snapshot.yoga,
                lang = lang
            )
            // 5. Karana
            LimbRow(
                limbLabel = caps(lang, "Karana", "கரணம்"),
                entry = snapshot.karana,
                lang = lang
            )
        }
    }
}

@Composable
private fun LimbRow(
    limbLabel: String,
    entry: PanchangamLimbEntry,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.elevated)
            .border(0.8.dp, colors.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = limbLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = colors.accentGold
            )
            Text(
                text = "${t(lang, "Until", "வரை")} ${entry.endsAtTimeText}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = entry.name(lang),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.subLabel(lang),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.textSecondary
            )
        }
        entry.nextName(lang)?.let { nextName ->
            Text(
                text = "${t(lang, "Next", "அடுத்து")}: $nextName",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
    }
}

/**
 * Card 4: Daily Timings (Sunrise/Sunset, Nalla Neram AM/PM, Gowri Nalla Neram AM/PM, Rahu/Yama/Kuligai).
 */
@Composable
fun PanchangamDailyTimingsCard(
    snapshot: PanchangamSnapshot,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panchangam_daily_timings_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = colors.accentGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = caps(lang, "Daily Timings", "தினசரி நேரங்கள்"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
            }

            // Sunrise & Sunset Side-by-Side Hero Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SunHorizonPill(
                    icon = Icons.Default.WbSunny,
                    label = caps(lang, "Sunrise", "சூரிய உதயம்"),
                    timeText = snapshot.sunriseText,
                    tint = colors.accentGold,
                    modifier = Modifier.weight(1f)
                )
                SunHorizonPill(
                    icon = Icons.Default.WbTwilight,
                    label = caps(lang, "Sunset", "சூரிய அஸ்தமனம்"),
                    timeText = snapshot.sunsetText,
                    tint = Color(0xFF06B6D4),
                    modifier = Modifier.weight(1f)
                )
            }

            // Responsive 1-col (narrow phone) / 2-col (wide phone / tablet) timing slots
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoCol = maxWidth >= 460.dp
                if (twoCol) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        snapshot.dailyTimings.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TimingSlotTile(pair[0], lang, Modifier.weight(1f))
                                if (pair.size > 1) {
                                    TimingSlotTile(pair[1], lang, Modifier.weight(1f))
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        snapshot.dailyTimings.forEach { slot ->
                            TimingSlotTile(slot, lang, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SunHorizonPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    timeText: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.elevated)
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = timeText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TimingSlotTile(
    slot: DailyTimingSlot,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    val accent = when (slot.category) {
        DailyTimingCategory.AUSPICIOUS -> Color(0xFF10B981)
        DailyTimingCategory.NEUTRAL_REPEAT -> Color(0xFFF59E0B)
        DailyTimingCategory.INAUSPICIOUS -> Color(0xFFEF4444)
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.elevated)
            .border(0.9.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = slot.title(lang),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = slot.timeRangeText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1
        )
    }
}

/**
 * Card 5: Chandrashtama Alert + Automatic Personal Saved-Profiles Scanner.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PanchangamChandrashtamaCard(
    chandrashtama: ChandrashtamaInfo,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current
    val roseAlert = Color(0xFFEF4444)
    val hasPersonalAlert = chandrashtama.affectedProfileNames.isNotEmpty()

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(
            width = if (hasPersonalAlert) 1.4.dp else 1.dp,
            color = if (hasPersonalAlert) roseAlert else colors.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panchangam_chandrashtama_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = roseAlert,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = caps(lang, "Chandrashtama Alert", "சந்திராஷ்டம எச்சரிக்கை"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
            }

            // Personal Saved Profile Alert Banner
            if (hasPersonalAlert) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = roseAlert.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                    border = BorderStroke(1.dp, roseAlert.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("panchangam_personal_chandrashtama_alert")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = roseAlert,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = caps(lang, "Saved Chart Alert", "சேமித்த ஜாதக எச்சரிக்கை"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = roseAlert
                            )
                            Text(
                                text = "${t(lang, "Active Chandrashtama for", "சந்திராஷ்டமம் நடக்கும் ஜாதகம்")}: ${chandrashtama.affectedProfileNames.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            // Primary Chandrashtama Details
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.elevated,
                border = BorderStroke(0.9.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = caps(lang, "Affected Natal Rasi", "பாதிக்கப்படும் ஜன்ம ராசி"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = roseAlert.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, roseAlert.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = chandrashtama.affectedRasi.name(lang),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = roseAlert,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = "${t(lang, "Nakshatras", "நட்சத்திரங்கள்")}: ${chandrashtama.affectedNakshatras(lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )

                    Text(
                        text = "${t(lang, "Transit Moon", "கோச்சார சந்திரன்")}: ${chandrashtama.transitMoonRasi.name(lang)} (${chandrashtama.transitMoonNakshatra.name(lang)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )

                    if (chandrashtama.secondaryAffectedRasi != null && chandrashtama.transitionTimeText != null) {
                        HorizontalDivider(color = colors.border, thickness = 0.8.dp)
                        Text(
                            text = "${t(lang, "Shifts at", "மாறும் நேரம்")} ${chandrashtama.transitionTimeText} → ${chandrashtama.secondaryAffectedRasi.name(lang)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentGold
                        )
                    }
                }
            }
        }
    }
}

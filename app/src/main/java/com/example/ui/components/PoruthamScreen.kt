package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.ActiveDashaBrief
import com.example.astro.AppLanguage
import com.example.astro.AspectClashEvaluation
import com.example.astro.AstroConstants
import com.example.astro.DashaFavorabilityTier
import com.example.astro.DashaSandhiOverlap
import com.example.astro.FlaggedDashaWindow
import com.example.astro.Graha
import com.example.astro.LagnaSignature
import com.example.astro.ParallelSegmentStatus
import com.example.astro.ParallelTimelineSegment
import com.example.astro.PlanetaryPosition
import com.example.astro.PoruthamAnalysis
import com.example.astro.PoruthamStatus
import com.example.data.SavedProfile
import com.example.ui.BilingualStrings
import com.example.ui.BilingualStrings.caps
import com.example.ui.BilingualStrings.capsIfEn
import com.example.ui.BilingualStrings.t
import com.example.ui.ImmutableList
import com.example.ui.ImmutableMap
import com.example.ui.PoruthamPersonState
import com.example.ui.PoruthamUiState
import com.example.ui.emptyImmutableList
import com.example.ui.theme.LocalJyotishColors
import com.example.ui.theme.grahaPillPalette
import java.util.Calendar
import java.util.TimeZone

/**
 * Mode 3 Section 1: Adaptive Bride & Groom Dual Input Cards, 1-Tap Swap, Match Start Year,
 * and Collapsible Side-by-Side D1 Rasi Charts Toggle.
 */
@Composable
fun PoruthamInputsSection(
    state: PoruthamUiState,
    savedProfiles: ImmutableList<SavedProfile>,
    lang: AppLanguage,
    onLoadProfile: (Boolean, SavedProfile) -> Unit,
    onDateSelected: (Boolean, Int, Int, Int) -> Unit,
    onTimeSelected: (Boolean, Int, Int, Int) -> Unit,
    onOpenCityPicker: (Boolean) -> Unit,
    onSwap: () -> Unit,
    onUpdateStartYear: (Int) -> Unit,
    onToggleSideBySide: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val isWide = LocalConfiguration.current.screenWidthDp >= 640
    val capsSpacing = if (lang == AppLanguage.EN) 0.9.sp else 0.sp
    var showYearMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isWide) {
            // 2-Column Bride | Swap | Groom layout on foldables/tablets (>= 640dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                PoruthamPersonInputCard(
                    isBride = true,
                    person = state.bride,
                    savedProfiles = savedProfiles,
                    lang = lang,
                    onLoadProfile = { onLoadProfile(true, it) },
                    onDateSelected = { y, m, d -> onDateSelected(true, y, m, d) },
                    onTimeSelected = { h, m, s -> onTimeSelected(true, h, m, s) },
                    onOpenCityPicker = { onOpenCityPicker(true) },
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.elevated,
                    border = BorderStroke(1.dp, colors.accentGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .padding(top = 48.dp)
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onSwap)
                        .testTag("porutham_swap_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = t(lang, "Swap Bride and Groom", "பெண் ↔ ஆண் மாற்று"),
                            tint = colors.accentGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                PoruthamPersonInputCard(
                    isBride = false,
                    person = state.groom,
                    savedProfiles = savedProfiles,
                    lang = lang,
                    onLoadProfile = { onLoadProfile(false, it) },
                    onDateSelected = { y, m, d -> onDateSelected(false, y, m, d) },
                    onTimeSelected = { h, m, s -> onTimeSelected(false, h, m, s) },
                    onOpenCityPicker = { onOpenCityPicker(false) },
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            // 1-Column stacked Bride -> Swap Pill -> Groom on phones (< 640dp)
            PoruthamPersonInputCard(
                isBride = true,
                person = state.bride,
                savedProfiles = savedProfiles,
                lang = lang,
                onLoadProfile = { onLoadProfile(true, it) },
                onDateSelected = { y, m, d -> onDateSelected(true, y, m, d) },
                onTimeSelected = { h, m, s -> onTimeSelected(true, h, m, s) },
                onOpenCityPicker = { onOpenCityPicker(true) },
                modifier = Modifier.fillMaxWidth()
            )

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                OutlinedButton(
                    onClick = onSwap,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    border = BorderStroke(1.1.dp, colors.accentGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("porutham_swap_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        tint = colors.accentGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = t(lang, "Swap Bride ↔ Groom", "பெண் ↔ ஆண் மாற்று"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentGold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            PoruthamPersonInputCard(
                isBride = false,
                person = state.groom,
                savedProfiles = savedProfiles,
                lang = lang,
                onLoadProfile = { onLoadProfile(false, it) },
                onDateSelected = { y, m, d -> onDateSelected(false, y, m, d) },
                onTimeSelected = { h, m, s -> onTimeSelected(false, h, m, s) },
                onOpenCityPicker = { onOpenCityPicker(false) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Controls Card: Match Start Year (1980–2060) + Side-by-Side D1 Charts Toggle
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Row 1: Match Start Year Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = caps(lang, "Match Start Year", "பொருத்தத் தொடக்க ஆண்டு"),
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = capsSpacing),
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = t(
                                lang,
                                "30-Yr Parallel Dasha Span: ${state.matchStartYear} – ${state.matchStartYear + 30}",
                                "30 ஆண்டு தசா ஒப்பீடு: ${state.matchStartYear} – ${state.matchStartYear + 30}"
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.elevated,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onUpdateStartYear(state.matchStartYear - 1) }
                                .testTag("porutham_year_minus")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Previous year",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Box {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.accentGold.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, colors.accentGold.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showYearMenu = true }
                                    .testTag("porutham_year_dropdown")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = state.matchStartYear.toString(),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.accentGold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Pick start year",
                                        tint = colors.accentGold,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showYearMenu,
                                onDismissRequest = { showYearMenu = false },
                                containerColor = colors.card,
                                modifier = Modifier.height(280.dp)
                            ) {
                                for (yr in 1980..2060) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "$yr – ${yr + 30}",
                                                fontWeight = if (yr == state.matchStartYear) FontWeight.Bold else FontWeight.Normal,
                                                color = if (yr == state.matchStartYear) colors.accentGold else colors.textPrimary
                                            )
                                        },
                                        onClick = {
                                            showYearMenu = false
                                            onUpdateStartYear(yr)
                                        }
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.elevated,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onUpdateStartYear(state.matchStartYear + 1) }
                                .testTag("porutham_year_plus")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Next year",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.border.copy(alpha = 0.65f))

                // Row 2: Collapsible Side-by-Side D1 Rasi Charts Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = null,
                            tint = colors.accentIndigo,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = t(lang, "Show Side-by-Side D1 Rasi Charts", "இரு D1 ராசி கட்டங்களை அருகருகே காட்டு"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = state.showSideBySideCharts,
                        onCheckedChange = { onToggleSideBySide() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onAccentPrimary,
                            checkedTrackColor = colors.accentGold
                        ),
                        modifier = Modifier.testTag("porutham_side_by_side_switch")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PoruthamPersonInputCard(
    isBride: Boolean,
    person: PoruthamPersonState,
    savedProfiles: ImmutableList<SavedProfile>,
    lang: AppLanguage,
    onLoadProfile: (SavedProfile) -> Unit,
    onDateSelected: (Int, Int, Int) -> Unit,
    onTimeSelected: (Int, Int, Int) -> Unit,
    onOpenCityPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    val capsSpacing = if (lang == AppLanguage.EN) 0.85.sp else 0.sp
    val roleAccent = if (isBride) Color(0xFFEC4899) else Color(0xFF3B82F6)
    val roleTitle = if (isBride) {
        caps(lang, "Bride", "பெண்")
    } else {
        caps(lang, "Groom", "ஆண்")
    }

    var showProfileMenu by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimeDialog by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, roleAccent.copy(alpha = 0.45f)),
        modifier = modifier.testTag(if (isBride) "porutham_bride_card" else "porutham_groom_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Card Header: Role + Optional Profile Name + Load Saved Profile Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(roleAccent)
                    )
                    Text(
                        text = if (!person.profileName.isNullOrBlank()) {
                            "$roleTitle • ${person.profileName}"
                        } else {
                            roleTitle
                        },
                        style = MaterialTheme.typography.titleSmall.copy(letterSpacing = capsSpacing),
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.elevated,
                        border = BorderStroke(1.dp, colors.accentGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showProfileMenu = true }
                            .testTag(if (isBride) "porutham_load_bride_profile" else "porutham_load_groom_profile")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = null,
                                tint = colors.accentGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = t(lang, "Load Profile", "சேமித்தவை"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showProfileMenu,
                        onDismissRequest = { showProfileMenu = false },
                        containerColor = colors.card
                    ) {
                        if (savedProfiles.isEmpty()) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = t(lang, "No saved profiles yet", "சேமித்த ஜாதகங்கள் இல்லை"),
                                        color = colors.textSecondary
                                    )
                                },
                                onClick = { showProfileMenu = false }
                            )
                        } else {
                            savedProfiles.items.forEach { prof ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (prof.isPinned) {
                                                    Icon(
                                                        imageVector = Icons.Default.Star,
                                                        contentDescription = t(lang, "Pinned favorite", "பிடித்தவை"),
                                                        tint = Color(0xFFF59E0B),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                                Text(
                                                    text = prof.name,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "%02d/%02d/%04d %02d:%02d • %s".format(
                                                    prof.dateTime.day,
                                                    prof.dateTime.month,
                                                    prof.dateTime.year,
                                                    prof.dateTime.hour,
                                                    prof.dateTime.minute,
                                                    prof.cityName
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                    },
                                    onClick = {
                                        showProfileMenu = false
                                        onLoadProfile(prof)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Live Calculated Age Pill Badge
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = roleAccent.copy(alpha = if (colors.isDark) 0.16f else 0.11f),
                border = BorderStroke(0.9.dp, roleAccent.copy(alpha = 0.5f)),
                modifier = Modifier.testTag(if (isBride) "porutham_bride_age_badge" else "porutham_groom_age_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Cake,
                        contentDescription = null,
                        tint = roleAccent,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = person.ageBadge(lang),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = roleAccent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Compact Date + Time Pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompactPickerChip(
                    icon = Icons.Default.CalendarMonth,
                    label = person.dateDisplayText,
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f)
                )
                CompactPickerChip(
                    icon = Icons.Default.AccessTime,
                    label = person.timeDisplayText,
                    onClick = { showTimeDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }

            // City + UTC Picker
            CompactPickerChip(
                icon = Icons.Default.LocationOn,
                label = "${person.cityName} (${person.utcOffsetDisplayText})",
                onClick = onOpenCityPicker,
                modifier = Modifier.fillMaxWidth()
            )

            // Live Lagna & Moon Rasi/Nakshatra Summary Strip
            person.chart?.let { ch ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.elevated,
                    border = BorderStroke(0.8.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${t(lang, "Lagna", "லக்னம்")}: ${ch.lagna.rasi.name(lang)} ${ch.lagna.formatCompactDeg()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = colors.accentGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${t(lang, "Moon", "ராசி")}: ${ch.moon.rasi.name(lang)} • ${ch.moon.nakshatra.name(lang)} (${ch.moon.pada})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initUtcMs = remember(person.dateTime) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(person.dateTime.year, person.dateTime.month - 1, person.dateTime.day, 12, 0, 0)
            }.timeInMillis
        }
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = initUtcMs,
            yearRange = 1900..2100
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dateState.selectedDateMillis?.let { ms ->
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = ms
                            }
                            onDateSelected(
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH) + 1,
                                cal.get(Calendar.DAY_OF_MONTH)
                            )
                        }
                        showDatePicker = false
                    }
                ) { Text(t(lang, "OK", "சரி"), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(t(lang, "Cancel", "ரத்து")) }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimeDialog) {
        PoruthamTimeDialog(
            lang = lang,
            initialHour = person.dateTime.hour,
            initialMinute = person.dateTime.minute,
            initialSecond = person.dateTime.second,
            onDismiss = { showTimeDialog = false },
            onConfirm = { h, m, s ->
                showTimeDialog = false
                onTimeSelected(h, m, s)
            }
        )
    }
}

@Composable
private fun CompactPickerChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = colors.elevated,
        border = BorderStroke(0.9.dp, colors.border),
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accentGold,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PoruthamTimeDialog(
    lang: AppLanguage,
    initialHour: Int,
    initialMinute: Int,
    initialSecond: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int, Int) -> Unit
) {
    val colors = LocalJyotishColors.current
    var hText by remember { mutableStateOf(initialHour.toString().padStart(2, '0')) }
    var mText by remember { mutableStateOf(initialMinute.toString().padStart(2, '0')) }
    var sText by remember { mutableStateOf(initialSecond.toString().padStart(2, '0')) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = {
            Text(
                text = t(lang, "Set Birth Time (24h)", "பிறப்பு நேரம் (24 மணி)"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = hText,
                    onValueChange = { hText = it.filter(Char::isDigit).take(2) },
                    label = { Text(t(lang, "HH", "மணி")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = mText,
                    onValueChange = { mText = it.filter(Char::isDigit).take(2) },
                    label = { Text(t(lang, "MM", "நிமி")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = sText,
                    onValueChange = { sText = it.filter(Char::isDigit).take(2) },
                    label = { Text(t(lang, "SS", "வினா")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = (hText.toIntOrNull() ?: initialHour).coerceIn(0, 23)
                    val m = (mText.toIntOrNull() ?: initialMinute).coerceIn(0, 59)
                    val s = (sText.toIntOrNull() ?: initialSecond).coerceIn(0, 59)
                    onConfirm(h, m, s)
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentGold)
            ) {
                Text(
                    text = caps(lang, "Apply", "பயன்படுத்து"),
                    fontWeight = FontWeight.Bold,
                    color = colors.onAccentPrimary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t(lang, "Cancel", "ரத்து")) }
        }
    )
}

/**
 * Collapsible Side-by-Side Compact 1:1 South Indian D1 Rasi Charts (with Lagna diagonals).
 */
@Immutable
private data class MiniGridDrawCache(
    val borderStroke: Stroke,
    val lagnaStrokeWidthPx: Float
)

@Composable
fun PoruthamSideBySideChartsCard(
    bride: PoruthamPersonState,
    groom: PoruthamPersonState,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current
    val density = LocalDensity.current
    val isCompactNarrow = LocalConfiguration.current.screenWidthDp < 350

    val drawCache = remember(density) {
        with(density) {
            MiniGridDrawCache(
                borderStroke = Stroke(width = 0.8.dp.toPx()),
                lagnaStrokeWidthPx = 1.3.dp.toPx()
            )
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("porutham_side_by_side_charts")
    ) {
        if (isCompactNarrow) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CompactSouthIndianD1Grid(
                    title = t(lang, "Bride D1", "பெண் D1"),
                    subtitle = bride.profileName ?: bride.dateDisplayText,
                    accentColor = Color(0xFFEC4899),
                    bodiesByRasi = bride.d1BodiesByRasi,
                    lagnaRasiIndex = bride.lagnaRasiIndex,
                    drawCache = drawCache,
                    lang = lang,
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .fillMaxWidth()
                )
                CompactSouthIndianD1Grid(
                    title = t(lang, "Groom D1", "ஆண் D1"),
                    subtitle = groom.profileName ?: groom.dateDisplayText,
                    accentColor = Color(0xFF3B82F6),
                    bodiesByRasi = groom.d1BodiesByRasi,
                    lagnaRasiIndex = groom.lagnaRasiIndex,
                    drawCache = drawCache,
                    lang = lang,
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                CompactSouthIndianD1Grid(
                    title = t(lang, "Bride D1", "பெண் D1"),
                    subtitle = bride.profileName ?: bride.dateDisplayText,
                    accentColor = Color(0xFFEC4899),
                    bodiesByRasi = bride.d1BodiesByRasi,
                    lagnaRasiIndex = bride.lagnaRasiIndex,
                    drawCache = drawCache,
                    lang = lang,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 390.dp)
                )
                CompactSouthIndianD1Grid(
                    title = t(lang, "Groom D1", "ஆண் D1"),
                    subtitle = groom.profileName ?: groom.dateDisplayText,
                    accentColor = Color(0xFF3B82F6),
                    bodiesByRasi = groom.d1BodiesByRasi,
                    lagnaRasiIndex = groom.lagnaRasiIndex,
                    drawCache = drawCache,
                    lang = lang,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 390.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactSouthIndianD1Grid(
    title: String,
    subtitle: String,
    accentColor: Color,
    bodiesByRasi: ImmutableMap<Int, ImmutableList<PlanetaryPosition>>,
    lagnaRasiIndex: Int,
    drawCache: MiniGridDrawCache,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    val emptyList = remember { emptyImmutableList<PlanetaryPosition>() }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer()
            .clip(RoundedCornerShape(8.dp))
            .border(1.2.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            .background(colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Row 0
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                for (col in 0..3) {
                    val rIdx = AstroConstants.SOUTH_INDIAN_GRID[0][col]
                    MiniRasiCell(
                        rasiIndex = rIdx,
                        bodies = bodiesByRasi[rIdx] ?: emptyList,
                        isLagna = rIdx == lagnaRasiIndex,
                        drawCache = drawCache,
                        lang = lang,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
            // Middle 2 rows
            Row(modifier = Modifier.weight(2f).fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    MiniRasiCell(10, bodiesByRasi[10] ?: emptyList, 10 == lagnaRasiIndex, drawCache, lang, Modifier.weight(1f).fillMaxWidth())
                    MiniRasiCell(9, bodiesByRasi[9] ?: emptyList, 9 == lagnaRasiIndex, drawCache, lang, Modifier.weight(1f).fillMaxWidth())
                }
                Box(
                    modifier = Modifier
                        .weight(2f)
                        .fillMaxHeight()
                        .background(colors.elevated.copy(alpha = 0.65f))
                        .border(0.5.dp, colors.border)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            fontSize = 8.5.sp,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    MiniRasiCell(3, bodiesByRasi[3] ?: emptyList, 3 == lagnaRasiIndex, drawCache, lang, Modifier.weight(1f).fillMaxWidth())
                    MiniRasiCell(4, bodiesByRasi[4] ?: emptyList, 4 == lagnaRasiIndex, drawCache, lang, Modifier.weight(1f).fillMaxWidth())
                }
            }
            // Row 3
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                for (col in 0..3) {
                    val rIdx = AstroConstants.SOUTH_INDIAN_GRID[3][col]
                    MiniRasiCell(
                        rasiIndex = rIdx,
                        bodies = bodiesByRasi[rIdx] ?: emptyList,
                        isLagna = rIdx == lagnaRasiIndex,
                        drawCache = drawCache,
                        lang = lang,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MiniRasiCell(
    rasiIndex: Int,
    bodies: ImmutableList<PlanetaryPosition>,
    isLagna: Boolean,
    drawCache: MiniGridDrawCache,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    Box(
        modifier = modifier
            .background(colors.card)
            .drawBehind {
                drawRect(color = colors.border, style = drawCache.borderStroke)
                if (isLagna) {
                    val d1 = size.minDimension * 0.24f
                    val d2 = size.minDimension * 0.36f
                    drawLine(colors.lagnaStroke, Offset(0f, d1), Offset(d1, 0f), strokeWidth = drawCache.lagnaStrokeWidthPx)
                    drawLine(colors.lagnaStroke, Offset(0f, d2), Offset(d2, 0f), strokeWidth = drawCache.lagnaStrokeWidthPx)
                }
            }
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(1.5.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically)
        ) {
            bodies.items.forEach { pos ->
                val pal = grahaPillPalette(pos.graha, colors.isDark)
                Text(
                    text = pos.graha.shortLabel(lang),
                    fontSize = if (bodies.size <= 2) 8.sp else 7.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = pal.content,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Mode 3 Section 2: Structural Compatibility Summary Card + Side-by-Side Lagna Signatures.
 */
@Composable
fun PoruthamSummaryAndSignaturesCard(
    analysis: PoruthamAnalysis,
    isComputing: Boolean,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current
    val capsSpacing = if (lang == AppLanguage.EN) 0.9.sp else 0.sp
    val overallCol = Color(analysis.overallStatus.colorHex)
    val lagnaCol = Color(analysis.lagnaHarmonyStatus.colorHex)
    val dashaCol = when {
        analysis.dashaAlignmentPercent >= 70 -> Color(0xFF10B981)
        analysis.dashaAlignmentPercent >= 50 -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }
    val sandhiCol = Color(analysis.sandhiStatus.colorHex)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.2.dp, overallCol.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("porutham_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = caps(lang, "Structural Compatibility Summary", "லக்ன & தசா பொருத்த சுருக்கம்"),
                        style = MaterialTheme.typography.titleMedium.copy(letterSpacing = capsSpacing),
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = analysis.overallHeadline(lang),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = overallCol
                    )
                }
                if (isComputing) {
                    CircularProgressIndicator(
                        color = colors.accentGold,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    StatusPill(
                        label = analysis.overallStatus.label(lang),
                        color = overallCol
                    )
                }
            }

            // 3 Metric Tiles: Lagna Harmony | Dasha Alignment % | Dasha Sandhi Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetricTile(
                    title = caps(lang, "Lagna Harmony", "லக்ன இணக்கம்"),
                    value = "${analysis.harmoniousCheckCount}/7",
                    subtitle = if (analysis.clashCount == 0) {
                        t(lang, "No Clashes", "மோதல் இல்லை")
                    } else {
                        t(lang, "${analysis.clashCount} Clash${if (analysis.clashCount == 1) "" else "es"}", "${analysis.clashCount} மோதல்")
                    },
                    accent = lagnaCol,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricTile(
                    title = caps(lang, "Dasha Match", "தசா ஒத்திசைவு"),
                    value = "${analysis.dashaAlignmentPercent}%",
                    subtitle = "${analysis.matchStartYear}–${analysis.matchEndYear}",
                    accent = dashaCol,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricTile(
                    title = caps(lang, "Dasha Sandhi", "தசா சந்தி"),
                    value = if (analysis.dashaSandhiOverlaps.isEmpty()) {
                        t(lang, "Clear", "இல்லை")
                    } else {
                        "${analysis.dashaSandhiOverlaps.size}"
                    },
                    subtitle = analysis.sandhiStatus.label(lang),
                    accent = sandhiCol,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.7f))

            // Side-by-Side Lagna Influence Signatures
            Text(
                text = caps(lang, "Lagna Influence Signatures", "லக்ன இயல்பு & பார்வை அமைப்பு"),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = capsSpacing),
                fontWeight = FontWeight.ExtraBold,
                color = colors.textSecondary
            )

            val isWide = LocalConfiguration.current.screenWidthDp >= 560
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LagnaSignatureMiniCard(
                        roleLabel = t(lang, "Bride Lagna", "பெண் லக்னம்"),
                        accent = Color(0xFFEC4899),
                        sig = analysis.brideSignature,
                        activeDasha = analysis.brideActiveDasha,
                        lang = lang,
                        modifier = Modifier.weight(1f)
                    )
                    LagnaSignatureMiniCard(
                        roleLabel = t(lang, "Groom Lagna", "ஆண் லக்னம்"),
                        accent = Color(0xFF3B82F6),
                        sig = analysis.groomSignature,
                        activeDasha = analysis.groomActiveDasha,
                        lang = lang,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LagnaSignatureMiniCard(
                        roleLabel = t(lang, "Bride Lagna", "பெண் லக்னம்"),
                        accent = Color(0xFFEC4899),
                        sig = analysis.brideSignature,
                        activeDasha = analysis.brideActiveDasha,
                        lang = lang,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LagnaSignatureMiniCard(
                        roleLabel = t(lang, "Groom Lagna", "ஆண் லக்னம்"),
                        accent = Color(0xFF3B82F6),
                        sig = analysis.groomSignature,
                        activeDasha = analysis.groomActiveDasha,
                        lang = lang,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricTile(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = if (colors.isDark) 0.13f else 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = subtitle,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LagnaSignatureMiniCard(
    roleLabel: String,
    accent: Color,
    sig: LagnaSignature,
    activeDasha: ActiveDashaBrief?,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    val occText = if (sig.occupants.isEmpty()) {
        t(lang, "None", "இல்லை")
    } else {
        sig.occupants.joinToString(", ") { it.displayName(lang) }
    }
    val aspText = if (sig.aspectingPlanets.isEmpty()) {
        t(lang, "None", "இல்லை")
    } else {
        sig.aspectingPlanets.joinToString(", ") { it.displayName(lang) }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.elevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$roleLabel: ${sig.lagnaRasi.name(lang)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = sig.lagnaDegText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = colors.textSecondary
                )
            }
            Text(
                text = "${t(lang, "Lord", "அதிபதி")}: ${sig.lagnaLord.displayName(lang)} • H${sig.lagnaLordHouse} (${sig.lagnaLordDignity.label(lang)})",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Text(
                text = "${t(lang, "In Lagna", "லக்னத்தில்")}: $occText",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
            Text(
                text = "${t(lang, "Drishti on Lagna", "லக்னப் பார்வை")}: $aspText",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
            Text(
                text = "${t(lang, "Temperament", "இயல்பு")}: ${sig.temperament(lang)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.accentGold
            )
            activeDasha?.let { ad ->
                val tierCol = Color(ad.mahaTier.colorHex)
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${t(lang, "Now", "நடப்பு")}: ${ad.mahaLord.displayName(lang)} / ${ad.bhuktiLord.displayName(lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    )
                    StatusPill(label = ad.mahaTier.label(lang), color = tierCol)
                }
            }
        }
    }
}

/**
 * Mode 3 Section 3 Header & Virtualized Aspect Clash Cards.
 */
@Composable
fun PoruthamClashHeaderCard(
    analysis: PoruthamAnalysis,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current
    val capsSpacing = if (lang == AppLanguage.EN) 0.9.sp else 0.sp
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = caps(lang, "Lagna Character & Aspect Clashes", "லக்ன இயல்பு & பார்வை மோதல்கள்"),
                style = MaterialTheme.typography.titleMedium.copy(letterSpacing = capsSpacing),
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )
            Text(
                text = "${analysis.lagnaAxisLabel(lang)} • ${t(lang, "Lagna Lords", "லக்னாதிபதிகள்")}: ${analysis.lordFriendship.label(lang)}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
fun PoruthamClashCheckRow(
    check: AspectClashEvaluation,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current
    val statusCol = Color(check.status.colorHex)
    val bgTint = when (check.status) {
        PoruthamStatus.CLASH -> statusCol.copy(alpha = if (colors.isDark) 0.14f else 0.08f)
        PoruthamStatus.CAUTION -> statusCol.copy(alpha = if (colors.isDark) 0.11f else 0.07f)
        PoruthamStatus.HARMONIOUS -> colors.card
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgTint,
        border = BorderStroke(
            width = if (check.status == PoruthamStatus.CLASH) 1.3.dp else 0.9.dp,
            color = if (check.status == PoruthamStatus.HARMONIOUS) colors.border else statusCol.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("porutham_check_${check.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = check.title(lang),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                StatusPill(label = check.status.label(lang), color = statusCol)
            }
            Text(
                text = check.detail(lang),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
    }
}

/**
 * Mode 3 Section 4: 30-Year Parallel Dasha Timeline Comparison, Asymmetric Clashes,
 * Double Challenging Windows, and Dasha Sandhi Overlaps.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PoruthamTimelineAndSandhiCard(
    analysis: PoruthamAnalysis,
    segments: ImmutableList<ParallelTimelineSegment>,
    asymmetricClashes: ImmutableList<FlaggedDashaWindow>,
    doubleChallenging: ImmutableList<FlaggedDashaWindow>,
    sandhiOverlaps: ImmutableList<DashaSandhiOverlap>,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current
    val capsSpacing = if (lang == AppLanguage.EN) 0.9.sp else 0.sp

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("porutham_timeline_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = caps(lang, "30-Year Parallel Dasha & Dasha Sandhi", "30 ஆண்டு தசா ஒத்திசைவு & தசா சந்தி"),
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = capsSpacing),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
                Text(
                    text = t(
                        lang,
                        "Per-Lagna functional rating across ${analysis.matchStartYear} – ${analysis.matchEndYear}",
                        "${analysis.matchStartYear} – ${analysis.matchEndYear} காலத்தில் அவரவர் லக்ன அடிப்படையில் தசா பலன்"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }

            // Tier Legend
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LegendDot(DashaFavorabilityTier.FAVORABLE.label(lang), Color(DashaFavorabilityTier.FAVORABLE.colorHex))
                LegendDot(DashaFavorabilityTier.MIXED.label(lang), Color(DashaFavorabilityTier.MIXED.colorHex))
                LegendDot(DashaFavorabilityTier.UNFAVORABLE.label(lang), Color(DashaFavorabilityTier.UNFAVORABLE.colorHex))
            }

            // Dual-Track Visual 30-Year Parallel Bar
            if (segments.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = t(lang, "Bride Mahadasha Track", "பெண் மகா தசை வரிசை"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEC4899)
                    )
                    ParallelTrackBar(segments = segments, isBride = true, lang = lang)

                    Text(
                        text = t(lang, "Groom Mahadasha Track", "ஆண் மகா தசை வரிசை"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3B82F6)
                    )
                    ParallelTrackBar(segments = segments, isBride = false, lang = lang)

                    // Year Ruler (Start, +10, +20, End)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val sY = analysis.matchStartYear
                        for (tick in listOf(sY, sY + 10, sY + 20, sY + 30)) {
                            Text(
                                text = tick.toString(),
                                fontSize = 10.sp,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                // Parallel Period Breakdown List
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    segments.items.forEach { seg ->
                        key(seg.id) {
                            val segCol = Color(seg.status.colorHex)
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = colors.elevated,
                                border = BorderStroke(0.8.dp, segCol.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${seg.startYearLabel} – ${seg.endYearLabel}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        )
                                        StatusPill(label = seg.status.label(lang), color = segCol)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${t(lang, "B", "பெ")}: ${seg.brideLord.displayName(lang)} (${seg.brideTier.label(lang)})",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(seg.brideTier.colorHex),
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${t(lang, "G", "ஆ")}: ${seg.groomLord.displayName(lang)} (${seg.groomTier.label(lang)})",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(seg.groomTier.colorHex),
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.7f))

            // 1. Asymmetric Dasha Clashes
            FlaggedWindowsSection(
                title = caps(lang, "Asymmetric Dasha Clashes", "எதிர்மறை தசா மோதல்கள்"),
                emptyLabel = t(lang, "No asymmetric Favorable vs. Challenging windows in this 30-year span.", "இந்த 30 ஆண்டுகளில் எதிர்மறை தசா மோதல்கள் இல்லை."),
                windows = asymmetricClashes,
                accentColor = Color(0xFFF59E0B),
                lang = lang
            )

            // 2. Double Challenging Windows
            FlaggedWindowsSection(
                title = caps(lang, "Double Challenging Windows", "இருவருக்கும் சவால் காலங்கள்"),
                emptyLabel = t(lang, "No overlapping double-challenging periods in this 30-year span.", "இருவருக்கும் ஒரே நேரத்தில் பாதக தசா காலம் இல்லை."),
                windows = doubleChallenging,
                accentColor = Color(0xFFEF4444),
                lang = lang
            )

            HorizontalDivider(color = colors.border.copy(alpha = 0.7f))

            // 3. Dasha Sandhi Overlaps
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = caps(lang, "Dasha Sandhi Overlaps (< 12 Months)", "தசா சந்தி பொருத்த எச்சரிக்கை (< 12 மாதம்)"),
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = capsSpacing),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
                if (sandhiOverlaps.isEmpty()) {
                    ClearCheckBanner(
                        text = t(
                            lang,
                            "No Dasha Sandhi overlaps within 12 months across ${analysis.matchStartYear}–${analysis.matchEndYear}.",
                            "${analysis.matchStartYear}–${analysis.matchEndYear} காலத்தில் 12 மாதத்திற்குள் தசா சந்தி இல்லை."
                        )
                    )
                } else {
                    sandhiOverlaps.items.forEach { overlap ->
                        key(overlap.id) {
                            val sevCol = Color(overlap.severity.colorHex)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = sevCol.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                                border = BorderStroke(1.1.dp, sevCol.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("porutham_sandhi_${overlap.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = sevCol,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = overlap.gapLabel(lang),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = sevCol
                                            )
                                        }
                                        StatusPill(label = overlap.severity.label(lang), color = sevCol)
                                    }
                                    Text(
                                        text = "${t(lang, "Bride", "பெண்")}: ${overlap.brideFromLord.displayName(lang)} → ${overlap.brideToLord.displayName(lang)} (${overlap.brideTransitionDate})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "${t(lang, "Groom", "ஆண்")}: ${overlap.groomFromLord.displayName(lang)} → ${overlap.groomToLord.displayName(lang)} (${overlap.groomTransitionDate})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParallelTrackBar(
    segments: ImmutableList<ParallelTimelineSegment>,
    isBride: Boolean,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .clip(RoundedCornerShape(7.dp))
            .border(0.8.dp, colors.border, RoundedCornerShape(7.dp)),
        horizontalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        segments.items.forEach { seg ->
            val tier = if (isBride) seg.brideTier else seg.groomTier
            val lord = if (isBride) seg.brideLord else seg.groomLord
            val bg = Color(tier.colorHex)
            Box(
                modifier = Modifier
                    .weight(seg.widthFraction.coerceAtLeast(0.02f))
                    .fillMaxHeight()
                    .background(bg.copy(alpha = if (colors.isDark) 0.78f else 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                if (seg.widthFraction >= 0.075f) {
                    Text(
                        text = lord.shortLabel(lang),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun FlaggedWindowsSection(
    title: String,
    emptyLabel: String,
    windows: ImmutableList<FlaggedDashaWindow>,
    accentColor: Color,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = colors.textPrimary
        )
        if (windows.isEmpty()) {
            ClearCheckBanner(text = emptyLabel)
        } else {
            windows.items.forEach { win ->
                key(win.id) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accentColor.copy(alpha = if (colors.isDark) 0.13f else 0.08f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = win.spanLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accentColor
                                )
                                Text(
                                    text = win.duration(lang),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textSecondary
                                )
                            }
                            Text(
                                text = win.summary(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClearCheckBanner(text: String) {
    val colors = LocalJyotishColors.current
    val emerald = Color(0xFF10B981)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = emerald.copy(alpha = if (colors.isDark) 0.12f else 0.08f),
        border = BorderStroke(0.9.dp, emerald.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = emerald,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun StatusPill(label: String, color: Color) {
    val colors = LocalJyotishColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
        border = BorderStroke(0.9.dp, color.copy(alpha = 0.6f)),
        modifier = Modifier.wrapContentWidth()
    ) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val colors = LocalJyotishColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

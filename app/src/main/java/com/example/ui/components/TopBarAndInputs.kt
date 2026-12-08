package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.HistoryToggleOff
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Translate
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.AppLanguage
import com.example.astro.AppMode
import com.example.astro.AyanamsaType
import com.example.astro.NodeType
import com.example.data.LocationAndTimezoneService
import com.example.data.ThemePalette
import com.example.ui.AppearanceUiState
import com.example.ui.BilingualStrings.caps
import com.example.ui.BilingualStrings.t
import com.example.ui.ChartUiState
import com.example.ui.theme.LocalJyotishColors
import java.util.Calendar
import java.util.TimeZone

@Composable
fun JyotishTopAppBar(
    appMode: AppMode,
    ayanamsa: AyanamsaType,
    nodeType: NodeType,
    appearance: AppearanceUiState,
    onModeChange: (AppMode) -> Unit,
    onAyanamsaChange: (AyanamsaType) -> Unit,
    onNodeTypeChange: (NodeType) -> Unit,
    onSelectPalette: (ThemePalette) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onToggleLanguage: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val lang = appearance.language
    var showAyanamsaMenu by remember { mutableStateOf(false) }
    var showNodeMenu by remember { mutableStateOf(false) }
    var showPaletteMenu by remember { mutableStateOf(false) }

    Surface(
        color = colors.card,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Logo + Title/Subtitle (weight 1f, end padding 8.dp) | Compact 36.dp Action Controls (spacedBy 6.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.accentGold.copy(alpha = 0.16f))
                            .border(1.dp, colors.accentGold.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Thirukanidha Jyotish Emblem",
                            tint = colors.accentGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t(lang, "Thirukanidha Jyotish", "திருக்கணித ஜோதிடம்"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = caps(lang, "VSOP87 South Indian Panchangam", "தென்னிந்திய ஜாதகக் கணிதம்"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = if (lang == AppLanguage.EN) 0.75.sp else 0.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right-side controls: uniform 36.dp height & clean 6.dp spacing with zero overlap
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Instant English <-> Tamil Compact Pill (36.dp height, 10.dp horizontal padding)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.elevated,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .testTag("language_toggle_button")
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleLanguage)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = t(lang, "Switch language", "மொழி மாற்று"),
                                tint = colors.accentGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (lang == AppLanguage.EN) "தமிழ்" else "EN",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                        }
                    }

                    // 5-Color Theme Palette Selector (Uniform 36.dp rounded-square surface)
                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.elevated,
                            border = BorderStroke(1.dp, colors.accentGold.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .testTag("theme_palette_button")
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showPaletteMenu = true }
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = t(lang, "Choose color theme", "வண்ணத் தீம் தேர்வு"),
                                    tint = colors.accentGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showPaletteMenu,
                            onDismissRequest = { showPaletteMenu = false },
                            containerColor = colors.card
                        ) {
                            Text(
                                text = caps(lang, "Color Themes", "வண்ணத் தீம்கள்"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = if (lang == AppLanguage.EN) 0.9.sp else 0.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                            HorizontalDivider(color = colors.border.copy(alpha = 0.7f))
                            ThemePalette.entries.forEach { palette ->
                                val isSelected = palette == appearance.themePalette
                                val surfaceHex = if (colors.isDark) palette.darkSwatchHex else palette.lightSwatchHex
                                DropdownMenuItem(
                                    modifier = Modifier.testTag("theme_palette_${palette.id}"),
                                    leadingIcon = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(surfaceHex))
                                                    .border(1.dp, colors.border, CircleShape)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(palette.accentSwatchHex))
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(palette.secondarySwatchHex))
                                            )
                                        }
                                    },
                                    text = {
                                        Text(
                                            text = palette.label(lang),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) colors.accentGold else colors.textPrimary
                                        )
                                    },
                                    trailingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = colors.accentGold,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        showPaletteMenu = false
                                        onSelectPalette(palette)
                                    }
                                )
                            }
                        }
                    }

                    // Dark / Light Theme Toggle (Uniform 36.dp rounded-square surface)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.elevated,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .testTag("theme_toggle_button")
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleTheme(colors.isDark) }
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (colors.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = t(lang, "Toggle dark or light theme", "ஒளி / இருள் தீம் மாற்று"),
                                tint = colors.accentGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Row 2: Mode Switcher + Ayanamsa & Node Dropdowns
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Mode Switcher Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.elevated)
                        .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                        .padding(3.dp)
                ) {
                    ModeChip(
                        label = t(lang, "Birth Chart", "ஜாதகம்"),
                        selected = appMode == AppMode.BIRTH_CHART,
                        icon = Icons.Default.AutoAwesome,
                        testTag = "mode_birth_chart",
                        onClick = { onModeChange(AppMode.BIRTH_CHART) }
                    )
                    ModeChip(
                        label = t(lang, "Time-Machine", "காலப் பயணம்"),
                        selected = appMode == AppMode.TIME_MACHINE,
                        icon = Icons.Default.HistoryToggleOff,
                        testTag = "mode_time_machine",
                        onClick = { onModeChange(AppMode.TIME_MACHINE) }
                    )
                }

                // Ayanamsa Dropdown
                Box {
                    TopBarDropdownChip(
                        label = if (lang == AppLanguage.TA) ayanamsa.taShort else ayanamsa.enShort,
                        testTag = "ayanamsa_dropdown",
                        onClick = { showAyanamsaMenu = true }
                    )
                    DropdownMenu(
                        expanded = showAyanamsaMenu,
                        onDismissRequest = { showAyanamsaMenu = false },
                        containerColor = colors.card
                    ) {
                        AyanamsaType.entries.forEach { ayan ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (lang == AppLanguage.TA) ayan.taName else ayan.enName,
                                        fontWeight = if (ayan == ayanamsa) FontWeight.Bold else FontWeight.Normal,
                                        color = if (ayan == ayanamsa) colors.accentGold else colors.textPrimary
                                    )
                                },
                                onClick = {
                                    showAyanamsaMenu = false
                                    onAyanamsaChange(ayan)
                                }
                            )
                        }
                    }
                }

                // Node Type Dropdown
                Box {
                    TopBarDropdownChip(
                        label = if (lang == AppLanguage.TA) nodeType.taName else nodeType.enName,
                        testTag = "node_type_dropdown",
                        onClick = { showNodeMenu = true }
                    )
                    DropdownMenu(
                        expanded = showNodeMenu,
                        onDismissRequest = { showNodeMenu = false },
                        containerColor = colors.card
                    ) {
                        NodeType.entries.forEach { nt ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (lang == AppLanguage.TA) nt.taName else nt.enName,
                                        fontWeight = if (nt == nodeType) FontWeight.Bold else FontWeight.Normal,
                                        color = if (nt == nodeType) colors.accentGold else colors.textPrimary
                                    )
                                },
                                onClick = {
                                    showNodeMenu = false
                                    onNodeTypeChange(nt)
                                }
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = colors.border, thickness = 1.dp)
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = LocalJyotishColors.current
    Row(
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) colors.accentGold else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) colors.onAccentPrimary else colors.textSecondary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (selected) colors.onAccentPrimary else colors.textSecondary
        )
    }
}

@Composable
private fun TopBarDropdownChip(
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = LocalJyotishColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.elevated,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Select option",
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthInputsCard(
    state: ChartUiState,
    lang: AppLanguage,
    onDateSelected: (Int, Int, Int) -> Unit,
    onTimeSelected: (Int, Int, Int) -> Unit,
    onNowClicked: () -> Unit,
    onOpenCitySheet: () -> Unit,
    onCoordsEdited: (String, String) -> Unit,
    onSelectManualUtcOffset: (Int) -> Unit,
    onResetAutoTimezone: () -> Unit
) {
    val colors = LocalJyotishColors.current
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var showUtcMenu by remember { mutableStateOf(false) }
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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row + NOW button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = caps(lang, "Birth Details", "பிறப்பு விவரங்கள்"),
                    style = MaterialTheme.typography.titleMedium.copy(
                        letterSpacing = capsSpacing
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
                OutlinedButton(
                    onClick = onNowClicked,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    border = BorderStroke(1.2.dp, colors.accentGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("now_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = t(lang, "Current time", "தற்போது"),
                        tint = colors.accentGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = caps(lang, "Now", "தற்போது"),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = capsSpacing),
                        color = colors.accentGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Date & Time Row (uses pre-formatted display strings)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InputSelectorBox(
                    label = caps(lang, "Date of Birth", "பிறந்த தேதி"),
                    value = state.dateDisplayText,
                    icon = Icons.Default.CalendarMonth,
                    lang = lang,
                    testTag = "dob_picker_button",
                    modifier = Modifier.weight(1f),
                    onClick = { showDatePicker = true }
                )

                InputSelectorBox(
                    label = caps(lang, "Time of Birth", "பிறப்பு நேரம்"),
                    value = state.timeDisplayText,
                    icon = Icons.Default.AccessTime,
                    lang = lang,
                    testTag = "tob_picker_button",
                    modifier = Modifier.weight(1f),
                    onClick = { showTimeDialog = true }
                )
            }

            // Location Search Combobox Trigger + UTC Offset Dropdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InputSelectorBox(
                    label = caps(lang, "Location", "பிறந்த ஊர்"),
                    value = state.cityName,
                    icon = Icons.Default.LocationOn,
                    lang = lang,
                    testTag = "city_selector_button",
                    modifier = Modifier.weight(1.15f),
                    onClick = onOpenCitySheet
                )

                Box(modifier = Modifier.weight(0.85f)) {
                    val modeTag = if (state.isTimezoneManualOverride) {
                        t(lang, "Manual", "கைமுறை")
                    } else {
                        state.zoneAbbreviation.ifBlank { "Auto" }
                    }
                    InputSelectorBox(
                        label = caps(lang, "UTC Offset ($modeTag)", "நேர மண்டலம் ($modeTag)"),
                        value = state.utcOffsetDisplayText,
                        icon = Icons.Default.Public,
                        lang = lang,
                        testTag = "utc_offset_dropdown",
                        isLoading = state.isResolvingCoordTz,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showUtcMenu = true }
                    )
                    DropdownMenu(
                        expanded = showUtcMenu,
                        onDismissRequest = { showUtcMenu = false },
                        containerColor = colors.card,
                        modifier = Modifier.height(320.dp)
                    ) {
                        if (state.isTimezoneManualOverride) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                text = {
                                    Text(
                                        text = t(lang, "Reset to Auto (${state.ianaTimezone})", "தானியங்கி (${state.ianaTimezone})"),
                                        color = colors.accentGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                onClick = {
                                    showUtcMenu = false
                                    onResetAutoTimezone()
                                }
                            )
                            HorizontalDivider(color = colors.border)
                        }
                        LocationAndTimezoneService.STANDARD_UTC_OFFSETS_MINUTES.forEach { offsetMin ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = LocationAndTimezoneService.formatUtcOffset(offsetMin),
                                        fontWeight = if (offsetMin == state.utcOffsetMinutes) FontWeight.Bold else FontWeight.Normal,
                                        color = if (offsetMin == state.utcOffsetMinutes) colors.accentGold else colors.textPrimary
                                    )
                                },
                                onClick = {
                                    showUtcMenu = false
                                    onSelectManualUtcOffset(offsetMin)
                                }
                            )
                        }
                    }
                }
            }

            // Latitude & Longitude Editable Fields
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.latitudeText,
                    onValueChange = { onCoordsEdited(it, state.longitudeText) },
                    label = {
                        Text(
                            text = caps(lang, "Latitude (°N / -°S)", "அட்சரேகை (°வ / -°தெ)"),
                            fontSize = 10.sp,
                            letterSpacing = if (lang == AppLanguage.EN) 0.7.sp else 0.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentGold,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("latitude_input")
                )

                OutlinedTextField(
                    value = state.longitudeText,
                    onValueChange = { onCoordsEdited(state.latitudeText, it) },
                    label = {
                        Text(
                            text = caps(lang, "Longitude (°E / -°W)", "தீர்க்கரேகை (°கி / -°மே)"),
                            fontSize = 10.sp,
                            letterSpacing = if (lang == AppLanguage.EN) 0.7.sp else 0.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentGold,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("longitude_input")
                )
            }

            // Active IANA Timezone + AYANAMSA metadata strip (pre-formatted)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${state.ianaTimezone} • ${state.utcOffsetDisplayText} (${state.zoneAbbreviation})",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${caps(lang, "Ayanamsa", "அயனாம்சம்")}: ${state.ayanamsaDisplayText}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                        letterSpacing = if (lang == AppLanguage.EN) 0.8.sp else 0.sp
                    ),
                    color = colors.accentGold,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showDatePicker) {
        val initialUtcMillis = remember(state.dateTime) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(state.dateTime.year, state.dateTime.month - 1, state.dateTime.day, 12, 0, 0)
            }.timeInMillis
        }
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = initialUtcMillis,
            yearRange = 1800..2200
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
                TextButton(onClick = { showDatePicker = false }) {
                    Text(t(lang, "Cancel", "ரத்து"))
                }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimeDialog) {
        ExactTimePickerDialog(
            lang = lang,
            initialHour = state.dateTime.hour,
            initialMinute = state.dateTime.minute,
            initialSecond = state.dateTime.second,
            onDismiss = { showTimeDialog = false },
            onConfirm = { h, m, s ->
                showTimeDialog = false
                onTimeSelected(h, m, s)
            }
        )
    }
}

@Composable
private fun InputSelectorBox(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    lang: AppLanguage,
    testTag: String,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalJyotishColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.elevated,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = if (lang == AppLanguage.EN) 0.85.sp else 0.sp
                ),
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = colors.accentGold
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = colors.accentGold,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ExactTimePickerDialog(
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
                text = t(lang, "Set Exact Birth Time (24h)", "துல்லியமான பிறப்பு நேரம் (24 மணி)"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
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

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.AppLanguage
import com.example.astro.AstroConstants
import com.example.astro.Graha
import com.example.astro.TimeMachineMatch
import com.example.data.CityLocation
import com.example.data.LocationAndTimezoneService
import com.example.ui.BilingualStrings.caps
import com.example.ui.BilingualStrings.capsIfEn
import com.example.ui.BilingualStrings.t
import com.example.ui.FormattedTimeMachineMatch
import com.example.ui.ImmutableList
import com.example.ui.TimeMachineUiState
import com.example.ui.emptyImmutableList
import com.example.ui.toImmutableList
import com.example.ui.theme.LocalJyotishColors
import com.example.ui.theme.grahaPillPalette

@Immutable
private data class SandboxDrawCache(
    val cellBorderStroke: Stroke,
    val lagnaStrokeWidthPx: Float
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeMachineSandboxCard(
    state: TimeMachineUiState,
    lang: AppLanguage,
    onSelectPoolGraha: (Graha?) -> Unit,
    onPlaceGrahaInRasi: (Graha, Int) -> Unit,
    onRemoveGraha: (Graha) -> Unit,
    onClearSandbox: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val density = LocalDensity.current
    val capsSpacing = if (lang == AppLanguage.EN) 0.9.sp else 0.sp

    val drawCache = remember(density) {
        with(density) {
            SandboxDrawCache(
                cellBorderStroke = Stroke(width = 1.dp.toPx()),
                lagnaStrokeWidthPx = 1.5.dp.toPx()
            )
        }
    }

    val unassigned = remember(state.sandboxPlacements) {
        Graha.ALL_ORDERED.filter { it !in state.sandboxPlacements }
    }
    val placedByRasi: Map<Int, ImmutableList<Graha>> = remember(state.sandboxPlacements) {
        state.sandboxPlacements.map.entries
            .groupBy({ it.value }, { it.key })
            .mapValues { (_, list) -> list.toImmutableList() }
    }
    val emptyGrahaList = remember { emptyImmutableList<Graha>() }
    val lagnaRasi = state.sandboxPlacements[Graha.LAGNA]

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = caps(lang, "Reverse Time-Machine Sandbox", "காலப் பயணம் — கிரக அமைப்பு"),
                        style = MaterialTheme.typography.titleMedium.copy(letterSpacing = capsSpacing),
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = t(
                            lang,
                            "Tap a planet below, then tap any Rasi cell • Rahu–Ketu auto-snap 180°",
                            "கிரகத்தைத் தேர்ந்து ராசியில் இடவும் • ராகு–கேது 180° தானியங்கி"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
                if (state.sandboxPlacements.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearSandbox,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("clear_sandbox_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear board",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = caps(lang, "Clear", "அழி"),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = capsSpacing),
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                }
            }

            // Unassigned Pool (Any Rasi)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.elevated,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = caps(lang, "Unassigned Pool (Any Rasi)", "ஒதுக்கப்படாத கிரகங்கள் (எந்த ராசியும்)"),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = capsSpacing),
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    if (unassigned.isEmpty()) {
                        Text(
                            text = t(lang, "All 10 bodies placed on the board.", "அனைத்து 10 கிரகங்களும் கட்டத்தில் உள்ளன."),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentGold
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            unassigned.forEach { g ->
                                key(g) {
                                    val pal = grahaPillPalette(g, colors.isDark)
                                    val isSelected = state.selectedPoolGraha == g
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) Color(g.badgeColorHex) else pal.container,
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) colors.accentGold else pal.border
                                        ),
                                        modifier = Modifier
                                            .testTag("pool_graha_${g.id}")
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onSelectPoolGraha(g) }
                                    ) {
                                        Text(
                                            text = "${g.displayName(lang)} (${g.shortLabel(lang)})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else pal.content,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1:1 Square South Indian 4x4 Sandbox Grid (capped at 460.dp & GPU-cached)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .graphicsLayer()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, colors.accentIndigo.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    .background(colors.background)
                    .testTag("sandbox_rasi_grid")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (col in 0..3) {
                            val rasiIdx = AstroConstants.SOUTH_INDIAN_GRID[0][col]
                            key(rasiIdx) {
                                SandboxRasiCell(
                                    rasiIndex = rasiIdx,
                                    bodies = placedByRasi[rasiIdx] ?: emptyGrahaList,
                                    isLagna = rasiIdx == lagnaRasi,
                                    selectedPoolGraha = state.selectedPoolGraha,
                                    drawCache = drawCache,
                                    lang = lang,
                                    onCellClick = {
                                        state.selectedPoolGraha?.let { g -> onPlaceGrahaInRasi(g, rasiIdx) }
                                    },
                                    onRemoveGraha = onRemoveGraha,
                                    onSelectForMove = onSelectPoolGraha,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.weight(2f).fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            SandboxRasiCell(
                                rasiIndex = 10,
                                bodies = placedByRasi[10] ?: emptyGrahaList,
                                isLagna = 10 == lagnaRasi,
                                selectedPoolGraha = state.selectedPoolGraha,
                                drawCache = drawCache,
                                lang = lang,
                                onCellClick = {
                                    state.selectedPoolGraha?.let { g -> onPlaceGrahaInRasi(g, 10) }
                                },
                                onRemoveGraha = onRemoveGraha,
                                onSelectForMove = onSelectPoolGraha,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                            SandboxRasiCell(
                                rasiIndex = 9,
                                bodies = placedByRasi[9] ?: emptyGrahaList,
                                isLagna = 9 == lagnaRasi,
                                selectedPoolGraha = state.selectedPoolGraha,
                                drawCache = drawCache,
                                lang = lang,
                                onCellClick = {
                                    state.selectedPoolGraha?.let { g -> onPlaceGrahaInRasi(g, 9) }
                                },
                                onRemoveGraha = onRemoveGraha,
                                onSelectForMove = onSelectPoolGraha,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(2f)
                                .fillMaxHeight()
                                .background(colors.elevated.copy(alpha = 0.65f))
                                .border(0.5.dp, colors.border)
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = t(lang, "Placement Sandbox", "கிரக நிலை அமைப்பு"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.accentGold,
                                    textAlign = TextAlign.Center
                                )
                                if (state.selectedPoolGraha != null) {
                                    val sel = state.selectedPoolGraha
                                    Text(
                                        text = t(
                                            lang,
                                            "Tap any Rasi cell to place ${sel.enName}",
                                            "${sel.taName} வைக்க ராசியைத் தொடவும்"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(sel.badgeColorHex),
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    Text(
                                        text = t(
                                            lang,
                                            "${state.sandboxPlacements.size} of 10 bodies placed",
                                            "${state.sandboxPlacements.size} / 10 கிரகங்கள்"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Text(
                                    text = "${state.tmStartYearText} – ${state.tmEndYearText}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = state.tmLocation.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accentIndigo
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            SandboxRasiCell(
                                rasiIndex = 3,
                                bodies = placedByRasi[3] ?: emptyGrahaList,
                                isLagna = 3 == lagnaRasi,
                                selectedPoolGraha = state.selectedPoolGraha,
                                drawCache = drawCache,
                                lang = lang,
                                onCellClick = {
                                    state.selectedPoolGraha?.let { g -> onPlaceGrahaInRasi(g, 3) }
                                },
                                onRemoveGraha = onRemoveGraha,
                                onSelectForMove = onSelectPoolGraha,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                            SandboxRasiCell(
                                rasiIndex = 4,
                                bodies = placedByRasi[4] ?: emptyGrahaList,
                                isLagna = 4 == lagnaRasi,
                                selectedPoolGraha = state.selectedPoolGraha,
                                drawCache = drawCache,
                                lang = lang,
                                onCellClick = {
                                    state.selectedPoolGraha?.let { g -> onPlaceGrahaInRasi(g, 4) }
                                },
                                onRemoveGraha = onRemoveGraha,
                                onSelectForMove = onSelectPoolGraha,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }
                    }

                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (col in 0..3) {
                            val rasiIdx = AstroConstants.SOUTH_INDIAN_GRID[3][col]
                            key(rasiIdx) {
                                SandboxRasiCell(
                                    rasiIndex = rasiIdx,
                                    bodies = placedByRasi[rasiIdx] ?: emptyGrahaList,
                                    isLagna = rasiIdx == lagnaRasi,
                                    selectedPoolGraha = state.selectedPoolGraha,
                                    drawCache = drawCache,
                                    lang = lang,
                                    onCellClick = {
                                        state.selectedPoolGraha?.let { g -> onPlaceGrahaInRasi(g, rasiIdx) }
                                    },
                                    onRemoveGraha = onRemoveGraha,
                                    onSelectForMove = onSelectPoolGraha,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimeMachineControlsCard(
    state: TimeMachineUiState,
    lang: AppLanguage,
    onUpdateYears: (String, String) -> Unit,
    onSelectLocation: (CityLocation) -> Unit,
    onToggleOverridePartial: (Boolean) -> Unit,
    onStartSearch: () -> Unit,
    onCancelSearch: () -> Unit
) {
    val colors = LocalJyotishColors.current
    var showCityMenu by remember { mutableStateOf(false) }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.tmStartYearText,
                    onValueChange = { onUpdateYears(it, state.tmEndYearText) },
                    label = {
                        Text(
                            text = caps(lang, "Start Year", "தொடக்க ஆண்டு"),
                            fontSize = 10.sp,
                            letterSpacing = if (lang == AppLanguage.EN) 0.75.sp else 0.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentGold,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("tm_start_year_input")
                )
                OutlinedTextField(
                    value = state.tmEndYearText,
                    onValueChange = { onUpdateYears(state.tmStartYearText, it) },
                    label = {
                        Text(
                            text = caps(lang, "End Year", "முடிவு ஆண்டு"),
                            fontSize = 10.sp,
                            letterSpacing = if (lang == AppLanguage.EN) 0.75.sp else 0.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentGold,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("tm_end_year_input")
                )

                Box(modifier = Modifier.weight(1.3f)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.elevated,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showCityMenu = true }
                            .testTag("tm_ref_city_dropdown")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Reference City",
                                tint = colors.accentGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Column {
                                Text(
                                    text = caps(lang, "Lagna Ref City", "லக்ன ஊர்"),
                                    fontSize = 9.5.sp,
                                    letterSpacing = if (lang == AppLanguage.EN) 0.75.sp else 0.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = state.tmLocation.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    DropdownMenu(
                        expanded = showCityMenu,
                        onDismissRequest = { showCityMenu = false },
                        containerColor = colors.card,
                        modifier = Modifier.height(300.dp)
                    ) {
                        LocationAndTimezoneService.ALL_PRESETS.forEach { city ->
                            DropdownMenuItem(
                                text = { Text("${city.name}, ${city.country}", color = colors.textPrimary) },
                                onClick = {
                                    showCityMenu = false
                                    onSelectLocation(city)
                                }
                            )
                        }
                    }
                }
            }

            // Elongation Impossibility Warning Banner
            if (state.tmElongationWarning.hasWarning) {
                val reasons = buildList {
                    if (state.tmElongationWarning.sunMercuryViolation) {
                        add(
                            t(
                                lang,
                                "Mercury can never exceed ~28° (1 sign) from the Sun.",
                                "புதன் சூரியனிலிருந்து 1 ராசிக்கு மேல் (~28°) விலகாது."
                            )
                        )
                    }
                    if (state.tmElongationWarning.sunVenusViolation) {
                        add(
                            t(
                                lang,
                                "Venus can never exceed ~47° (2 signs) from the Sun.",
                                "சுக்கிரன் சூரியனிலிருந்து 2 ராசிகளுக்கு மேல் (~47°) விலகாது."
                            )
                        )
                    }
                }.joinToString(" ")

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFEF4444).copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("elongation_warning_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Astronomical Warning",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = t(
                                    lang,
                                    "Astronomical Elongation Limit Exceeded",
                                    "வானியல் கோண வரம்பு மீறப்பட்டது"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFEF4444)
                            )
                        }
                        Text(
                            text = reasons,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = t(
                                    lang,
                                    "Override & Show Closest Partial Matches",
                                    "மிக நெருக்கமான பகுதிப் பொருத்தங்களைக் காட்டு"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = state.tmOverridePartial,
                                onCheckedChange = onToggleOverridePartial,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.onAccentPrimary,
                                    checkedTrackColor = colors.accentGold
                                ),
                                modifier = Modifier.testTag("override_partial_switch")
                            )
                        }
                    }
                }
            }

            // Search & Instant Cancel Buttons + 50ms-Throttled Progress Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val canSearch = state.sandboxPlacements.isNotEmpty() &&
                    (!state.tmElongationWarning.hasWarning || state.tmOverridePartial) &&
                    !state.tmIsSearching
                Button(
                    onClick = onStartSearch,
                    enabled = canSearch,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentGold),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tm_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = colors.onAccentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = caps(lang, "Find Matching Dates", "பொருந்தும் தேதிகளைக் கண்டறி"),
                        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = capsSpacing),
                        fontWeight = FontWeight.Bold,
                        color = colors.onAccentPrimary
                    )
                }
                if (state.tmIsSearching) {
                    OutlinedButton(
                        onClick = onCancelSearch,
                        border = BorderStroke(1.dp, Color(0xFFEF4444)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("tm_cancel_button")
                    ) {
                        Text(
                            text = caps(lang, "Cancel", "நிறுத்து"),
                            color = Color(0xFFEF4444),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (state.tmIsSearching) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { state.tmProgress },
                        color = colors.accentGold,
                        trackColor = colors.border,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Text(
                        text = t(
                            lang,
                            "Scanning ephemeris… ${state.tmProgressPercent}%",
                            "வானியல் கணிப்பு தேடல்… ${state.tmProgressPercent}%"
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun TimeMachineResultsHeaderCard(
    state: TimeMachineUiState,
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
            .testTag("tm_results_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (state.tmIsPartialFallback) {
                        caps(lang, "Closest Partial Matches (${state.formattedMatches.size})", "நெருக்கமான பகுதிப் பொருத்தங்கள் (${state.formattedMatches.size})")
                    } else {
                        caps(lang, "Exact Sky Windows (${state.tmTotalFound})", "துல்லியமான வானியல் காலங்கள் (${state.tmTotalFound})")
                    },
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = capsSpacing),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
                Text(
                    text = caps(lang, "Duration", "காலம்"),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = capsSpacing),
                    fontWeight = FontWeight.Bold,
                    color = colors.textSecondary
                )
            }

            if (state.formattedMatches.isEmpty()) {
                Text(
                    text = t(
                        lang,
                        "No matching windows found in ${state.tmStartYearText}–${state.tmEndYearText}. Try widening the year range.",
                        "${state.tmStartYearText}–${state.tmEndYearText} காலத்தில் பொருத்தங்கள் இல்லை. ஆண்டு வரம்பை விரிவுபடுத்தவும்."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }
    }
}

/**
 * Virtualized Time-Machine match row item in top-level LazyColumn.
 * Uses pre-formatted timestamps and durations computed on Dispatchers.Default.
 */
@Composable
fun TimeMachineMatchRowItem(
    item: FormattedTimeMachineMatch,
    index: Int,
    lang: AppLanguage,
    onLoadMatch: (TimeMachineMatch) -> Unit
) {
    val colors = LocalJyotishColors.current
    val match = item.match
    val capsSpacing = if (lang == AppLanguage.EN) 0.9.sp else 0.sp

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.card,
        border = BorderStroke(0.9.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.windowText,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                if (match.isPartial) {
                    Text(
                        text = t(
                            lang,
                            "Matched ${match.matchedCount}/${match.totalConstraints} bodies",
                            "${match.matchedCount}/${match.totalConstraints} கிரகங்கள் பொருந்தின"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accentGold
                    )
                }
            }

            Text(
                text = if (lang == AppLanguage.TA) item.durationDaysTa else item.durationDaysEn,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = colors.textSecondary,
                textAlign = TextAlign.End,
                modifier = Modifier.width(72.dp)
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.accentIndigo.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, colors.accentIndigo.copy(alpha = 0.6f)),
                modifier = Modifier
                    .testTag("tm_load_match_$index")
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onLoadMatch(match) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = caps(lang, "Load", "ஏற்று"),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = capsSpacing),
                        fontWeight = FontWeight.Bold,
                        color = colors.accentIndigo
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Load into Birth Chart",
                        tint = colors.accentIndigo,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SandboxRasiCell(
    rasiIndex: Int,
    bodies: ImmutableList<Graha>,
    isLagna: Boolean,
    selectedPoolGraha: Graha?,
    drawCache: SandboxDrawCache,
    lang: AppLanguage,
    onCellClick: () -> Unit,
    onRemoveGraha: (Graha) -> Unit,
    onSelectForMove: (Graha?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    val highlightTarget = selectedPoolGraha != null

    Box(
        modifier = modifier
            .background(
                if (highlightTarget) colors.accentIndigo.copy(alpha = if (colors.isDark) 0.10f else 0.06f)
                else colors.card
            )
            .drawBehind {
                drawRect(color = colors.border, style = drawCache.cellBorderStroke)
                if (isLagna) {
                    val d1 = size.minDimension * 0.22f
                    val d2 = size.minDimension * 0.34f
                    drawLine(colors.lagnaStroke, Offset(0f, d1), Offset(d1, 0f), strokeWidth = drawCache.lagnaStrokeWidthPx)
                    drawLine(colors.lagnaStroke, Offset(0f, d2), Offset(d2, 0f), strokeWidth = drawCache.lagnaStrokeWidthPx)
                }
            }
            .clickable(enabled = highlightTarget, onClick = onCellClick)
            .padding(3.dp)
            .testTag("sandbox_cell_$rasiIndex")
    ) {
        Text(
            text = capsIfEn(lang, AstroConstants.RASIS[rasiIndex].shortName(lang)),
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 8.sp,
                lineHeight = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (lang == AppLanguage.EN) 0.7.sp else 0.sp
            ),
            color = colors.textSecondary.copy(alpha = 0.82f),
            modifier = Modifier.align(Alignment.TopEnd)
        )

        val count = bodies.size
        val fontSize = when {
            count <= 1 -> 11.5.sp
            count == 2 -> 10.sp
            else -> 8.5.sp
        }
        val hPad = when {
            count <= 1 -> 5.dp
            count == 2 -> 4.dp
            else -> 3.dp
        }
        val vPad = when {
            count <= 1 -> 3.5.dp
            count == 2 -> 2.dp
            else -> 1.5.dp
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
            ) {
                bodies.items.forEach { g ->
                    key(g) {
                        val pal = grahaPillPalette(g, colors.isDark)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(pal.container)
                                .border(0.8.dp, pal.border, RoundedCornerShape(5.dp))
                                .clickable { onSelectForMove(g) }
                                .padding(horizontal = hPad, vertical = vPad),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = g.shortLabel(lang),
                                fontSize = fontSize,
                                lineHeight = (fontSize.value + 1.5f).sp,
                                fontWeight = FontWeight.Bold,
                                color = pal.content,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove ${g.enName}",
                                tint = pal.content,
                                modifier = Modifier
                                    .size(if (count <= 2) 12.dp else 10.dp)
                                    .clickable { onRemoveGraha(g) }
                            )
                        }
                    }
                }
            }
        }
    }
}

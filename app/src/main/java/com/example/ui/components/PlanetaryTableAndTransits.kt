package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.AppLanguage
import com.example.astro.AstroConstants
import com.example.astro.Graha
import com.example.astro.VargaType
import com.example.ui.BilingualStrings
import com.example.ui.BilingualStrings.caps
import com.example.ui.BilingualStrings.capsIfEn
import com.example.ui.BilingualStrings.t
import com.example.ui.FormattedPositionRow
import com.example.ui.FormattedTransitCard
import com.example.ui.ImmutableList
import com.example.ui.TransitsUiState
import com.example.ui.theme.LocalJyotishColors
import com.example.ui.theme.dignityPillPalette
import com.example.ui.theme.grahaPillPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanetaryPositionsTableCard(
    formattedPositions: ImmutableList<FormattedPositionRow>,
    parivartanaPairs: ImmutableList<Pair<Graha, Graha>>,
    selectedVarga: VargaType,
    activeDrishtiGraha: Graha?,
    lang: AppLanguage,
    onTapGrahaRow: (Graha) -> Unit
) {
    val colors = LocalJyotishColors.current
    val capsSpacing = if (lang == AppLanguage.EN) 0.95.sp else 0.sp
    val isTablet = LocalConfiguration.current.screenWidthDp >= 600

    val colPlanet = if (isTablet) 130.dp else 118.dp
    val colRasi = if (isTablet) 112.dp else 104.dp
    val colDegree = if (isTablet) 104.dp else 96.dp
    val colNakshatra = if (isTablet) 182.dp else 168.dp
    val colPada = if (isTablet) 56.dp else 50.dp
    val colLord = if (isTablet) 92.dp else 84.dp
    val colDignity = if (isTablet) 182.dp else 168.dp
    val tableTotalWidth = colPlanet + colRasi + colDegree + colNakshatra + colPada + colLord + colDignity + 24.dp

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("planetary_positions_table")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = caps(lang, "Planetary Positions", "கிரக நிலைகள் (ஸ்புடம்)"),
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = capsSpacing),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                if (selectedVarga == VargaType.D1) {
                    Text(
                        text = t(lang, "Tap row for Drishti", "பார்வைக்கு வரிசையைத் தொடவும்"),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Single shared horizontal scroll container so header + all 10 rows scroll in lockstep
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Column(modifier = Modifier.width(tableTotalWidth)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.elevated)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableHeaderCell(caps(lang, "Planet", "கிரகம்"), colPlanet, lang)
                        TableHeaderCell(caps(lang, "Rasi", "ராசி"), colRasi, lang)
                        TableHeaderCell(caps(lang, "Degree", "பாகை"), colDegree, lang)
                        TableHeaderCell(caps(lang, "Nakshatra", "நட்சத்திரம்"), colNakshatra, lang)
                        TableHeaderCell(caps(lang, "Pada", "பாதம்"), colPada, lang)
                        TableHeaderCell(caps(lang, "Lord", "அதிபதி"), colLord, lang)
                        TableHeaderCell(caps(lang, "Dignity", "நிலை"), colDignity, lang)
                    }

                    formattedPositions.items.forEachIndexed { idx, row ->
                        val pos = row.position
                        key(pos.graha) {
                            val isDrishtiActive = selectedVarga == VargaType.D1 && activeDrishtiGraha == pos.graha
                            val rowBg = when {
                                isDrishtiActive -> Color(pos.graha.badgeColorHex).copy(alpha = 0.14f)
                                idx % 2 == 1 -> colors.elevated.copy(alpha = 0.35f)
                                else -> Color.Transparent
                            }
                            HorizontalDivider(color = colors.border.copy(alpha = 0.6f), thickness = 0.7.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(rowBg)
                                    .clickable(enabled = selectedVarga == VargaType.D1 && pos.graha.isPhysicalDrishti) {
                                        onTapGrahaRow(pos.graha)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Planet Pill + Retrograde Tag
                                Row(
                                    modifier = Modifier.width(colPlanet),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(Color(pos.graha.badgeColorHex))
                                    )
                                    Text(
                                        text = pos.graha.displayName(lang) +
                                            if (pos.isRetrograde) " ${BilingualStrings.retroShort(lang)}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                // Rasi
                                Text(
                                    text = pos.rasi.name(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.width(colRasi)
                                )

                                // Pre-formatted Degree (DD° MM' SS")
                                Text(
                                    text = row.dmsText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.width(colDegree)
                                )

                                // Full Nakshatra (1–27) — generous column width so "26. Uttara Bhadrapada" is never cut off
                                Text(
                                    text = "${pos.nakshatra.number}. ${pos.nakshatra.name(lang)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.width(colNakshatra)
                                )

                                // Pada (1–4)
                                Text(
                                    text = row.padaText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accentIndigo,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.width(colPada)
                                )

                                // Nakshatra Lord
                                Text(
                                    text = pos.nakshatraLord.displayName(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.width(colLord)
                                )

                                // 7-Tier Parashari Dignity Badge + Subtle (C), (V), (P) Micro-Badges
                                Row(
                                    modifier = Modifier.width(colDignity),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (pos.graha == Graha.LAGNA) {
                                        Text(
                                            text = "—",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    } else {
                                        val digPal = dignityPillPalette(pos.dignity.colorHex, colors.isDark)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(digPal.container)
                                                .border(0.8.dp, digPal.border, RoundedCornerShape(6.dp))
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = capsIfEn(lang, pos.dignity.label(lang)),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.5.sp,
                                                    letterSpacing = if (lang == AppLanguage.EN) 0.75.sp else 0.sp
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = digPal.content,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    if (row.isCombust) {
                                        PlanetaryMicroBadge(
                                            text = t(lang, "(C)", "(அ)"),
                                            color = Color(0xFFF97316),
                                            testTag = "badge_combust_${pos.graha.id}"
                                        )
                                    }
                                    if (row.isVargottama) {
                                        PlanetaryMicroBadge(
                                            text = t(lang, "(V)", "(வ)"),
                                            color = Color(0xFF10B981),
                                            testTag = "badge_vargottama_${pos.graha.id}"
                                        )
                                    }
                                    if (row.isParivartana) {
                                        PlanetaryMicroBadge(
                                            text = t(lang, "(P)", "(ப)"),
                                            color = Color(0xFF8B5CF6),
                                            testTag = "badge_parivartana_${pos.graha.id}"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Compact Legend Footer + Inline Active Parivartana Exchange Pill(s)
            HorizontalDivider(color = colors.border.copy(alpha = 0.65f), thickness = 0.7.dp)
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = t(
                        lang,
                        "(C) COMBUST · (V) VARGOTTAMA · (P) PARIVARTANA",
                        "(அ) அஸ்தமனம் · (வ) வர்க்கோத்தமம் · (ப) பரிவர்த்தனை"
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        letterSpacing = if (lang == AppLanguage.EN) 0.65.sp else 0.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary
                )
                parivartanaPairs.items.forEach { (a, b) ->
                    val violet = Color(0xFF8B5CF6)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = violet.copy(alpha = if (colors.isDark) 0.18f else 0.11f),
                        border = BorderStroke(0.8.dp, violet.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("parivartana_pair_${a.id}_${b.id}")
                    ) {
                        Text(
                            text = if (lang == AppLanguage.TA) {
                                "பரிவர்த்தனை: ${a.taName} ↔ ${b.taName}"
                            } else {
                                "PARIVARTANA: ${a.enName.uppercase()} ↔ ${b.enName.uppercase()}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                letterSpacing = if (lang == AppLanguage.EN) 0.6.sp else 0.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = violet,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanetaryMicroBadge(
    text: String,
    color: Color,
    testTag: String
) {
    val colors = LocalJyotishColors.current
    Box(
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(5.dp))
            .background(color.copy(alpha = if (colors.isDark) 0.18f else 0.12f))
            .border(0.8.dp, color.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                lineHeight = 11.sp
            ),
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TableHeaderCell(label: String, width: androidx.compose.ui.unit.Dp, lang: AppLanguage) {
    val colors = LocalJyotishColors.current
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = if (lang == AppLanguage.EN) 0.95.sp else 0.sp
        ),
        fontWeight = FontWeight.ExtraBold,
        color = colors.textSecondary,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.width(width)
    )
}

@Composable
fun MajorTransitsStrip(
    state: TransitsUiState,
    overlayTransitsOnChart: Boolean,
    lang: AppLanguage,
    onToggleOverlay: () -> Unit,
    onResetToToday: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val capsSpacing = if (lang == AppLanguage.EN) 0.9.sp else 0.sp
    val isWideGrid = LocalConfiguration.current.screenWidthDp >= 640

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("major_transits_strip")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Stacked 2-row header so Reset to Today never wraps vertically on any screen width
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header Row 1: Title (weight 1f) | Overlay label + Switch (wrapContentWidth)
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
                            text = caps(lang, "Major Transits (Gochara)", "முக்கிய கோச்சாரங்கள் (பெயர்ச்சி)"),
                            style = MaterialTheme.typography.titleMedium.copy(letterSpacing = capsSpacing),
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.transitTargetDateLabel == null) {
                            Text(
                                text = t(lang, "Live Today • From Natal Moon", "இன்றைய நிலை • ஜென்ம ராசியிலிருந்து"),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.wrapContentWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = if (overlayTransitsOnChart) colors.accentGold else colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = t(lang, "Overlay", "கட்டத்தில்"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Switch(
                            checked = overlayTransitsOnChart,
                            onCheckedChange = { onToggleOverlay() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onAccentPrimary,
                                checkedTrackColor = colors.accentGold
                            ),
                            modifier = Modifier.testTag("overlay_transits_switch")
                        )
                    }
                }

                // Header Row 2: Active custom target date badge + non-wrapping Reset to Today pill
                if (state.transitTargetDateLabel != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.accentIndigo.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, colors.accentIndigo.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(end = 8.dp)
                        ) {
                            Text(
                                text = t(
                                    lang,
                                    "Transits on: ${state.transitTargetDateLabel}",
                                    "கோச்சாரம்: ${state.transitTargetDateLabel}"
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.accentIndigo,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.elevated,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .wrapContentWidth()
                                .testTag("reset_transits_today_button")
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onResetToToday)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reset to Today",
                                    tint = colors.accentGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = t(lang, "Reset to Today", "இன்று"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            val cards = state.formattedCards
            if (cards.isEmpty() && state.isLoadingTransits) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.accentGold, modifier = Modifier.size(28.dp))
                }
            } else if (cards.isNotEmpty()) {
                if (isWideGrid) {
                    // Wide foldables/tablets (>= 640dp): 1x4 single row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        for (i in 0..3) {
                            cards.getOrNull(i)?.let { card ->
                                key(card.data.graha) {
                                    TransitPlanetCard(
                                        card = card,
                                        lang = lang,
                                        modifier = Modifier
                                            .weight(1f)
                                            .wrapContentHeight()
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Compact & standard phones (< 640dp): 2x2 grid
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            cards.getOrNull(0)?.let { card ->
                                key(card.data.graha) {
                                    TransitPlanetCard(
                                        card = card,
                                        lang = lang,
                                        modifier = Modifier
                                            .weight(1f)
                                            .wrapContentHeight()
                                    )
                                }
                            }
                            cards.getOrNull(1)?.let { card ->
                                key(card.data.graha) {
                                    TransitPlanetCard(
                                        card = card,
                                        lang = lang,
                                        modifier = Modifier
                                            .weight(1f)
                                            .wrapContentHeight()
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            cards.getOrNull(2)?.let { card ->
                                key(card.data.graha) {
                                    TransitPlanetCard(
                                        card = card,
                                        lang = lang,
                                        modifier = Modifier
                                            .weight(1f)
                                            .wrapContentHeight()
                                    )
                                }
                            }
                            cards.getOrNull(3)?.let { card ->
                                key(card.data.graha) {
                                    TransitPlanetCard(
                                        card = card,
                                        lang = lang,
                                        modifier = Modifier
                                            .weight(1f)
                                            .wrapContentHeight()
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
private fun TransitPlanetCard(
    card: FormattedTransitCard,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    val data = card.data
    val pal = grahaPillPalette(data.graha, colors.isDark)
    val pos = data.position

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.elevated,
        border = BorderStroke(1.dp, pal.border.copy(alpha = 0.45f)),
        modifier = modifier
            .wrapContentHeight()
            .testTag("transit_card_${data.graha.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.container)
                        .border(0.8.dp, pal.border, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = data.graha.displayName(lang),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = pal.content
                    )
                }
                if (pos.isRetrograde) {
                    Text(
                        text = BilingualStrings.retroBadge(lang),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEF4444)
                    )
                }
            }

            // Pre-formatted Transit Rasi + Exact Degree
            Text(
                text = "${pos.rasi.name(lang)}  ${card.compactDegText}",
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "${pos.nakshatra.name(lang)} (${pos.pada})",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = BilingualStrings.houseFromMoon(lang, data.houseFromNatalMoon),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colors.accentIndigo
            )

            if (data.graha == Graha.SATURN && data.saniTag != null) {
                val tagCol = Color(data.saniTag.colorHex)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(tagCol.copy(alpha = 0.16f))
                        .border(0.8.dp, tagCol.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = data.saniTag.label(lang),
                        fontSize = 9.5.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (colors.isDark) tagCol.copy(alpha = 0.95f) else tagCol,
                        maxLines = 2
                    )
                }
            }

            if (data.graha == Graha.RAHU && data.ketuSubNoteRasiIndex != null && card.ketuDegText != null) {
                val ketuRasi = AstroConstants.RASIS[data.ketuSubNoteRasiIndex]
                Text(
                    text = "${Graha.KETU.displayName(lang)}: ${ketuRasi.name(lang)} ${card.ketuDegText}",
                    fontSize = 10.sp,
                    color = Color(Graha.KETU.badgeColorHex),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Pre-formatted Exact Peyarchi Entry -> Exit Window (10.5.sp, up to 2 lines, zero ellipsis truncation)
            HorizontalDivider(color = colors.border.copy(alpha = 0.6f), thickness = 0.6.dp)
            Text(
                text = card.peyarchiWindowText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 13.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textSecondary,
                maxLines = 2
            )
        }
    }
}

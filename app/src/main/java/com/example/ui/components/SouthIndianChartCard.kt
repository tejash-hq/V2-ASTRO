package com.example.ui.components

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.AppLanguage
import com.example.astro.AstroConstants
import com.example.astro.Graha
import com.example.astro.PlanetaryPosition
import com.example.astro.VargaAndDignityEngine
import com.example.astro.VargaType
import com.example.export.ExportFormat
import com.example.ui.BilingualStrings
import com.example.ui.BilingualStrings.caps
import com.example.ui.BilingualStrings.capsIfEn
import com.example.ui.BilingualStrings.t
import com.example.ui.ChartUiState
import com.example.ui.D1ScrubberUiState
import com.example.ui.DashaSpotlightUiState
import com.example.ui.ImmutableList
import com.example.ui.ImmutableMap
import com.example.ui.ScrubberMode
import com.example.ui.emptyImmutableList
import com.example.ui.emptyImmutableMap
import com.example.ui.theme.LocalJyotishColors
import com.example.ui.theme.grahaPillPalette
import androidx.compose.foundation.layout.PaddingValues
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pre-allocated Stroke/PathEffect/CornerRadius cache so zero objects are allocated
 * inside onDraw / drawBehind / drawWithContent during 120 FPS flings.
 */
@Immutable
private data class ChartDrawCache(
    val cellBorderStroke: Stroke,
    val lagnaStrokeWidthPx: Float,
    val drishtiInsetPx: Float,
    val drishtiCornerRadius: CornerRadius,
    val drishtiSourceStroke: Stroke,
    val drishtiTargetStroke: Stroke,
    val transitCornerRadius: CornerRadius,
    val transitDashedStroke: Stroke
)

@Composable
fun SouthIndianChartCard(
    state: ChartUiState,
    activeDrishtiGraha: Graha?,
    dashaSpotlight: DashaSpotlightUiState,
    scrubberState: D1ScrubberUiState,
    overlayTransitsOnChart: Boolean,
    overlayByRasi: ImmutableMap<Int, ImmutableList<PlanetaryPosition>>,
    lang: AppLanguage,
    onSelectVarga: (VargaType) -> Unit,
    onToggleDrishti: (Graha) -> Unit,
    onClearDrishti: () -> Unit,
    onClearDashaSpotlight: () -> Unit,
    onToggleScrubber: () -> Unit,
    onScrubberModeChange: (ScrubberMode) -> Unit,
    onBirthScrubChange: (Int) -> Unit,
    onBirthScrubStep: (Int) -> Unit,
    onBirthScrubReset: () -> Unit,
    onBirthScrubApply: () -> Unit,
    onTransitScrubChange: (Int) -> Unit,
    onTransitScrubStep: (Int) -> Unit,
    onTransitScrubToday: () -> Unit,
    onOpenSavedProfiles: () -> Unit,
    onShareChart: () -> Unit,
    onRequestExport: (ExportFormat) -> Unit
) {
    val colors = LocalJyotishColors.current
    val density = LocalDensity.current
    var showVargaMenu by remember { mutableStateOf(false) }

    // Cached draw primitives (zero allocations per frame)
    val drawCache = remember(density) {
        with(density) {
            val drishtiDash = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
            val transitDash = PathEffect.dashPathEffect(floatArrayOf(5f, 3f), 0f)
            ChartDrawCache(
                cellBorderStroke = Stroke(width = 1.dp.toPx()),
                lagnaStrokeWidthPx = 1.5.dp.toPx(),
                drishtiInsetPx = 2.dp.toPx(),
                drishtiCornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                drishtiSourceStroke = Stroke(width = 2.2.dp.toPx()),
                drishtiTargetStroke = Stroke(width = 2.dp.toPx(), pathEffect = drishtiDash),
                transitCornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                transitDashedStroke = Stroke(width = 0.9.dp.toPx(), pathEffect = transitDash)
            )
        }
    }

    // Live Birth Scrubber preview overrides D1 bodies/Lagna cleanly without altering saved inputs
    val isBirthScrubPreview = state.selectedVarga == VargaType.D1 &&
        scrubberState.isExpanded &&
        scrubberState.mode == ScrubberMode.BIRTH_OFFSET &&
        scrubberState.birthOffsetSeconds != 0 &&
        scrubberState.previewLagnaRasiIndex != null

    val bodiesByRasi = if (isBirthScrubPreview) scrubberState.previewBodiesByRasi else state.vargaBodiesByRasi
    val lagnaRasiIndex = if (isBirthScrubPreview) scrubberState.previewLagnaRasiIndex!! else state.vargaLagnaRasiIndex

    // D1-only Gochara transit overlay (uses scrubbed transit map when Transit Motion scrubber is active)
    val isTransitScrubActive = state.selectedVarga == VargaType.D1 &&
        scrubberState.isExpanded &&
        scrubberState.mode == ScrubberMode.TRANSIT_MOTION &&
        scrubberState.scrubbedOverlayByRasi.map.isNotEmpty()
    val transitsByRasi: ImmutableMap<Int, ImmutableList<PlanetaryPosition>> = when {
        state.selectedVarga != VargaType.D1 -> emptyImmutableMap()
        isTransitScrubActive -> scrubberState.scrubbedOverlayByRasi
        overlayTransitsOnChart -> overlayByRasi
        else -> emptyImmutableMap()
    }
    val emptyPosList = remember { emptyImmutableList<PlanetaryPosition>() }

    // D1-only Drishti & Active Dasha Spotlight (mutually exclusive)
    val activeDrishti = if (state.selectedVarga == VargaType.D1) activeDrishtiGraha else null
    val activeSpotlight = if (state.selectedVarga == VargaType.D1 && activeDrishti == null && dashaSpotlight.isEnabled) {
        dashaSpotlight
    } else {
        null
    }
    val drishtiSourceRasi = remember(activeDrishti, state.chart) {
        activeDrishti?.let { state.chart.byGraha[it]?.rasiIndex }
    }
    val drishtiTargetRasis = remember(activeDrishti, drishtiSourceRasi) {
        if (activeDrishti != null && drishtiSourceRasi != null) {
            VargaAndDignityEngine.aspectedRasis(activeDrishti, drishtiSourceRasi)
        } else {
            emptySet()
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Active Profile Name Banner (Montserrat ExtraBold)
            if (!state.activeProfileName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.accentGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.accentGold.copy(alpha = 0.48f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Active Profile",
                            tint = colors.accentGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = state.activeProfileName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Chart Header Action Bar: Varga Selector + Saved Charts + Share + PNG + PDF
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.accentIndigo.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.accentIndigo.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .testTag("varga_dropdown")
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showVargaMenu = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.selectedVarga.title(lang),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Select Divisional Chart",
                                tint = colors.accentIndigo,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showVargaMenu,
                        onDismissRequest = { showVargaMenu = false },
                        containerColor = colors.card,
                        modifier = Modifier.height(340.dp)
                    ) {
                        VargaType.entries.forEach { v ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = v.title(lang),
                                        fontWeight = if (v == state.selectedVarga) FontWeight.Bold else FontWeight.Normal,
                                        color = if (v == state.selectedVarga) colors.accentGold else colors.textPrimary
                                    )
                                },
                                onClick = {
                                    showVargaMenu = false
                                    onSelectVarga(v)
                                }
                            )
                        }
                    }
                }

                // Compact D1 Time-Scrubber toggle chip (collapsed by default; active on D1)
                ChartHeaderActionChip(
                    icon = Icons.Default.Timer,
                    label = t(lang, "SCRUB", "நேர நகர்வு"),
                    testTag = "d1_scrub_toggle_button",
                    isActive = scrubberState.isExpanded && state.selectedVarga == VargaType.D1,
                    onClick = onToggleScrubber
                )

                ChartHeaderActionChip(
                    icon = Icons.Default.Bookmark,
                    label = t(lang, "Saved", "சேமித்தவை") +
                        if (state.savedProfiles.isNotEmpty()) " (${state.savedProfiles.size})" else "",
                    testTag = "saved_charts_button",
                    onClick = onOpenSavedProfiles
                )

                ChartHeaderActionChip(
                    icon = Icons.Default.Share,
                    label = t(lang, "Share", "பகிர்"),
                    testTag = "share_chart_button",
                    onClick = onShareChart
                )

                ChartHeaderActionChip(
                    icon = Icons.Default.Image,
                    label = t(lang, "Export PNG", "PNG"),
                    testTag = "export_png_button",
                    isLoading = state.isExporting,
                    onClick = { onRequestExport(ExportFormat.PNG) }
                )

                ChartHeaderActionChip(
                    icon = Icons.Default.PictureAsPdf,
                    label = t(lang, "Export PDF", "PDF"),
                    testTag = "export_pdf_button",
                    isLoading = state.isExporting,
                    onClick = { onRequestExport(ExportFormat.PDF) }
                )
            }

            // Collapsible Zero-Lag D1 Live Time-Scrubber Panel directly above D1 Chart
            if (scrubberState.isExpanded && state.selectedVarga == VargaType.D1) {
                D1TimeScrubberPanel(
                    state = scrubberState,
                    lang = lang,
                    onModeChange = onScrubberModeChange,
                    onBirthScrubChange = onBirthScrubChange,
                    onBirthScrubStep = onBirthScrubStep,
                    onBirthScrubReset = onBirthScrubReset,
                    onBirthScrubApply = onBirthScrubApply,
                    onTransitScrubChange = onTransitScrubChange,
                    onTransitScrubStep = onTransitScrubStep,
                    onTransitScrubToday = onTransitScrubToday
                )
            }

            // Strict 1:1 Square South Indian 4x4 Fixed Clockwise Rasi Grid (capped at 460.dp & GPU-cached)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .graphicsLayer()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, colors.accentGold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    .background(colors.background)
                    .testTag("south_indian_rasi_grid")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Row 0: Pisces(11), Aries(0), Taurus(1), Gemini(2)
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (col in 0..3) {
                            val rasiIdx = AstroConstants.SOUTH_INDIAN_GRID[0][col]
                            key(rasiIdx) {
                                RasiCell(
                                    rasiIndex = rasiIdx,
                                    bodies = bodiesByRasi[rasiIdx] ?: emptyPosList,
                                    transitBodies = transitsByRasi[rasiIdx] ?: emptyPosList,
                                    isLagna = rasiIdx == lagnaRasiIndex,
                                    activeDrishti = activeDrishti,
                                    activeSpotlight = activeSpotlight,
                                    isDrishtiSource = drishtiSourceRasi == rasiIdx,
                                    isDrishtiTarget = rasiIdx in drishtiTargetRasis,
                                    drawCache = drawCache,
                                    lang = lang,
                                    onTapGraha = onToggleDrishti,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }
                    }

                    // Middle 2 Rows: Col 0 (Aquarius 10, Capricorn 9) | Center 2x2 Courtyard | Col 3 (Cancer 3, Leo 4)
                    Row(modifier = Modifier.weight(2f).fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            RasiCell(
                                rasiIndex = 10,
                                bodies = bodiesByRasi[10] ?: emptyPosList,
                                transitBodies = transitsByRasi[10] ?: emptyPosList,
                                isLagna = 10 == lagnaRasiIndex,
                                activeDrishti = activeDrishti,
                                activeSpotlight = activeSpotlight,
                                isDrishtiSource = drishtiSourceRasi == 10,
                                isDrishtiTarget = 10 in drishtiTargetRasis,
                                drawCache = drawCache,
                                lang = lang,
                                onTapGraha = onToggleDrishti,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                            RasiCell(
                                rasiIndex = 9,
                                bodies = bodiesByRasi[9] ?: emptyPosList,
                                transitBodies = transitsByRasi[9] ?: emptyPosList,
                                isLagna = 9 == lagnaRasiIndex,
                                activeDrishti = activeDrishti,
                                activeSpotlight = activeSpotlight,
                                isDrishtiSource = drishtiSourceRasi == 9,
                                isDrishtiTarget = 9 in drishtiTargetRasis,
                                drawCache = drawCache,
                                lang = lang,
                                onTapGraha = onToggleDrishti,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }

                        // Center 2x2 Courtyard (Zero-Resize Floating Drishti OR Dasha Spotlight Indicator)
                        val hasTopFloatingPill = activeDrishti != null || activeSpotlight != null
                        Box(
                            modifier = Modifier
                                .weight(2f)
                                .fillMaxHeight()
                                .background(colors.elevated.copy(alpha = 0.65f))
                                .border(0.5.dp, colors.border)
                                .clickable(enabled = hasTopFloatingPill) {
                                    if (activeDrishti != null) onClearDrishti() else onClearDashaSpotlight()
                                }
                                .padding(8.dp)
                                .testTag("chart_center_courtyard")
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = state.selectedVarga.title(lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.accentGold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.alpha(if (hasTopFloatingPill) 0f else 1f)
                                )
                                Text(
                                    text = if (isBirthScrubPreview && scrubberState.previewDateTimeText.isNotEmpty()) {
                                        scrubberState.previewDateTimeText
                                    } else {
                                        state.courtyardDateTimeText
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = if (isBirthScrubPreview) colors.accentGold else colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.accentGold.copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                                    border = BorderStroke(0.8.dp, colors.accentGold.copy(alpha = 0.5f)),
                                    modifier = Modifier.testTag("courtyard_age_badge")
                                ) {
                                    Text(
                                        text = state.ageBadge(lang),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            lineHeight = 11.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = colors.accentGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                    )
                                }
                                Text(
                                    text = "${state.utcOffsetDisplayText} • ${state.cityName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = state.courtyardCoordsText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (lang == AppLanguage.TA) state.ayanamsa.taShort else state.ayanamsa.enShort,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentIndigo,
                                    fontWeight = FontWeight.Bold
                                )
                                if (state.selectedVarga == VargaType.D1 && !hasTopFloatingPill) {
                                    Text(
                                        text = t(lang, "Tap a Graha for Drishti", "பார்வைக்கு கிரகத்தைத் தொடவும்"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary.copy(alpha = 0.72f),
                                        fontSize = 9.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            // Floating Zero-Resize Top Pill: Drishti
                            androidx.compose.animation.AnimatedVisibility(
                                visible = activeDrishti != null,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier.align(Alignment.TopCenter)
                            ) {
                                activeDrishti?.let { g ->
                                    val pillPal = grahaPillPalette(g, colors.isDark)
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.card,
                                        border = BorderStroke(1.2.dp, pillPal.border),
                                        shadowElevation = 3.dp,
                                        modifier = Modifier
                                            .testTag("drishti_clear_pill")
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable(onClick = onClearDrishti)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${g.displayName(lang)} ${t(lang, "Drishti", "பார்வை")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = pillPal.content,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "|",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.border
                                            )
                                            Text(
                                                text = t(lang, "Clear", "நீக்கு"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textSecondary
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear Drishti",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Floating Zero-Resize Top Pill: D1 Active Dasha Spotlight (MD-BD Axis Relation)
                            androidx.compose.animation.AnimatedVisibility(
                                visible = activeSpotlight != null,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier.align(Alignment.TopCenter)
                            ) {
                                activeSpotlight?.let { spot ->
                                    val relCol = Color(spot.relationColorHex)
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.card,
                                        border = BorderStroke(1.2.dp, relCol.copy(alpha = 0.85f)),
                                        shadowElevation = 3.dp,
                                        modifier = Modifier
                                            .testTag("dasha_spotlight_courtyard_pill")
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable(onClick = onClearDashaSpotlight)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = spot.relationLabel(lang),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.5.sp,
                                                    letterSpacing = if (lang == AppLanguage.EN) 0.5.sp else 0.sp
                                                ),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = relCol,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear Dasha Spotlight",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Right Column (Cancer 3 on top, Leo 4 on bottom)
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            RasiCell(
                                rasiIndex = 3,
                                bodies = bodiesByRasi[3] ?: emptyPosList,
                                transitBodies = transitsByRasi[3] ?: emptyPosList,
                                isLagna = 3 == lagnaRasiIndex,
                                activeDrishti = activeDrishti,
                                activeSpotlight = activeSpotlight,
                                isDrishtiSource = drishtiSourceRasi == 3,
                                isDrishtiTarget = 3 in drishtiTargetRasis,
                                drawCache = drawCache,
                                lang = lang,
                                onTapGraha = onToggleDrishti,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                            RasiCell(
                                rasiIndex = 4,
                                bodies = bodiesByRasi[4] ?: emptyPosList,
                                transitBodies = transitsByRasi[4] ?: emptyPosList,
                                isLagna = 4 == lagnaRasiIndex,
                                activeDrishti = activeDrishti,
                                activeSpotlight = activeSpotlight,
                                isDrishtiSource = drishtiSourceRasi == 4,
                                isDrishtiTarget = 4 in drishtiTargetRasis,
                                drawCache = drawCache,
                                lang = lang,
                                onTapGraha = onToggleDrishti,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }
                    }

                    // Row 3 (Bottom L->R): Sagittarius(8), Scorpio(7), Libra(6), Virgo(5)
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (col in 0..3) {
                            val rasiIdx = AstroConstants.SOUTH_INDIAN_GRID[3][col]
                            key(rasiIdx) {
                                RasiCell(
                                    rasiIndex = rasiIdx,
                                    bodies = bodiesByRasi[rasiIdx] ?: emptyPosList,
                                    transitBodies = transitsByRasi[rasiIdx] ?: emptyPosList,
                                    isLagna = rasiIdx == lagnaRasiIndex,
                                    activeDrishti = activeDrishti,
                                    activeSpotlight = activeSpotlight,
                                    isDrishtiSource = drishtiSourceRasi == rasiIdx,
                                    isDrishtiTarget = rasiIdx in drishtiTargetRasis,
                                    drawCache = drawCache,
                                    lang = lang,
                                    onTapGraha = onToggleDrishti,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun D1TimeScrubberPanel(
    state: D1ScrubberUiState,
    lang: AppLanguage,
    onModeChange: (ScrubberMode) -> Unit,
    onBirthScrubChange: (Int) -> Unit,
    onBirthScrubStep: (Int) -> Unit,
    onBirthScrubReset: () -> Unit,
    onBirthScrubApply: () -> Unit,
    onTransitScrubChange: (Int) -> Unit,
    onTransitScrubStep: (Int) -> Unit,
    onTransitScrubToday: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val capsSpacing = if (lang == AppLanguage.EN) 0.75.sp else 0.sp

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.elevated,
        border = BorderStroke(1.dp, colors.accentGold.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("d1_scrubber_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Sub-mode segmented switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScrubberModeTab(
                    label = t(lang, "BIRTH (±30 MIN)", "பிறப்பு (±30 நிமி)"),
                    selected = state.mode == ScrubberMode.BIRTH_OFFSET,
                    testTag = "scrubber_mode_birth",
                    onClick = { onModeChange(ScrubberMode.BIRTH_OFFSET) },
                    modifier = Modifier.weight(1f)
                )
                ScrubberModeTab(
                    label = t(lang, "TRANSIT MOTION", "கோச்சார நகர்வு"),
                    selected = state.mode == ScrubberMode.TRANSIT_MOTION,
                    testTag = "scrubber_mode_transit",
                    onClick = { onModeChange(ScrubberMode.TRANSIT_MOTION) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (state.mode == ScrubberMode.BIRTH_OFFSET) {
                val sign = if (state.birthOffsetSeconds >= 0) "+" else "-"
                val absSec = abs(state.birthOffsetSeconds)
                val mins = absSec / 60
                val secs = absSec % 60
                val offsetLabel = if (state.birthOffsetSeconds == 0) {
                    "0m 00s"
                } else {
                    "$sign${mins}m %02ds".format(secs)
                }

                // Live readout + Lagna Sign Change Flash Badge
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${t(lang, "Offset", "மாற்றம்")}: $offsetLabel",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.accentGold
                    )
                    if (state.previewLagnaText(lang).isNotEmpty()) {
                        Text(
                            text = "• ${t(lang, "Lagna", "லக்னம்")}: ${state.previewLagnaText(lang)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                    if (state.lagnaSignChanged) {
                        val alertRed = Color(0xFFEF4444)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = alertRed.copy(alpha = if (colors.isDark) 0.22f else 0.14f),
                            border = BorderStroke(1.dp, alertRed),
                            modifier = Modifier.testTag("scrubber_lagna_change_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = alertRed,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = caps(lang, "Lagna Sign Change", "லக்ன ராசி மாற்றம்"),
                                    fontSize = 9.sp,
                                    letterSpacing = capsSpacing,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = alertRed,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                if (state.previewMoonText(lang).isNotEmpty()) {
                    Text(
                        text = "${t(lang, "Moon", "சந்திரன்")}: ${state.previewMoonText(lang)}  •  ${t(lang, "Bal", "இருப்பு")}: ${state.previewDashaBal(lang)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Slider(
                    value = state.birthOffsetSeconds.toFloat(),
                    onValueChange = { onBirthScrubChange(it.roundToInt()) },
                    valueRange = -1800f..1800f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accentGold,
                        activeTrackColor = colors.accentGold,
                        inactiveTrackColor = colors.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .testTag("birth_scrub_slider")
                )

                // Stepper Pills + Reset / Apply
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ScrubberStepPill("-1m", "scrub_minus_1m") { onBirthScrubStep(-60) }
                    ScrubberStepPill("-10s", "scrub_minus_10s") { onBirthScrubStep(-10) }
                    ScrubberStepPill("+10s", "scrub_plus_10s") { onBirthScrubStep(10) }
                    ScrubberStepPill("+1m", "scrub_plus_1m") { onBirthScrubStep(60) }
                    ScrubberStepPill(t(lang, "RESET", "மீட்டமை"), "scrub_birth_reset") { onBirthScrubReset() }
                    Button(
                        onClick = onBirthScrubApply,
                        enabled = state.birthOffsetSeconds != 0,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentGold),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("scrub_birth_apply")
                    ) {
                        Text(
                            text = caps(lang, "Apply", "பயன்படுத்து"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.onAccentPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            } else {
                // Sub-mode 2: Transit Motion (±5 Years)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${t(lang, "Transit Date", "கோச்சார தேதி")}: ${state.transitDateText.ifEmpty { "Today" }}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.accentIndigo
                    )
                    if (state.hasExactHit && state.exactHit(lang) != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.accentGold.copy(alpha = if (colors.isDark) 0.22f else 0.16f),
                            border = BorderStroke(1.dp, colors.accentGold),
                            modifier = Modifier.testTag("scrubber_exact_hit_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.accentGold,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "${t(lang, "±1° EXACT HIT", "±1° துல்லிய சந்திப்பு")}: ${state.exactHit(lang)}",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.accentGold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Slider(
                    value = state.transitOffsetDays.toFloat(),
                    onValueChange = { onTransitScrubChange(it.roundToInt()) },
                    valueRange = -1825f..1825f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accentIndigo,
                        activeTrackColor = colors.accentIndigo,
                        inactiveTrackColor = colors.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .testTag("transit_scrub_slider")
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ScrubberStepPill("-1M", "scrub_transit_minus_1m") { onTransitScrubStep(-30) }
                    ScrubberStepPill("-1D", "scrub_transit_minus_1d") { onTransitScrubStep(-1) }
                    ScrubberStepPill(t(lang, "TODAY", "இன்று"), "scrub_transit_today") { onTransitScrubToday() }
                    ScrubberStepPill("+1D", "scrub_transit_plus_1d") { onTransitScrubStep(1) }
                    ScrubberStepPill("+1M", "scrub_transit_plus_1m") { onTransitScrubStep(30) }
                }
            }
        }
    }
}

@Composable
private fun ScrubberModeTab(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) colors.accentGold else colors.card,
        border = BorderStroke(0.9.dp, if (selected) colors.accentGold else colors.border),
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = if (selected) colors.onAccentPrimary else colors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ScrubberStepPill(
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = LocalJyotishColors.current
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = colors.card,
        border = BorderStroke(0.9.dp, colors.border),
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RasiCell(
    rasiIndex: Int,
    bodies: ImmutableList<PlanetaryPosition>,
    transitBodies: ImmutableList<PlanetaryPosition>,
    isLagna: Boolean,
    activeDrishti: Graha?,
    activeSpotlight: DashaSpotlightUiState?,
    isDrishtiSource: Boolean,
    isDrishtiTarget: Boolean,
    drawCache: ChartDrawCache,
    lang: AppLanguage,
    onTapGraha: (Graha) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    val drishtiColor = activeDrishti?.let { Color(it.badgeColorHex) } ?: colors.accentGold
    val isDimmed = activeDrishti != null && !isDrishtiSource && !isDrishtiTarget

    val isMdOwned = activeSpotlight != null && rasiIndex in activeSpotlight.mdOwnedRasis.set
    val isBdOwned = activeSpotlight != null && rasiIndex in activeSpotlight.bdOwnedRasis.set

    val cellBg = when {
        isDrishtiSource -> drishtiColor.copy(alpha = if (colors.isDark) 0.16f else 0.12f)
        isDrishtiTarget -> drishtiColor.copy(alpha = if (colors.isDark) 0.11f else 0.08f)
        isMdOwned -> colors.accentGold.copy(alpha = if (colors.isDark) 0.10f else 0.06f)
        isBdOwned -> colors.accentIndigo.copy(alpha = if (colors.isDark) 0.10f else 0.06f)
        else -> colors.card
    }

    Box(
        modifier = modifier
            .background(cellBg)
            .alpha(if (isDimmed) 0.7f else 1f)
            .drawBehind {
                drawRect(
                    color = colors.border,
                    style = drawCache.cellBorderStroke
                )
                if (isLagna) {
                    val d1 = size.minDimension * 0.22f
                    val d2 = size.minDimension * 0.34f
                    drawLine(colors.lagnaStroke, Offset(0f, d1), Offset(d1, 0f), strokeWidth = drawCache.lagnaStrokeWidthPx)
                    drawLine(colors.lagnaStroke, Offset(0f, d2), Offset(d2, 0f), strokeWidth = drawCache.lagnaStrokeWidthPx)
                }
            }
            .drawWithContent {
                drawContent()
                if (isDrishtiSource || isDrishtiTarget) {
                    val inset = drawCache.drishtiInsetPx
                    drawRoundRect(
                        color = drishtiColor,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = drawCache.drishtiCornerRadius,
                        style = if (isDrishtiSource) drawCache.drishtiSourceStroke else drawCache.drishtiTargetStroke
                    )
                }
            }
            .padding(3.dp)
    ) {
        // Subtle corner indicator dots/tags for Rasis owned by MD and BD lords when D1 Spotlight is ON
        if (isMdOwned || isBdOwned) {
            Row(
                modifier = Modifier.align(Alignment.BottomStart),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isMdOwned) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.accentGold)
                    )
                }
                if (isBdOwned) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.accentIndigo)
                    )
                }
            }
        }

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
            count <= 1 -> 12.sp
            count == 2 -> 10.5.sp
            count <= 4 -> 9.sp
            else -> 8.sp
        }
        val hPad = when {
            count <= 1 -> 7.dp
            count == 2 -> 5.dp
            else -> 3.5.dp
        }
        val vPad = when {
            count <= 1 -> 4.dp
            count == 2 -> 2.5.dp
            else -> 1.5.dp
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                ) {
                    bodies.items.forEach { pos ->
                        key(pos.graha) {
                            val pal = grahaPillPalette(pos.graha, colors.isDark)
                            val isSelectedDrishti = activeDrishti == pos.graha

                            val spotTag = if (activeSpotlight != null) {
                                buildList(3) {
                                    if (activeSpotlight.mdLord == pos.graha) add(t(lang, "MD", "த"))
                                    if (activeSpotlight.bdLord == pos.graha) add(t(lang, "BD", "பு"))
                                    if (activeSpotlight.adLord == pos.graha) add(t(lang, "AD", "அ"))
                                }.joinToString("·").takeIf { it.isNotEmpty() }
                            } else {
                                null
                            }
                            val isSpotlightParticipant = spotTag != null
                            val pillAlpha = if (activeSpotlight != null && !isSpotlightParticipant) 0.38f else 1f
                            val spotGlowColor = when {
                                activeSpotlight?.mdLord == pos.graha -> colors.accentGold
                                activeSpotlight?.bdLord == pos.graha -> colors.accentIndigo
                                else -> Color(0xFF10B981)
                            }

                            val label = pos.graha.shortLabel(lang) +
                                if (pos.isRetrograde) BilingualStrings.retroShort(lang) else ""
                            Box(
                                modifier = Modifier
                                    .alpha(pillAlpha)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        when {
                                            isSelectedDrishti -> Color(pos.graha.badgeColorHex)
                                            isSpotlightParticipant -> spotGlowColor.copy(alpha = if (colors.isDark) 0.28f else 0.18f)
                                            else -> pal.container
                                        }
                                    )
                                    .border(
                                        width = when {
                                            isSpotlightParticipant -> 1.5.dp
                                            isSelectedDrishti -> 1.2.dp
                                            else -> 0.8.dp
                                        },
                                        color = if (isSpotlightParticipant) spotGlowColor else pal.border,
                                        shape = RoundedCornerShape(5.dp)
                                    )
                                    .clickable(enabled = pos.graha.isPhysicalDrishti) {
                                        onTapGraha(pos.graha)
                                    }
                                    .padding(horizontal = hPad, vertical = vPad)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = fontSize,
                                            lineHeight = (fontSize.value + 1.5f).sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isSelectedDrishti) Color.White else pal.content,
                                        maxLines = 1
                                    )
                                    if (spotTag != null) {
                                        Text(
                                            text = spotTag,
                                            fontSize = 7.sp,
                                            lineHeight = 8.sp,
                                            fontWeight = FontWeight.Black,
                                            color = spotGlowColor,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (transitBodies.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    transitBodies.items.forEach { tPos ->
                        key(tPos.graha) {
                            val tCol = Color(tPos.graha.badgeColorHex)
                            val tStrokeCol = tCol.copy(alpha = 0.85f)
                            Box(
                                modifier = Modifier
                                    .drawBehind {
                                        drawRoundRect(
                                            color = tStrokeCol,
                                            cornerRadius = drawCache.transitCornerRadius,
                                            style = drawCache.transitDashedStroke
                                        )
                                    }
                                    .padding(horizontal = 3.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = tPos.graha.transitLabel(lang),
                                    fontSize = 7.sp,
                                    lineHeight = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tCol,
                                    maxLines = 1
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
private fun ChartHeaderActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    isLoading: Boolean = false,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalJyotishColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isActive) colors.accentGold else colors.elevated,
        border = BorderStroke(1.dp, if (isActive) colors.accentGold else colors.border),
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = !isLoading, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = if (isActive) colors.onAccentPrimary else colors.accentGold
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isActive) colors.onAccentPrimary else colors.accentGold,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isActive) colors.onAccentPrimary else colors.textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

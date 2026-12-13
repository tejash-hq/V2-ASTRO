package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.astro.AstroConstants
import com.example.data.ComputedStudyChartCard
import com.example.data.StudyCategory
import com.example.data.StudyChartRecord
import com.example.ui.BilingualStrings.caps
import com.example.ui.BilingualStrings.t
import com.example.ui.StudyChartsUiState
import com.example.ui.theme.LocalJyotishColors
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.NotoSansTamilFontFamily
import java.util.Locale

private val RoddenGold = Color(0xFFF59E0B)

/**
 * Sleek Active Study Chart Banner displayed at the top of Mode 1 (Birth Chart) whenever a
 * Rodden AA Study Chart is loaded, providing a 1-tap return to the exact Study List state.
 */
@Composable
fun ActiveStudyChartBanner(
    record: StudyChartRecord,
    lang: AppLanguage,
    onReturnToStudyList: () -> Unit,
    onClearStudyChart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    val titleFamily = if (lang == AppLanguage.TA) NotoSansTamilFontFamily else MontserratFontFamily
    val capsSpacing = if (lang == AppLanguage.EN) 0.75.sp else 0.sp
    val displayTitle = if (lang == AppLanguage.TA) {
        "ஆராய்ச்சி ஜாதகம்: ${record.nameTa}"
    } else {
        "STUDY CHART: ${record.nameEn.uppercase(Locale.ROOT)}"
    }
    val utcBadgeLabel = "UTC${record.offsetLabel}"

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.accentGold.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
        border = BorderStroke(1.2.dp, colors.accentGold.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("active_study_chart_banner")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val isCompactWidth = maxWidth < 460.dp
            if (isCompactWidth) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudyBannerIdentityRow(
                        displayTitle = displayTitle,
                        roddenRating = record.roddenRating,
                        utcBadgeLabel = utcBadgeLabel,
                        titleFamily = titleFamily,
                        capsSpacing = capsSpacing
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ReturnToStudyListPill(
                            lang = lang,
                            onClick = onReturnToStudyList
                        )
                        ClearStudyChartPill(
                            lang = lang,
                            onClick = onClearStudyChart
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StudyBannerIdentityRow(
                        displayTitle = displayTitle,
                        roddenRating = record.roddenRating,
                        utcBadgeLabel = utcBadgeLabel,
                        titleFamily = titleFamily,
                        capsSpacing = capsSpacing,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ReturnToStudyListPill(
                            lang = lang,
                            onClick = onReturnToStudyList
                        )
                        ClearStudyChartPill(
                            lang = lang,
                            onClick = onClearStudyChart
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyBannerIdentityRow(
    displayTitle: String,
    roddenRating: String,
    utcBadgeLabel: String,
    titleFamily: androidx.compose.ui.text.font.FontFamily,
    capsSpacing: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = colors.accentGold,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = titleFamily,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = capsSpacing
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RoddenAaPill(rating = roddenRating)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.card.copy(alpha = if (colors.isDark) 0.65f else 0.85f),
                border = BorderStroke(1.dp, colors.border)
            ) {
                Text(
                    text = utcBadgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun ReturnToStudyListPill(
    lang: AppLanguage,
    onClick: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val titleFamily = if (lang == AppLanguage.TA) NotoSansTamilFontFamily else MontserratFontFamily
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.accentGold,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag("return_to_study_list_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = colors.onAccentPrimary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = t(lang, "STUDY LIST", "பட்டியல்"),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = titleFamily,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = if (lang == AppLanguage.EN) 0.6.sp else 0.sp
                ),
                color = colors.onAccentPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ClearStudyChartPill(
    lang: AppLanguage,
    onClick: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val titleFamily = if (lang == AppLanguage.TA) NotoSansTamilFontFamily else MontserratFontFamily
    val clearAccent = MaterialTheme.colorScheme.error
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = clearAccent.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
        border = BorderStroke(1.dp, clearAccent.copy(alpha = 0.65f)),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag("clear_study_chart_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = t(lang, "Clear study chart", "ஆராய்ச்சி ஜாதகத்தை நீக்கு"),
                tint = clearAccent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = t(lang, "CLEAR", "நீக்கு"),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = titleFamily,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = if (lang == AppLanguage.EN) 0.6.sp else 0.sp
                ),
                color = clearAccent,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Top Filter & Search Header Card for Drawer Screen #5: STUDY CHARTS.
 */
@Composable
fun StudyChartsFilterHeaderCard(
    state: StudyChartsUiState,
    lang: AppLanguage,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (StudyCategory?) -> Unit,
    onSelectLagna: (Int?) -> Unit,
    onClearFilters: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val titleFamily = if (lang == AppLanguage.TA) NotoSansTamilFontFamily else MontserratFontFamily
    val capsSpacing = if (lang == AppLanguage.EN) 0.9.sp else 0.sp
    var showLagnaMenu by remember { mutableStateOf(false) }

    val totalCount = if (state.allCards.isNotEmpty()) state.allCards.size else 36
    val filteredCount = state.filteredCards.size
    val hasActiveFilter = state.searchQuery.isNotBlank() ||
        state.selectedCategory != null ||
        state.selectedLagnaRasiIndex != null

    val categoryCounts = remember(state.allCards) {
        StudyCategory.entries.associateWith { cat ->
            state.allCards.items.count { it.record.category == cat }
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("study_charts_header_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Title + Verified Count Pill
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
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = colors.accentGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = caps(lang, "Study Charts", "ஆராய்ச்சி ஜாதகங்கள்"),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = titleFamily,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = capsSpacing
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                RoddenAaPill(
                    rating = "AA • $totalCount"
                )
            }

            Text(
                text = t(
                    lang,
                    "Verified Rodden AA horoscopes with locked historical LMT/UTC offsets for Parashari study.",
                    "துல்லியமான வரலாற்று LMT/UTC நேரங்களுடன் சரிபார்க்கப்பட்ட 36 Rodden AA பிரபல ஜாதகங்கள்."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            // Instant Search Bar
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = t(
                            lang,
                            "Search name, city, Lagna, Moon, Star, planets…",
                            "பெயர், ஊர், லக்னம், ராசி, நட்சத்திரம், கிரகம் தேடு…"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = colors.accentGold,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.testTag("study_charts_search_clear")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = t(lang, "Clear search", "தேடலை அழி"),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentGold,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("study_charts_search_input")
            )

            // Horizontally Scrollable Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudyCategoryChip(
                    label = "${t(lang, "ALL", "அனைத்தும்")} ($totalCount)",
                    selected = state.selectedCategory == null,
                    accentColor = colors.accentGold,
                    testTag = "study_cat_all",
                    onClick = { onSelectCategory(null) }
                )
                StudyCategory.entries.forEach { cat ->
                    val count = categoryCounts[cat] ?: 0
                    val countSuffix = if (count > 0) " ($count)" else ""
                    StudyCategoryChip(
                        label = "${cat.label(lang)}$countSuffix",
                        selected = state.selectedCategory == cat,
                        accentColor = Color(cat.accentHex),
                        testTag = "study_cat_${cat.id}",
                        onClick = {
                            onSelectCategory(if (state.selectedCategory == cat) null else cat)
                        }
                    )
                }
            }

            // Compact FILTER BY LAGNA Dropdown + Result Counter / Clear
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box {
                    val selectedRasi = state.selectedLagnaRasiIndex?.let { AstroConstants.RASIS.getOrNull(it) }
                    val lagnaChipLabel = if (selectedRasi != null) {
                        "${t(lang, "LAGNA", "லக்னம்")}: ${selectedRasi.name(lang).uppercase(Locale.ROOT)}"
                    } else {
                        t(lang, "FILTER BY LAGNA: ALL", "லக்னம்: அனைத்தும்")
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selectedRasi != null) {
                            colors.accentGold.copy(alpha = if (colors.isDark) 0.18f else 0.13f)
                        } else {
                            colors.elevated
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selectedRasi != null) colors.accentGold else colors.border
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showLagnaMenu = true }
                            .testTag("study_lagna_filter_dropdown")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = null,
                                tint = colors.accentGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = lagnaChipLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = titleFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = if (lang == AppLanguage.EN) 0.5.sp else 0.sp
                                ),
                                color = if (selectedRasi != null) colors.accentGold else colors.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = colors.accentGold,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showLagnaMenu,
                        onDismissRequest = { showLagnaMenu = false },
                        containerColor = colors.card,
                        modifier = Modifier.height(320.dp)
                    ) {
                        DropdownMenuItem(
                            modifier = Modifier.testTag("study_lagna_option_all"),
                            text = {
                                Text(
                                    text = t(lang, "ALL LAGNAS", "அனைத்து லக்னங்கள்"),
                                    fontWeight = if (state.selectedLagnaRasiIndex == null) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (state.selectedLagnaRasiIndex == null) colors.accentGold else colors.textPrimary
                                )
                            },
                            onClick = {
                                showLagnaMenu = false
                                onSelectLagna(null)
                            }
                        )
                        HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
                        AstroConstants.RASIS.forEach { rasi ->
                            val isSelected = state.selectedLagnaRasiIndex == rasi.index
                            DropdownMenuItem(
                                modifier = Modifier.testTag("study_lagna_option_${rasi.index}"),
                                text = {
                                    Text(
                                        text = if (lang == AppLanguage.TA) {
                                            "${rasi.taName} (${rasi.enName})"
                                        } else {
                                            "${rasi.enName} (${rasi.taName})"
                                        },
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
                                        color = if (isSelected) colors.accentGold else colors.textPrimary
                                    )
                                },
                                onClick = {
                                    showLagnaMenu = false
                                    onSelectLagna(rasi.index)
                                }
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (state.hasComputed) {
                        Text(
                            text = "$filteredCount / $totalCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (hasActiveFilter) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.elevated,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onClearFilters)
                                .testTag("study_clear_filters_button")
                        ) {
                            Text(
                                text = t(lang, "RESET", "மீட்டமை"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.accentIndigo,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyCategoryChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = LocalJyotishColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accentColor.copy(alpha = if (colors.isDark) 0.22f else 0.16f) else colors.elevated,
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.9.dp,
            color = if (selected) accentColor else colors.border
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (selected) accentColor else colors.textSecondary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

/**
 * Individual Study Chart Card inside the virtualized Study Charts LazyColumn.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyChartItemCard(
    card: ComputedStudyChartCard,
    lang: AppLanguage,
    onOpenChart: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val record = card.record
    val categoryColor = Color(record.category.accentHex)
    val titleFamily = if (lang == AppLanguage.TA) NotoSansTamilFontFamily else MontserratFontFamily

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenChart)
            .testTag("study_chart_card_${record.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Name + RODDEN AA Gold Pill + Category Tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = record.name(lang),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = titleFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    RoddenAaPill(rating = record.roddenRating)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = categoryColor.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                        border = BorderStroke(0.8.dp, categoryColor.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = record.category.label(lang),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = categoryColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                        )
                    }
                }
            }

            // Row 2: DOB / TOB / Locked Offset + City
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${record.formattedDobDisplay()} • ${record.formattedTobShort()} (${record.offsetLabel})",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = colors.accentGold.copy(alpha = 0.85f),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = record.city,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            // Row 3: D1 Lagna Pill + Moon Rasi / Star Pill
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.accentGold.copy(alpha = if (colors.isDark) 0.16f else 0.11f),
                    border = BorderStroke(0.9.dp, colors.accentGold.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "${t(lang, "LAGNA", "லக்னம்")}: ${card.lagnaRasi.name(lang)} ${card.lagnaDegText}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.accentGold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.accentIndigo.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
                    border = BorderStroke(0.9.dp, colors.accentIndigo.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${t(lang, "MOON", "ராசி")}: ${card.moonRasi.name(lang)} • ${card.moonNakshatra.name(lang)}-${card.moonPada}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = colors.accentIndigo,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Row 4: Lagna Influences (Occupants + Parashari Graha Drishti on D1 Lagna)
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = colors.elevated,
                border = BorderStroke(0.8.dp, colors.border.copy(alpha = 0.8f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = card.lagnaInfluences(lang),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // Row 5: Structural Note + Crisp OPEN CHART -> Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = record.note(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.accentGold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenChart)
                        .testTag("open_study_chart_${record.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = t(lang, "OPEN CHART", "ஜாதகம் திற"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = titleFamily,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (lang == AppLanguage.EN) 0.5.sp else 0.sp
                            ),
                            color = colors.onAccentPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = colors.onAccentPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StudyChartsLoadingCard(lang: AppLanguage) {
    val colors = LocalJyotishColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(
                color = colors.accentGold,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = t(
                    lang,
                    "Computing 36 Rodden AA horoscopes…",
                    "36 Rodden AA ஜாதகங்கள் கணிக்கப்படுகின்றன…"
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
fun StudyChartsEmptyResultCard(
    lang: AppLanguage,
    onClearFilters: () -> Unit
) {
    val colors = LocalJyotishColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = t(
                    lang,
                    "No Study Charts match your current filters.",
                    "தற்போதைய வடிகட்டிகளுடன் பொருந்தும் ஜாதகங்கள் இல்லை."
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textSecondary
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.accentGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, colors.accentGold),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onClearFilters)
            ) {
                Text(
                    text = t(lang, "CLEAR ALL FILTERS", "அனைத்து வடிகட்டிகளையும் நீக்கு"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.accentGold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun RoddenAaPill(rating: String) {
    val colors = LocalJyotishColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = RoddenGold.copy(alpha = if (colors.isDark) 0.18f else 0.13f),
        border = BorderStroke(0.9.dp, RoddenGold.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Verified,
                contentDescription = null,
                tint = RoddenGold,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = "RODDEN $rating",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.ExtraBold,
                color = RoddenGold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

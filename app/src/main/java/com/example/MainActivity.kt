package com.example

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.astro.AppLanguage
import com.example.astro.AppMode
import com.example.astro.PoruthamStatus
import com.example.export.ExportFormat
import com.example.ui.AppearanceUiState
import com.example.ui.JyotishViewModel
import com.example.ui.components.ActiveStudyChartBanner
import com.example.ui.components.BirthInputsCard
import com.example.ui.components.CitySearchBottomSheet
import com.example.ui.components.DashaFlatRowItem
import com.example.ui.components.ExportChoiceDialog
import com.example.ui.components.JyotishNavigationDrawerSheet
import com.example.ui.components.JyotishTopAppBar
import com.example.ui.components.MajorTransitsStrip
import com.example.ui.components.PanchangamChandrashtamaCard
import com.example.ui.components.PanchangamDailyTimingsCard
import com.example.ui.components.PanchangamDateAndCityCard
import com.example.ui.components.PanchangamFiveLimbsCard
import com.example.ui.components.PanchangamLiveHoraBannerCard
import com.example.ui.components.PlanetaryPositionsTableCard
import com.example.ui.components.PoruthamAllHarmoniousBannerCard
import com.example.ui.components.PoruthamClashCheckRow
import com.example.ui.components.PoruthamClashHeaderCard
import com.example.ui.components.PoruthamInputsSection
import com.example.ui.components.PoruthamSideBySideChartsCard
import com.example.ui.components.PoruthamSummaryAndSignaturesCard
import com.example.ui.components.PoruthamTimelineAndSandhiCard
import com.example.ui.components.SavedProfilesBottomSheet
import com.example.ui.components.SouthIndianChartCard
import com.example.ui.components.StudyChartItemCard
import com.example.ui.components.StudyChartsEmptyResultCard
import com.example.ui.components.StudyChartsFilterHeaderCard
import com.example.ui.components.StudyChartsLoadingCard
import com.example.ui.components.TimeMachineControlsCard
import com.example.ui.components.TimeMachineMatchRowItem
import com.example.ui.components.TimeMachineResultsHeaderCard
import com.example.ui.components.TimeMachineSandboxCard
import com.example.ui.components.VimshottariDashaHeaderCard
import com.example.ui.theme.LocalJyotishColors
import com.example.ui.theme.ThirukanidhaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class CityPickerTarget {
    MODE1_BIRTH,
    PANCHANGAM,
    PORUTHAM_BRIDE,
    PORUTHAM_GROOM
}

// Number of top-level LazyColumn items preceding the flattened Dasha rows in Mode 1:
// 0: birth_inputs, 1: south_indian_chart, 2: planetary_table, 3: major_transits, 4: dasha_header
private const val MODE1_DASHA_ROWS_START_INDEX = 5

class MainActivity : ComponentActivity() {

    private val viewModel: JyotishViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        intent?.data?.let { viewModel.applyDeepLink(it) }

        setContent {
            val appearance by viewModel.appearanceState.collectAsStateWithLifecycle()
            ThirukanidhaTheme(
                themePreference = appearance.themePreference,
                themePalette = appearance.themePalette,
                language = appearance.language
            ) {
                ThirukanidhaAppRoot(
                    viewModel = viewModel,
                    appearance = appearance
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.let { viewModel.applyDeepLink(it) }
    }
}

@Composable
private fun ThirukanidhaAppRoot(
    viewModel: JyotishViewModel,
    appearance: AppearanceUiState
) {
    val appMode by viewModel.appModeState.collectAsStateWithLifecycle()
    val colors = LocalJyotishColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val studyChartsListState = rememberLazyListState()

    var cityPickerTarget by remember { mutableStateOf<CityPickerTarget?>(null) }
    var showProfilesSheet by remember { mutableStateOf(false) }
    var poruthamProfilePickerForBride by remember { mutableStateOf<Boolean?>(null) }

    // Back closes navigation drawer first; otherwise returns smoothly to Mode 1 Birth Chart
    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerState.isOpen && appMode != AppMode.BIRTH_CHART) {
        viewModel.setAppMode(AppMode.BIRTH_CHART)
    }

    // Isolated snackbar & export dialog observer so Drishti/Transits/Dasha never recompose Scaffold root
    SnackbarAndExportHost(
        viewModel = viewModel,
        snackbarHostState = snackbarHostState,
        lang = appearance.language
    )

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            DrawerSheetHost(
                viewModel = viewModel,
                activeMode = appMode,
                lang = appearance.language,
                onSelectMode = { nextMode ->
                    coroutineScope.launch { drawerState.close() }
                    viewModel.setAppMode(nextMode)
                },
                onOpenSavedCharts = {
                    coroutineScope.launch { drawerState.close() }
                    showProfilesSheet = true
                }
            )
        }
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .then(if (isLandscape) Modifier.displayCutoutPadding() else Modifier),
            containerColor = colors.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding()
                )
            },
            topBar = {
                TopAppBarSection(
                    viewModel = viewModel,
                    appMode = appMode,
                    appearance = appearance,
                    onOpenDrawer = { coroutineScope.launch { drawerState.open() } }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                when (appMode) {
                    AppMode.BIRTH_CHART -> {
                        Mode1BirthChartLazyList(
                            viewModel = viewModel,
                            lang = appearance.language,
                            onOpenCitySheet = { cityPickerTarget = CityPickerTarget.MODE1_BIRTH },
                            onOpenSavedProfiles = { showProfilesSheet = true }
                        )
                    }
                    AppMode.PANCHANGAM -> {
                        Mode4PanchangamLazyList(
                            viewModel = viewModel,
                            lang = appearance.language,
                            onOpenCityPicker = { cityPickerTarget = CityPickerTarget.PANCHANGAM }
                        )
                    }
                    AppMode.TIME_MACHINE -> {
                        Mode2TimeMachineLazyList(
                            viewModel = viewModel,
                            lang = appearance.language
                        )
                    }
                    AppMode.PORUTHAM -> {
                        Mode3PoruthamLazyList(
                            viewModel = viewModel,
                            lang = appearance.language,
                            onRequestLoadProfileSheet = { isBride ->
                                poruthamProfilePickerForBride = isBride
                            },
                            onOpenCityPicker = { isBride ->
                                cityPickerTarget = if (isBride) {
                                    CityPickerTarget.PORUTHAM_BRIDE
                                } else {
                                    CityPickerTarget.PORUTHAM_GROOM
                                }
                            }
                        )
                    }
                    AppMode.STUDY_CHARTS -> {
                        Mode5StudyChartsLazyList(
                            viewModel = viewModel,
                            lang = appearance.language,
                            lazyListState = studyChartsListState
                        )
                    }
                }
            }
        }
    }

    cityPickerTarget?.let { target ->
        CitySearchSheetHost(
            viewModel = viewModel,
            target = target,
            lang = appearance.language,
            onDismiss = { cityPickerTarget = null }
        )
    }

    if (showProfilesSheet) {
        SavedProfilesSheetHost(
            viewModel = viewModel,
            lang = appearance.language,
            onDismiss = { showProfilesSheet = false }
        )
    }

    poruthamProfilePickerForBride?.let { isBride ->
        PoruthamSavedProfilePickerHost(
            viewModel = viewModel,
            isBride = isBride,
            lang = appearance.language,
            onDismiss = { poruthamProfilePickerForBride = null }
        )
    }
}

@Composable
private fun DrawerSheetHost(
    viewModel: JyotishViewModel,
    activeMode: AppMode,
    lang: AppLanguage,
    onSelectMode: (AppMode) -> Unit,
    onOpenSavedCharts: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    JyotishNavigationDrawerSheet(
        activeMode = activeMode,
        savedProfilesCount = chartState.savedProfiles.items.size,
        lang = lang,
        onSelectMode = onSelectMode,
        onOpenSavedCharts = onOpenSavedCharts
    )
}

/**
 * Mode 1: Single top-level flattened LazyColumn with virtualized Dasha rows
 * and smooth animateScrollToItem on Jump to Current Dasha & DD/MM/YYYY Go lookup.
 */
@Composable
private fun Mode1BirthChartLazyList(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    onOpenCitySheet: () -> Unit,
    onOpenSavedProfiles: () -> Unit
) {
    val dashaState by viewModel.dashaState.collectAsStateWithLifecycle()
    val lazyListState = rememberLazyListState()

    // Smoothly auto-scroll directly to the exact virtualized Dasha row index
    LaunchedEffect(dashaState.scrollToDashaIdEvent) {
        val targetId = dashaState.scrollToDashaIdEvent ?: return@LaunchedEffect
        val rowIndex = dashaState.flatVisibleRows.items.indexOfFirst { it.id == targetId }
        if (rowIndex >= 0) {
            lazyListState.animateScrollToItem(
                index = MODE1_DASHA_ROWS_START_INDEX + rowIndex,
                scrollOffset = -110
            )
        }
        viewModel.consumeScrollToDashaEvent()
    }

    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "birth_inputs", contentType = "birth_inputs") {
            BirthInputsSection(
                viewModel = viewModel,
                lang = lang,
                onOpenCitySheet = onOpenCitySheet
            )
        }

        item(key = "south_indian_chart", contentType = "south_indian_chart") {
            SouthIndianChartSection(
                viewModel = viewModel,
                lang = lang,
                onOpenSavedProfiles = onOpenSavedProfiles
            )
        }

        item(key = "planetary_table", contentType = "planetary_table") {
            PlanetaryTableSection(
                viewModel = viewModel,
                lang = lang
            )
        }

        item(key = "major_transits", contentType = "major_transits") {
            MajorTransitsSection(
                viewModel = viewModel,
                lang = lang
            )
        }

        item(key = "dasha_header", contentType = "dasha_header") {
            DashaHeaderSection(
                viewModel = viewModel,
                dashaState = dashaState,
                lang = lang
            )
        }

        // Virtualized flat Dasha hierarchy (Mahadasha -> Bhukti -> Antaram -> Sookshma -> Prana)
        items(
            items = dashaState.flatVisibleRows.items,
            key = { it.id },
            contentType = { "dasha_row" }
        ) { row ->
            DashaFlatRowItem(
                row = row,
                lang = lang,
                onToggleNode = viewModel::toggleDashaNode
            )
        }

        item(key = "bottom_spacer", contentType = "spacer") {
            Spacer(Modifier.height(20.dp))
        }
    }
}

/**
 * Drawer Screen #2: Flattened LazyColumn for Panchangam & Planetary Hora.
 */
@Composable
private fun Mode4PanchangamLazyList(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    onOpenCityPicker: () -> Unit
) {
    val panchangamState by viewModel.panchangamState.collectAsStateWithLifecycle()
    val lazyListState = rememberLazyListState()

    // Live 60-second Hora clock ticker while Panchangam screen is visible
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            viewModel.refreshPanchangamLiveClock()
        }
    }

    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "panchangam_date_city", contentType = "panchangam_date_city") {
            PanchangamDateAndCityCard(
                state = panchangamState,
                lang = lang,
                onStepDay = viewModel::stepPanchangamDay,
                onToday = viewModel::setPanchangamToday,
                onPickDate = viewModel::setPanchangamDate,
                onOpenCityPicker = onOpenCityPicker
            )
        }

        val snap = panchangamState.snapshot
        if (snap != null) {
            item(key = "panchangam_live_hora", contentType = "panchangam_live_hora") {
                PanchangamLiveHoraBannerCard(
                    snapshot = snap,
                    isExpanded = panchangamState.isHoraListExpanded,
                    lang = lang,
                    onToggleExpanded = viewModel::togglePanchangamHoraExpanded
                )
            }

            item(key = "panchangam_five_limbs", contentType = "panchangam_five_limbs") {
                PanchangamFiveLimbsCard(
                    snapshot = snap,
                    lang = lang
                )
            }

            item(key = "panchangam_daily_timings", contentType = "panchangam_daily_timings") {
                PanchangamDailyTimingsCard(
                    snapshot = snap,
                    lang = lang
                )
            }

            item(key = "panchangam_chandrashtama", contentType = "panchangam_chandrashtama") {
                PanchangamChandrashtamaCard(
                    chandrashtama = snap.chandrashtama,
                    lang = lang
                )
            }
        }

        item(key = "panchangam_bottom_spacer", contentType = "spacer") {
            Spacer(Modifier.height(20.dp))
        }
    }
}

/**
 * Mode 2: Single top-level flattened LazyColumn with virtualized Reverse Time-Machine match rows.
 */
@Composable
private fun Mode2TimeMachineLazyList(
    viewModel: JyotishViewModel,
    lang: AppLanguage
) {
    val tmState by viewModel.timeMachineState.collectAsStateWithLifecycle()
    val lazyListState = rememberLazyListState()

    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "tm_sandbox", contentType = "tm_sandbox") {
            TimeMachineSandboxCard(
                state = tmState,
                lang = lang,
                onSelectPoolGraha = viewModel::selectPoolGraha,
                onPlaceGrahaInRasi = viewModel::placeGrahaInRasi,
                onRemoveGraha = viewModel::removeSandboxGraha,
                onClearSandbox = viewModel::clearSandbox
            )
        }

        item(key = "tm_controls", contentType = "tm_controls") {
            TimeMachineControlsCard(
                state = tmState,
                lang = lang,
                onUpdateYears = viewModel::updateTimeMachineYears,
                onSelectLocation = viewModel::selectTimeMachineLocation,
                onToggleOverridePartial = viewModel::toggleTimeMachineOverridePartial,
                onStartSearch = viewModel::startTimeMachineSearch,
                onCancelSearch = viewModel::cancelTimeMachineSearch
            )
        }

        if (tmState.tmHasSearched && !tmState.tmIsSearching) {
            item(key = "tm_results_header", contentType = "tm_results_header") {
                TimeMachineResultsHeaderCard(
                    state = tmState,
                    lang = lang
                )
            }

            itemsIndexed(
                items = tmState.formattedMatches.items,
                key = { _, item -> item.key },
                contentType = { _, _ -> "tm_match_row" }
            ) { idx, item ->
                TimeMachineMatchRowItem(
                    item = item,
                    index = idx,
                    lang = lang,
                    onLoadMatch = viewModel::loadTimeMachineMatchIntoMode1
                )
            }
        }

        item(key = "tm_bottom_spacer", contentType = "spacer") {
            Spacer(Modifier.height(20.dp))
        }
    }
}

/**
 * Mode 3: Flattened, virtualized LazyColumn for Lagna & Dasha Match (Porutham).
 */
@Composable
private fun Mode3PoruthamLazyList(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    onRequestLoadProfileSheet: (Boolean) -> Unit,
    onOpenCityPicker: (Boolean) -> Unit
) {
    val poruthamState by viewModel.poruthamState.collectAsStateWithLifecycle()
    val lazyListState = rememberLazyListState()
    val nonHarmoniousChecks = remember(poruthamState.clashChecks) {
        poruthamState.clashChecks.items.filter { it.status != PoruthamStatus.HARMONIOUS }
    }

    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "porutham_inputs", contentType = "porutham_inputs") {
            PoruthamInputsSection(
                state = poruthamState,
                lang = lang,
                onRequestLoadProfileSheet = onRequestLoadProfileSheet,
                onDateSelected = viewModel::updatePoruthamDate,
                onTimeSelected = viewModel::updatePoruthamTime,
                onOpenCityPicker = onOpenCityPicker,
                onSwap = viewModel::swapPoruthamCharts,
                onUpdateStartYear = viewModel::updatePoruthamStartYear,
                onToggleSideBySide = viewModel::togglePoruthamSideBySideCharts
            )
        }

        if (poruthamState.showSideBySideCharts) {
            item(key = "porutham_side_charts", contentType = "porutham_side_charts") {
                PoruthamSideBySideChartsCard(
                    bride = poruthamState.bride,
                    groom = poruthamState.groom,
                    lang = lang
                )
            }
        }

        val analysis = poruthamState.analysis
        if (analysis != null) {
            item(key = "porutham_summary", contentType = "porutham_summary") {
                PoruthamSummaryAndSignaturesCard(
                    analysis = analysis,
                    isComputing = poruthamState.isComputing,
                    lang = lang
                )
            }

            item(key = "porutham_clash_header", contentType = "porutham_clash_header") {
                PoruthamClashHeaderCard(
                    analysis = analysis,
                    lang = lang
                )
            }

            if (nonHarmoniousChecks.isEmpty()) {
                item(key = "porutham_all_harmonious", contentType = "porutham_all_harmonious") {
                    PoruthamAllHarmoniousBannerCard(lang = lang)
                }
            } else {
                items(
                    items = nonHarmoniousChecks,
                    key = { it.id },
                    contentType = { "porutham_clash_row" }
                ) { check ->
                    PoruthamClashCheckRow(
                        check = check,
                        lang = lang
                    )
                }
            }

            item(key = "porutham_timeline", contentType = "porutham_timeline") {
                PoruthamTimelineAndSandhiCard(
                    analysis = analysis,
                    segments = poruthamState.timelineSegments,
                    asymmetricClashes = poruthamState.asymmetricClashes,
                    doubleChallenging = poruthamState.doubleChallengingWindows,
                    sandhiOverlaps = poruthamState.dashaSandhiOverlaps,
                    lang = lang
                )
            }
        }

        item(key = "porutham_bottom_spacer", contentType = "spacer") {
            Spacer(Modifier.height(20.dp))
        }
    }
}

/**
 * Drawer Screen #5: Flattened, virtualized LazyColumn for 36 Verified Rodden AA Study Charts
 * with preserved LazyListState across Mode 1 <-> Study List transitions.
 */
@Composable
private fun Mode5StudyChartsLazyList(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    lazyListState: LazyListState
) {
    val studyState by viewModel.studyChartsState.collectAsStateWithLifecycle()

    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "study_filter_header", contentType = "study_filter_header") {
            StudyChartsFilterHeaderCard(
                state = studyState,
                lang = lang,
                onSearchQueryChange = viewModel::updateStudySearchQuery,
                onSelectCategory = viewModel::selectStudyCategory,
                onSelectLagna = viewModel::selectStudyLagnaFilter,
                onClearFilters = viewModel::clearStudyFilters
            )
        }

        if (studyState.isComputing && !studyState.hasComputed) {
            item(key = "study_loading", contentType = "study_loading") {
                StudyChartsLoadingCard(lang = lang)
            }
        } else if (studyState.filteredCards.isEmpty() && studyState.hasComputed) {
            item(key = "study_empty", contentType = "study_empty") {
                StudyChartsEmptyResultCard(
                    lang = lang,
                    onClearFilters = viewModel::clearStudyFilters
                )
            }
        } else {
            items(
                items = studyState.filteredCards.items,
                key = { it.record.id },
                contentType = { "study_chart_card" }
            ) { card ->
                StudyChartItemCard(
                    card = card,
                    lang = lang,
                    onOpenChart = { viewModel.loadStudyChartIntoMode1(card.record) }
                )
            }
        }

        item(key = "study_bottom_spacer", contentType = "spacer") {
            Spacer(Modifier.height(20.dp))
        }
    }
}

// ---- Strictly Isolated Section Scopes (Zero Cascading Recompositions) ----

@Composable
private fun TopAppBarSection(
    viewModel: JyotishViewModel,
    appMode: AppMode,
    appearance: AppearanceUiState,
    onOpenDrawer: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    JyotishTopAppBar(
        appMode = appMode,
        ayanamsa = chartState.ayanamsa,
        nodeType = chartState.nodeType,
        appearance = appearance,
        onOpenDrawer = onOpenDrawer,
        onAyanamsaChange = viewModel::setAyanamsa,
        onNodeTypeChange = viewModel::setNodeType,
        onSelectPalette = viewModel::selectThemePalette,
        onToggleTheme = viewModel::toggleTheme,
        onToggleLanguage = viewModel::toggleLanguage
    )
}

@Composable
private fun BirthInputsSection(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    onOpenCitySheet: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        chartState.activeStudyChart?.let { studyRecord ->
            ActiveStudyChartBanner(
                record = studyRecord,
                lang = lang,
                onReturnToStudyList = { viewModel.setAppMode(AppMode.STUDY_CHARTS) },
                onClearStudyChart = viewModel::clearActiveStudyChart
            )
        }
        BirthInputsCard(
            state = chartState,
            lang = lang,
            onDateSelected = viewModel::updateDate,
            onTimeSelected = viewModel::updateTime,
            onNowClicked = viewModel::setNowInActiveTimezone,
            onOpenCitySheet = onOpenCitySheet,
            onCoordsEdited = viewModel::onCoordinatesEdited,
            onSelectManualUtcOffset = viewModel::selectManualUtcOffset,
            onResetAutoTimezone = viewModel::resetToAutoTimezone
        )
    }
}

@Composable
private fun SouthIndianChartSection(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    onOpenSavedProfiles: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    val activeDrishti by viewModel.drishtiState.collectAsStateWithLifecycle()
    val dashaSpotlight by viewModel.dashaSpotlightState.collectAsStateWithLifecycle()
    val overlayTransits by viewModel.overlayTransitsState.collectAsStateWithLifecycle()
    val transitsState by viewModel.transitsState.collectAsStateWithLifecycle()
    val colors = LocalJyotishColors.current
    val context = LocalContext.current

    SouthIndianChartCard(
        state = chartState,
        activeDrishtiGraha = activeDrishti,
        dashaSpotlight = dashaSpotlight,
        overlayTransitsOnChart = overlayTransits,
        overlayByRasi = transitsState.overlayByRasi,
        lang = lang,
        onSelectVarga = viewModel::selectVarga,
        onToggleDrishti = viewModel::toggleDrishti,
        onClearDrishti = viewModel::clearDrishti,
        onClearDashaSpotlight = viewModel::clearDashaSpotlight,
        onOpenSavedProfiles = onOpenSavedProfiles,
        onShareChart = {
            val summary = viewModel.buildShareSummaryText()
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Thirukanidha Jyotish Chart")
                putExtra(Intent.EXTRA_TEXT, summary)
            }
            context.startActivity(
                Intent.createChooser(
                    sendIntent,
                    context.getString(R.string.share_chart_chooser_title)
                )
            )
        },
        onRequestExport = { format: ExportFormat ->
            viewModel.requestExport(context, format, colors.isDark)
        }
    )
}

@Composable
private fun PlanetaryTableSection(
    viewModel: JyotishViewModel,
    lang: AppLanguage
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    val activeDrishti by viewModel.drishtiState.collectAsStateWithLifecycle()

    PlanetaryPositionsTableCard(
        formattedPositions = chartState.formattedPositions,
        parivartanaPairs = chartState.parivartanaPairs,
        selectedVarga = chartState.selectedVarga,
        activeDrishtiGraha = activeDrishti,
        lang = lang,
        onTapGrahaRow = viewModel::toggleDrishti
    )
}

@Composable
private fun DashaHeaderSection(
    viewModel: JyotishViewModel,
    dashaState: com.example.ui.DashaUiState,
    lang: AppLanguage
) {
    val dashaSpotlight by viewModel.dashaSpotlightState.collectAsStateWithLifecycle()
    VimshottariDashaHeaderCard(
        state = dashaState,
        isSpotlightEnabled = dashaSpotlight.isEnabled,
        lang = lang,
        onToggleSpotlight = viewModel::toggleDashaSpotlight,
        onJumpToCurrent = viewModel::jumpToCurrentDasha,
        onLookupSubmit = viewModel::submitDashaDateLookup,
        onClearLookup = viewModel::clearDashaLookup,
        onClearError = viewModel::clearDashaLookupError
    )
}

@Composable
private fun MajorTransitsSection(
    viewModel: JyotishViewModel,
    lang: AppLanguage
) {
    val transitsState by viewModel.transitsState.collectAsStateWithLifecycle()
    val overlayTransits by viewModel.overlayTransitsState.collectAsStateWithLifecycle()

    MajorTransitsStrip(
        state = transitsState,
        overlayTransitsOnChart = overlayTransits,
        lang = lang,
        onToggleOverlay = viewModel::toggleOverlayTransits,
        onResetToToday = viewModel::resetTransitsToToday
    )
}

@Composable
private fun SnackbarAndExportHost(
    viewModel: JyotishViewModel,
    snackbarHostState: SnackbarHostState,
    lang: AppLanguage
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(chartState.snackbarMessage) {
        chartState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    chartState.pendingExportFile?.let { exported ->
        ExportChoiceDialog(
            exported = exported,
            lang = lang,
            onSaveToDevice = { viewModel.savePendingExportToDevice(context) },
            onShare = { viewModel.sharePendingExport(context) },
            onDismiss = viewModel::dismissExportDialog
        )
    }
}

@Composable
private fun CitySearchSheetHost(
    viewModel: JyotishViewModel,
    target: CityPickerTarget,
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    CitySearchBottomSheet(
        query = chartState.citySearchQuery,
        results = chartState.citySearchResults,
        isSearching = chartState.isSearchingCities,
        lang = lang,
        onQueryChange = viewModel::onCityQueryChanged,
        onSelectCity = { city ->
            when (target) {
                CityPickerTarget.MODE1_BIRTH -> viewModel.selectCity(city)
                CityPickerTarget.PANCHANGAM -> viewModel.selectPanchangamCity(city)
                CityPickerTarget.PORUTHAM_BRIDE -> viewModel.selectPoruthamCity(true, city)
                CityPickerTarget.PORUTHAM_GROOM -> viewModel.selectPoruthamCity(false, city)
            }
        },
        onDismiss = onDismiss
    )
}

@Composable
private fun SavedProfilesSheetHost(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    SavedProfilesBottomSheet(
        savedProfiles = chartState.savedProfiles,
        profileSearchMeta = chartState.savedProfileSearchMetadata,
        activeProfileId = chartState.activeProfileId,
        activeProfileName = chartState.activeProfileName,
        lang = lang,
        onSaveProfile = { name, notes -> viewModel.saveCurrentChartAsProfile(name, notes) },
        onLoadProfile = viewModel::loadProfile,
        onTogglePinProfile = viewModel::togglePinSavedProfile,
        onRenameOrUpdate = viewModel::renameOrUpdateProfile,
        onDeleteProfile = viewModel::deleteProfile,
        onBackupProfilesToUri = { uri -> viewModel.backupProfilesToUri(context, uri) },
        onRestoreProfilesFromUri = { uri -> viewModel.restoreProfilesFromUri(context, uri) },
        onDismiss = onDismiss
    )
}

@Composable
private fun PoruthamSavedProfilePickerHost(
    viewModel: JyotishViewModel,
    isBride: Boolean,
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    SavedProfilesBottomSheet(
        savedProfiles = chartState.savedProfiles,
        profileSearchMeta = chartState.savedProfileSearchMetadata,
        activeProfileId = null,
        activeProfileName = null,
        lang = lang,
        isPickerOnly = true,
        onLoadProfile = { profile -> viewModel.loadSavedProfileIntoPorutham(isBride, profile) },
        onDismiss = onDismiss
    )
}

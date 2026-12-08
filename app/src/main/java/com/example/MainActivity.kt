package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.astro.AppLanguage
import com.example.astro.AppMode
import com.example.export.ExportFormat
import com.example.ui.AppearanceUiState
import com.example.ui.JyotishViewModel
import com.example.ui.components.BirthInputsCard
import com.example.ui.components.CitySearchBottomSheet
import com.example.ui.components.DashaFlatRowItem
import com.example.ui.components.ExportChoiceDialog
import com.example.ui.components.JyotishTopAppBar
import com.example.ui.components.MajorTransitsStrip
import com.example.ui.components.PlanetaryPositionsTableCard
import com.example.ui.components.SavedProfilesBottomSheet
import com.example.ui.components.SouthIndianChartCard
import com.example.ui.components.TimeMachineControlsCard
import com.example.ui.components.TimeMachineMatchRowItem
import com.example.ui.components.TimeMachineResultsHeaderCard
import com.example.ui.components.TimeMachineSandboxCard
import com.example.ui.components.VimshottariDashaHeaderCard
import com.example.ui.theme.LocalJyotishColors
import com.example.ui.theme.ThirukanidhaTheme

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

    var showCitySheet by remember { mutableStateOf(false) }
    var showProfilesSheet by remember { mutableStateOf(false) }

    // Back button in Mode 2 returns smoothly to Mode 1 Birth Chart
    BackHandler(enabled = appMode == AppMode.TIME_MACHINE) {
        viewModel.setAppMode(AppMode.BIRTH_CHART)
    }

    // Isolated snackbar & export dialog observer so Drishti/Transits/Dasha never recompose Scaffold root
    SnackbarAndExportHost(
        viewModel = viewModel,
        snackbarHostState = snackbarHostState,
        lang = appearance.language
    )

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.navigationBars,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBarSection(
                viewModel = viewModel,
                appMode = appMode,
                appearance = appearance
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (appMode == AppMode.BIRTH_CHART) {
                Mode1BirthChartLazyList(
                    viewModel = viewModel,
                    lang = appearance.language,
                    onOpenCitySheet = { showCitySheet = true },
                    onOpenSavedProfiles = { showProfilesSheet = true }
                )
            } else {
                Mode2TimeMachineLazyList(
                    viewModel = viewModel,
                    lang = appearance.language
                )
            }
        }
    }

    if (showCitySheet) {
        CitySearchSheetHost(
            viewModel = viewModel,
            lang = appearance.language,
            onDismiss = { showCitySheet = false }
        )
    }

    if (showProfilesSheet) {
        SavedProfilesSheetHost(
            viewModel = viewModel,
            lang = appearance.language,
            onDismiss = { showProfilesSheet = false }
        )
    }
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
            .widthIn(max = 760.dp),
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
            VimshottariDashaHeaderCard(
                state = dashaState,
                lang = lang,
                onJumpToCurrent = viewModel::jumpToCurrentDasha,
                onLookupSubmit = viewModel::submitDashaDateLookup,
                onClearLookup = viewModel::clearDashaLookup,
                onClearError = viewModel::clearDashaLookupError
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
            .widthIn(max = 760.dp),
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

// ---- Strictly Isolated Section Scopes (Zero Cascading Recompositions) ----

@Composable
private fun TopAppBarSection(
    viewModel: JyotishViewModel,
    appMode: AppMode,
    appearance: AppearanceUiState
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    JyotishTopAppBar(
        appMode = appMode,
        ayanamsa = chartState.ayanamsa,
        nodeType = chartState.nodeType,
        appearance = appearance,
        onModeChange = viewModel::setAppMode,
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

@Composable
private fun SouthIndianChartSection(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    onOpenSavedProfiles: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    val activeDrishti by viewModel.drishtiState.collectAsStateWithLifecycle()
    val overlayTransits by viewModel.overlayTransitsState.collectAsStateWithLifecycle()
    val transitsState by viewModel.transitsState.collectAsStateWithLifecycle()
    val colors = LocalJyotishColors.current
    val context = LocalContext.current

    SouthIndianChartCard(
        state = chartState,
        activeDrishtiGraha = activeDrishti,
        overlayTransitsOnChart = overlayTransits,
        overlayByRasi = transitsState.overlayByRasi,
        lang = lang,
        onSelectVarga = viewModel::selectVarga,
        onToggleDrishti = viewModel::toggleDrishti,
        onClearDrishti = viewModel::clearDrishti,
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
        selectedVarga = chartState.selectedVarga,
        activeDrishtiGraha = activeDrishti,
        lang = lang,
        onTapGrahaRow = viewModel::toggleDrishti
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
        onSelectCity = viewModel::selectCity,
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
    SavedProfilesBottomSheet(
        savedProfiles = chartState.savedProfiles,
        activeProfileId = chartState.activeProfileId,
        activeProfileName = chartState.activeProfileName,
        lang = lang,
        onSaveProfile = { name, notes -> viewModel.saveCurrentChartAsProfile(name, notes) },
        onLoadProfile = viewModel::loadProfile,
        onRenameOrUpdate = viewModel::renameOrUpdateProfile,
        onDeleteProfile = viewModel::deleteProfile,
        onDismiss = onDismiss
    )
}

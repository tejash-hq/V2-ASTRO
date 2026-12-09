package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.astro.ActiveDashaPath
import com.example.astro.AppLanguage
import com.example.astro.AppMode
import com.example.astro.AspectClashEvaluation
import com.example.astro.AyanamsaType
import com.example.astro.ChartCalculation
import com.example.astro.DashaNode
import com.example.astro.DashaSandhiOverlap
import com.example.astro.ElongationWarning
import com.example.astro.EphemerisEngine
import com.example.astro.FlaggedDashaWindow
import com.example.astro.GocharaEngine
import com.example.astro.GocharaSnapshot
import com.example.astro.Graha
import com.example.astro.NodeType
import com.example.astro.PanchangamEngine
import com.example.astro.PanchangamSnapshot
import com.example.astro.ParallelTimelineSegment
import com.example.astro.PlanetaryPosition
import com.example.astro.PoruthamAnalysis
import com.example.astro.PoruthamEngine
import com.example.astro.ReverseTimeMachineEngine
import com.example.astro.TimeMachineMatch
import com.example.astro.TransitCardData
import com.example.astro.VargaAndDignityEngine
import com.example.astro.VargaType
import com.example.astro.VimshottariDashaEngine
import com.example.astro.VimshottariTree
import com.example.data.CityLocation
import com.example.data.LocalDateTimeParts
import com.example.data.LocationAndTimezoneService
import com.example.data.ProfileRepository
import com.example.data.SavedProfile
import com.example.data.ThemePalette
import com.example.data.ThemePreference
import com.example.export.ExportEngine
import com.example.export.ExportFormat
import com.example.export.ExportPayload
import com.example.export.GeneratedExportFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.abs
import kotlin.math.floor

@Immutable
data class AppearanceUiState(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val themePalette: ThemePalette = ThemePalette.CELESTIAL_GOLD,
    val language: AppLanguage = AppLanguage.EN
)

@Immutable
data class FormattedPositionRow(
    val position: PlanetaryPosition,
    val dmsText: String,
    val padaText: String,
    val isCombust: Boolean = false,
    val isVargottama: Boolean = false,
    val isParivartana: Boolean = false
)

@Immutable
data class ChartUiState(
    val ayanamsa: AyanamsaType = AyanamsaType.THIRUKANIDHA,
    val nodeType: NodeType = NodeType.TRUE,
    val dateTime: LocalDateTimeParts,
    val dateDisplayText: String,
    val timeDisplayText: String,
    val ageBadgeEn: String,
    val ageBadgeTa: String,
    val courtyardDateTimeText: String,
    val courtyardCoordsText: String,
    val utcOffsetDisplayText: String,
    val ayanamsaDisplayText: String,
    val cityName: String = LocationAndTimezoneService.CHENNAI_DEFAULT.name,
    val latitude: Double = LocationAndTimezoneService.CHENNAI_DEFAULT.latitude,
    val longitude: Double = LocationAndTimezoneService.CHENNAI_DEFAULT.longitude,
    val latitudeText: String = "13.0827",
    val longitudeText: String = "80.2707",
    val ianaTimezone: String = LocationAndTimezoneService.CHENNAI_DEFAULT.ianaTimezone,
    val utcOffsetMinutes: Int = 330,
    val zoneAbbreviation: String = "IST",
    val isTimezoneManualOverride: Boolean = false,
    val isResolvingCoordTz: Boolean = false,
    val citySearchQuery: String = "",
    val citySearchResults: ImmutableList<CityLocation> = LocationAndTimezoneService.ALL_PRESETS.toImmutableList(),
    val isSearchingCities: Boolean = false,
    val chart: ChartCalculation,
    val formattedPositions: ImmutableList<FormattedPositionRow>,
    val parivartanaPairs: ImmutableList<Pair<Graha, Graha>> = emptyImmutableList(),
    val selectedVarga: VargaType = VargaType.D1,
    val vargaBodiesByRasi: ImmutableMap<Int, ImmutableList<PlanetaryPosition>>,
    val vargaLagnaRasiIndex: Int,
    val activeProfileId: String? = null,
    val activeProfileName: String? = null,
    val savedProfiles: ImmutableList<SavedProfile> = emptyImmutableList(),
    val isExporting: Boolean = false,
    val pendingExportFile: GeneratedExportFile? = null,
    val snackbarMessage: String? = null
) {
    fun ageBadge(lang: AppLanguage): String = if (lang == AppLanguage.TA) ageBadgeTa else ageBadgeEn
}

@Immutable
data class FormattedTransitCard(
    val data: TransitCardData,
    val compactDegText: String,
    val ketuDegText: String?,
    val peyarchiWindowText: String
)

@Immutable
data class TransitsUiState(
    val gocharaSnapshot: GocharaSnapshot? = null,
    val formattedCards: ImmutableList<FormattedTransitCard> = emptyImmutableList(),
    val overlayByRasi: ImmutableMap<Int, ImmutableList<PlanetaryPosition>> = emptyImmutableMap(),
    val isLoadingTransits: Boolean = true,
    val transitTargetDateLabel: String? = null
)

@Immutable
data class FlatDashaRow(
    val id: String,
    val node: DashaNode,
    val level: Int,
    val lord: Graha,
    val canExpand: Boolean,
    val isExpanded: Boolean,
    val isActiveNow: Boolean,
    val progressFraction: Float,
    val progressPercentLabel: String,
    val isLookupMatch: Boolean,
    val isFocusHighlight: Boolean,
    val targetLookupDateLabel: String?,
    val dateRangeText: String
)

@Immutable
data class DashaUiState(
    val dashaTree: VimshottariTree,
    val expandedDashaIds: ImmutableSet<String> = emptyImmutableSet(),
    val dashaChildrenMap: ImmutableMap<String, ImmutableList<DashaNode>> = emptyImmutableMap(),
    val flatVisibleRows: ImmutableList<FlatDashaRow> = emptyImmutableList(),
    val highlightedDashaId: String? = null,
    val targetLookupMillis: Long? = null,
    val targetLookupDateLabel: String? = null,
    val lookupResetToken: Int = 0,
    val dashaLookupError: String? = null,
    val dashaLookupSummary: ActiveDashaPath? = null,
    val scrollToDashaIdEvent: String? = null
)

@Immutable
data class FormattedTimeMachineMatch(
    val key: String,
    val match: TimeMachineMatch,
    val windowText: String,
    val durationDaysEn: String,
    val durationDaysTa: String
)

@Immutable
data class TimeMachineUiState(
    val sandboxPlacements: ImmutableMap<Graha, Int> = emptyImmutableMap(),
    val selectedPoolGraha: Graha? = null,
    val tmStartYearText: String = "1950",
    val tmEndYearText: String = "2050",
    val tmLocation: CityLocation = LocationAndTimezoneService.CHENNAI_DEFAULT,
    val tmElongationWarning: ElongationWarning = ElongationWarning(false, false),
    val tmOverridePartial: Boolean = false,
    val tmIsSearching: Boolean = false,
    val tmProgress: Float = 0f,
    val tmProgressPercent: Int = 0,
    val tmMatches: ImmutableList<TimeMachineMatch> = emptyImmutableList(),
    val formattedMatches: ImmutableList<FormattedTimeMachineMatch> = emptyImmutableList(),
    val tmIsPartialFallback: Boolean = false,
    val tmTotalFound: Int = 0,
    val tmHasSearched: Boolean = false
)

@Immutable
data class PoruthamPersonState(
    val profileName: String? = null,
    val dateTime: LocalDateTimeParts,
    val dateDisplayText: String,
    val timeDisplayText: String,
    val ageBadgeEn: String,
    val ageBadgeTa: String,
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val ianaTimezone: String,
    val utcOffsetMinutes: Int,
    val utcOffsetDisplayText: String,
    val chart: ChartCalculation? = null,
    val d1BodiesByRasi: ImmutableMap<Int, ImmutableList<PlanetaryPosition>> = emptyImmutableMap(),
    val lagnaRasiIndex: Int = 0
) {
    fun ageBadge(lang: AppLanguage): String = if (lang == AppLanguage.TA) ageBadgeTa else ageBadgeEn
}

@Immutable
data class PoruthamUiState(
    val bride: PoruthamPersonState,
    val groom: PoruthamPersonState,
    val matchStartYear: Int,
    val showSideBySideCharts: Boolean = false,
    val isComputing: Boolean = false,
    val hasComputed: Boolean = false,
    val analysis: PoruthamAnalysis? = null,
    val clashChecks: ImmutableList<AspectClashEvaluation> = emptyImmutableList(),
    val timelineSegments: ImmutableList<ParallelTimelineSegment> = emptyImmutableList(),
    val asymmetricClashes: ImmutableList<FlaggedDashaWindow> = emptyImmutableList(),
    val doubleChallengingWindows: ImmutableList<FlaggedDashaWindow> = emptyImmutableList(),
    val dashaSandhiOverlaps: ImmutableList<DashaSandhiOverlap> = emptyImmutableList()
)

enum class ScrubberMode { BIRTH_OFFSET, TRANSIT_MOTION }

@Immutable
data class D1ScrubberUiState(
    val isExpanded: Boolean = false,
    val mode: ScrubberMode = ScrubberMode.BIRTH_OFFSET,
    // Sub-mode 1: Birth (±30 min = -1800..+1800 sec)
    val birthOffsetSeconds: Int = 0,
    val previewBodiesByRasi: ImmutableMap<Int, ImmutableList<PlanetaryPosition>> = emptyImmutableMap(),
    val previewLagnaRasiIndex: Int? = null,
    val lagnaSignChanged: Boolean = false,
    val previewLagnaTextEn: String = "",
    val previewLagnaTextTa: String = "",
    val previewMoonTextEn: String = "",
    val previewMoonTextTa: String = "",
    val previewDashaBalEn: String = "",
    val previewDashaBalTa: String = "",
    val previewDateTimeText: String = "",
    // Sub-mode 2: Transit Motion (±5 Yr = -1825..+1825 days)
    val transitOffsetDays: Int = 0,
    val transitTargetEpochMillis: Long = 0L,
    val transitDateText: String = "",
    val scrubbedOverlayByRasi: ImmutableMap<Int, ImmutableList<PlanetaryPosition>> = emptyImmutableMap(),
    val hasExactHit: Boolean = false,
    val exactHitEn: String? = null,
    val exactHitTa: String? = null
) {
    fun previewLagnaText(lang: AppLanguage): String = if (lang == AppLanguage.TA) previewLagnaTextTa else previewLagnaTextEn
    fun previewMoonText(lang: AppLanguage): String = if (lang == AppLanguage.TA) previewMoonTextTa else previewMoonTextEn
    fun previewDashaBal(lang: AppLanguage): String = if (lang == AppLanguage.TA) previewDashaBalTa else previewDashaBalEn
    fun exactHit(lang: AppLanguage): String? = if (lang == AppLanguage.TA) exactHitTa else exactHitEn
}

@Immutable
data class DashaSpotlightUiState(
    val isEnabled: Boolean = false,
    val mdLord: Graha? = null,
    val bdLord: Graha? = null,
    val adLord: Graha? = null,
    val mdOwnedRasis: ImmutableSet<Int> = emptyImmutableSet(),
    val bdOwnedRasis: ImmutableSet<Int> = emptyImmutableSet(),
    val relationLabelEn: String = "",
    val relationLabelTa: String = "",
    val relationColorHex: Long = 0xFF10B981
) {
    fun relationLabel(lang: AppLanguage): String = if (lang == AppLanguage.TA) relationLabelTa else relationLabelEn
}

@Immutable
data class PanchangamUiState(
    val selectedDate: LocalDateTimeParts,
    val cityName: String = LocationAndTimezoneService.CHENNAI_DEFAULT.name,
    val latitude: Double = LocationAndTimezoneService.CHENNAI_DEFAULT.latitude,
    val longitude: Double = LocationAndTimezoneService.CHENNAI_DEFAULT.longitude,
    val ianaTimezone: String = LocationAndTimezoneService.CHENNAI_DEFAULT.ianaTimezone,
    val utcOffsetMinutes: Int = 330,
    val utcOffsetDisplayText: String = "UTC+05:30",
    val isComputing: Boolean = false,
    val hasComputed: Boolean = false,
    val isHoraListExpanded: Boolean = false,
    val snapshot: PanchangamSnapshot? = null
)

class JyotishViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProfileRepository(application.applicationContext)

    private var citySearchJob: Job? = null
    private var coordTzJob: Job? = null
    private var chartComputeJob: Job? = null
    private var transitJob: Job? = null
    private var dashaExpandJob: Job? = null
    private var timeMachineJob: Job? = null
    private var poruthamJob: Job? = null
    private var panchangamJob: Job? = null

    // Conflated scrubber input channels so 120Hz slider drags drop stale intermediate ticks cleanly
    private val birthScrubRequests = MutableSharedFlow<Int>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    private val transitScrubRequests = MutableSharedFlow<Int>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    private val _appearanceState: MutableStateFlow<AppearanceUiState>
    val appearanceState: StateFlow<AppearanceUiState>

    private val _appModeState = MutableStateFlow(AppMode.BIRTH_CHART)
    val appModeState: StateFlow<AppMode> = _appModeState.asStateFlow()

    // Isolated Drishti, Transit-Overlay, Scrubber & Spotlight flows so toggling NEVER recomposes unrelated cards
    private val _drishtiState = MutableStateFlow<Graha?>(null)
    val drishtiState: StateFlow<Graha?> = _drishtiState.asStateFlow()

    private val _overlayTransitsState = MutableStateFlow(false)
    val overlayTransitsState: StateFlow<Boolean> = _overlayTransitsState.asStateFlow()

    private val _scrubberState = MutableStateFlow(D1ScrubberUiState())
    val scrubberState: StateFlow<D1ScrubberUiState> = _scrubberState.asStateFlow()

    private val _dashaSpotlightState = MutableStateFlow(DashaSpotlightUiState())
    val dashaSpotlightState: StateFlow<DashaSpotlightUiState> = _dashaSpotlightState.asStateFlow()

    private val _chartState: MutableStateFlow<ChartUiState>
    val chartState: StateFlow<ChartUiState>

    private val _transitsState = MutableStateFlow(TransitsUiState())
    val transitsState: StateFlow<TransitsUiState> = _transitsState.asStateFlow()

    private val _dashaState: MutableStateFlow<DashaUiState>
    val dashaState: StateFlow<DashaUiState>

    private val _timeMachineState = MutableStateFlow(TimeMachineUiState())
    val timeMachineState: StateFlow<TimeMachineUiState> = _timeMachineState.asStateFlow()

    private val _poruthamState: MutableStateFlow<PoruthamUiState>
    val poruthamState: StateFlow<PoruthamUiState>

    private val _panchangamState: MutableStateFlow<PanchangamUiState>
    val panchangamState: StateFlow<PanchangamUiState>

    init {
        val savedTheme = repository.loadThemePreference()
        val savedPalette = repository.loadThemePalette()
        val savedLang = repository.loadLanguage()

        _appearanceState = MutableStateFlow(
            AppearanceUiState(
                themePreference = savedTheme,
                themePalette = savedPalette,
                language = savedLang
            )
        )
        appearanceState = _appearanceState.asStateFlow()

        // Default startup chart: Live current date and time in Chennai
        val chennai = LocationAndTimezoneService.CHENNAI_DEFAULT
        val nowChennai = LocationAndTimezoneService.nowInTimezone(chennai.ianaTimezone)
        val resolvedTz = LocationAndTimezoneService.computeHistoricalOffset(chennai.ianaTimezone, nowChennai)
        val epochMs = LocationAndTimezoneService.localToEpochMillis(nowChennai, resolvedTz.offsetMinutes)
        val initialChart = EphemerisEngine.calculateChart(
            epochMillis = epochMs,
            latDeg = chennai.latitude,
            lonDeg = chennai.longitude,
            ayanamsaType = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.TRUE
        )
        val initialDasha = VimshottariDashaEngine.buildTree(epochMs, initialChart.moon.siderealLongitude)
        val (initialVargaMap, initialLagnaRasi) = computeVargaDistribution(initialChart, VargaType.D1)
        val (initialFormattedPositions, initialParivartana) = formatPositionRowsAndParivartana(initialChart)
        val initialFlatRows = flattenDashaTree(
            tree = initialDasha,
            expandedIds = emptySet(),
            childrenMap = emptyMap(),
            highlightedId = null,
            targetLookupMillis = null,
            targetLookupDateLabel = null,
            utcOffsetMinutes = resolvedTz.offsetMinutes,
            nowMs = System.currentTimeMillis()
        )

        _chartState = MutableStateFlow(
            ChartUiState(
                dateTime = nowChennai,
                dateDisplayText = formatDateDisplay(nowChennai),
                timeDisplayText = formatTimeDisplay(nowChennai),
                ageBadgeEn = AgeFormatter.formatAgeBadge(nowChennai, AppLanguage.EN),
                ageBadgeTa = AgeFormatter.formatAgeBadge(nowChennai, AppLanguage.TA),
                courtyardDateTimeText = formatCourtyardDateTime(nowChennai),
                courtyardCoordsText = formatCoordsDisplay(chennai.latitude, chennai.longitude),
                utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(resolvedTz.offsetMinutes),
                ayanamsaDisplayText = formatAyanamsaDeg(initialChart.ayanamsaDeg),
                cityName = chennai.name,
                latitude = chennai.latitude,
                longitude = chennai.longitude,
                latitudeText = "%.4f".format(Locale.US, chennai.latitude),
                longitudeText = "%.4f".format(Locale.US, chennai.longitude),
                ianaTimezone = resolvedTz.ianaTimezone,
                utcOffsetMinutes = resolvedTz.offsetMinutes,
                zoneAbbreviation = resolvedTz.zoneAbbreviation,
                chart = initialChart,
                formattedPositions = initialFormattedPositions,
                parivartanaPairs = initialParivartana,
                vargaBodiesByRasi = initialVargaMap,
                vargaLagnaRasiIndex = initialLagnaRasi,
                savedProfiles = emptyImmutableList()
            )
        )
        chartState = _chartState.asStateFlow()

        _dashaState = MutableStateFlow(
            DashaUiState(
                dashaTree = initialDasha,
                flatVisibleRows = initialFlatRows
            )
        )
        dashaState = _dashaState.asStateFlow()

        // Default Mode 3 (Porutham) inputs — computed lazily on Dispatchers.Default when Mode 3 opens
        val currentYear = Calendar.getInstance().get(Calendar.YEAR).coerceIn(1980, 2060)
        val defaultBrideDt = LocalDateTimeParts(1998, 5, 15, 8, 30, 0)
        val defaultGroomDt = LocalDateTimeParts(1995, 9, 22, 10, 15, 0)
        _poruthamState = MutableStateFlow(
            PoruthamUiState(
                bride = buildPersonState(
                    profileName = null,
                    dt = defaultBrideDt,
                    city = chennai,
                    utcOffsetMinutes = 330
                ),
                groom = buildPersonState(
                    profileName = null,
                    dt = defaultGroomDt,
                    city = chennai,
                    utcOffsetMinutes = 330
                ),
                matchStartYear = currentYear
            )
        )
        poruthamState = _poruthamState.asStateFlow()

        // Default Panchangam & Hora state (Chennai today — computed lazily when opened)
        _panchangamState = MutableStateFlow(
            PanchangamUiState(
                selectedDate = nowChennai.copy(hour = 12, minute = 0, second = 0),
                cityName = chennai.name,
                latitude = chennai.latitude,
                longitude = chennai.longitude,
                ianaTimezone = resolvedTz.ianaTimezone,
                utcOffsetMinutes = resolvedTz.offsetMinutes,
                utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(resolvedTz.offsetMinutes)
            )
        )
        panchangamState = _panchangamState.asStateFlow()

        // Conflated off-main-thread scrubber collectors for locked 60/120 FPS drags
        viewModelScope.launch {
            birthScrubRequests.conflate().collect { offsetSec ->
                computeBirthScrubPreview(offsetSec)
            }
        }
        viewModelScope.launch {
            transitScrubRequests.conflate().collect { offsetDays ->
                computeTransitScrubPreview(offsetDays)
            }
        }

        // Load saved profiles strictly on Dispatchers.IO
        viewModelScope.launch(Dispatchers.IO) {
            val savedProfiles = repository.loadProfiles()
            if (savedProfiles.isNotEmpty()) {
                _chartState.update { it.copy(savedProfiles = savedProfiles.toImmutableList()) }
                if (_panchangamState.value.hasComputed) {
                    recomputePanchangamAsync()
                }
            }
        }

        refreshTransits(targetEpochMillis = System.currentTimeMillis(), syncedDateLabel = null)
    }

    // ---- Top App Bar & Drawer Controls ----

    fun setAppMode(mode: AppMode) {
        _appModeState.value = mode
        if (mode == AppMode.PORUTHAM && !_poruthamState.value.hasComputed && !_poruthamState.value.isComputing) {
            recomputePoruthamAsync()
        }
        if (mode == AppMode.PANCHANGAM && !_panchangamState.value.hasComputed && !_panchangamState.value.isComputing) {
            recomputePanchangamAsync()
        }
    }

    fun setAyanamsa(type: AyanamsaType) {
        _chartState.update { it.copy(ayanamsa = type) }
        recomputeBirthChartAndDashaAsync(resetVargaAndDrishti = false)
        if (_poruthamState.value.hasComputed) recomputePoruthamAsync()
        if (_panchangamState.value.hasComputed) recomputePanchangamAsync()
    }

    fun setNodeType(type: NodeType) {
        _chartState.update { it.copy(nodeType = type) }
        recomputeBirthChartAndDashaAsync(resetVargaAndDrishti = false)
        if (_poruthamState.value.hasComputed) recomputePoruthamAsync()
    }

    fun toggleTheme(currentlyDark: Boolean) {
        val next = if (currentlyDark) ThemePreference.LIGHT else ThemePreference.DARK
        _appearanceState.update { it.copy(themePreference = next) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveThemePreference(next)
        }
    }

    fun selectThemePalette(palette: ThemePalette) {
        _appearanceState.update { it.copy(themePalette = palette) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveThemePalette(palette)
        }
    }

    fun toggleLanguage() {
        val next = if (_appearanceState.value.language == AppLanguage.EN) AppLanguage.TA else AppLanguage.EN
        _appearanceState.update { it.copy(language = next) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveLanguage(next)
        }
    }

    // ---- Mode 1: Birth Chart Inputs ----

    fun updateDate(year: Int, month: Int, day: Int) {
        val cur = _chartState.value
        val safeDay = day.coerceIn(1, LocationAndTimezoneService.maxDaysInMonth(year, month))
        val nextDt = cur.dateTime.copy(year = year, month = month, day = safeDay)
        applyDateTimeChange(nextDt)
    }

    fun updateTime(hour: Int, minute: Int, second: Int) {
        val cur = _chartState.value
        val nextDt = cur.dateTime.copy(
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            second = second.coerceIn(0, 59)
        )
        applyDateTimeChange(nextDt)
    }

    fun setNowInActiveTimezone() {
        val tz = _chartState.value.ianaTimezone
        val nowParts = LocationAndTimezoneService.nowInTimezone(tz)
        _chartState.update { it.copy(activeProfileId = null, activeProfileName = null) }
        applyDateTimeChange(nowParts)
    }

    private fun applyDateTimeChange(nextDt: LocalDateTimeParts) {
        val cur = _chartState.value
        val resolved = if (cur.isTimezoneManualOverride) {
            null
        } else {
            LocationAndTimezoneService.computeHistoricalOffset(cur.ianaTimezone, nextDt)
        }
        val nextOffset = resolved?.offsetMinutes ?: cur.utcOffsetMinutes
        _chartState.update {
            it.copy(
                dateTime = nextDt,
                dateDisplayText = formatDateDisplay(nextDt),
                timeDisplayText = formatTimeDisplay(nextDt),
                ageBadgeEn = AgeFormatter.formatAgeBadge(nextDt, AppLanguage.EN),
                ageBadgeTa = AgeFormatter.formatAgeBadge(nextDt, AppLanguage.TA),
                courtyardDateTimeText = formatCourtyardDateTime(nextDt),
                utcOffsetMinutes = nextOffset,
                utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(nextOffset),
                zoneAbbreviation = resolved?.zoneAbbreviation ?: it.zoneAbbreviation
            )
        }
        resetDashaExpansionState(clearInputField = false)
        recomputeBirthChartAndDashaAsync(resetVargaAndDrishti = true)
    }

    fun onCityQueryChanged(query: String) {
        _chartState.update { it.copy(citySearchQuery = query) }
        citySearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _chartState.update {
                it.copy(
                    citySearchResults = LocationAndTimezoneService.ALL_PRESETS.toImmutableList(),
                    isSearchingCities = false
                )
            }
            return
        }
        citySearchJob = viewModelScope.launch {
            _chartState.update { it.copy(isSearchingCities = true) }
            delay(300L)
            val results = LocationAndTimezoneService.searchCities(trimmed)
            _chartState.update { it.copy(citySearchResults = results.toImmutableList(), isSearchingCities = false) }
        }
    }

    fun selectCity(city: CityLocation) {
        val cur = _chartState.value
        val resolved = LocationAndTimezoneService.computeHistoricalOffset(city.ianaTimezone, cur.dateTime)
        _chartState.update {
            it.copy(
                cityName = city.name,
                latitude = city.latitude,
                longitude = city.longitude,
                latitudeText = "%.4f".format(Locale.US, city.latitude),
                longitudeText = "%.4f".format(Locale.US, city.longitude),
                courtyardCoordsText = formatCoordsDisplay(city.latitude, city.longitude),
                ianaTimezone = resolved.ianaTimezone,
                utcOffsetMinutes = resolved.offsetMinutes,
                utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(resolved.offsetMinutes),
                zoneAbbreviation = resolved.zoneAbbreviation,
                isTimezoneManualOverride = false,
                citySearchQuery = "",
                citySearchResults = LocationAndTimezoneService.ALL_PRESETS.toImmutableList()
            )
        }
        recomputeBirthChartAndDashaAsync(resetVargaAndDrishti = true)
    }

    fun onCoordinatesEdited(latText: String, lonText: String) {
        _chartState.update { it.copy(latitudeText = latText, longitudeText = lonText) }
        val lat = latText.trim().toDoubleOrNull()
        val lon = lonText.trim().toDoubleOrNull()
        if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) return

        val offlineTz = LocationAndTimezoneService.offlineTimezoneForCoordinates(lat, lon)
        val immediateResolved = LocationAndTimezoneService.computeHistoricalOffset(offlineTz, _chartState.value.dateTime)
        _chartState.update {
            it.copy(
                latitude = lat,
                longitude = lon,
                courtyardCoordsText = formatCoordsDisplay(lat, lon),
                cityName = "Custom (${"%.2f".format(Locale.US, lat)}, ${"%.2f".format(Locale.US, lon)})",
                ianaTimezone = immediateResolved.ianaTimezone,
                utcOffsetMinutes = immediateResolved.offsetMinutes,
                utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(immediateResolved.offsetMinutes),
                zoneAbbreviation = immediateResolved.zoneAbbreviation,
                isTimezoneManualOverride = false,
                isResolvingCoordTz = true
            )
        }
        recomputeBirthChartAndDashaAsync(resetVargaAndDrishti = true)

        coordTzJob?.cancel()
        coordTzJob = viewModelScope.launch {
            delay(450L)
            val resolvedTzId = LocationAndTimezoneService.lookupTimezoneForCoordinates(lat, lon)
            val currentState = _chartState.value
            val exactOffset = LocationAndTimezoneService.computeHistoricalOffset(resolvedTzId, currentState.dateTime)
            _chartState.update {
                it.copy(
                    ianaTimezone = exactOffset.ianaTimezone,
                    utcOffsetMinutes = exactOffset.offsetMinutes,
                    utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(exactOffset.offsetMinutes),
                    zoneAbbreviation = exactOffset.zoneAbbreviation,
                    isTimezoneManualOverride = false,
                    isResolvingCoordTz = false
                )
            }
            recomputeBirthChartAndDashaAsync(resetVargaAndDrishti = false)
        }
    }

    fun selectManualUtcOffset(offsetMinutes: Int) {
        _chartState.update {
            it.copy(
                utcOffsetMinutes = offsetMinutes,
                utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(offsetMinutes),
                isTimezoneManualOverride = true,
                zoneAbbreviation = "Manual"
            )
        }
        recomputeBirthChartAndDashaAsync(resetVargaAndDrishti = true)
    }

    fun resetToAutoTimezone() {
        val cur = _chartState.value
        val resolved = LocationAndTimezoneService.computeHistoricalOffset(cur.ianaTimezone, cur.dateTime)
        _chartState.update {
            it.copy(
                utcOffsetMinutes = resolved.offsetMinutes,
                utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(resolved.offsetMinutes),
                zoneAbbreviation = resolved.zoneAbbreviation,
                isTimezoneManualOverride = false
            )
        }
        recomputeBirthChartAndDashaAsync(resetVargaAndDrishti = true)
    }

    // ---- Varga, Isolated Graha Drishti, D1 Scrubber & D1 Dasha Spotlight ----

    fun selectVarga(varga: VargaType) {
        val currentChart = _chartState.value.chart
        if (varga != VargaType.D1) {
            _drishtiState.value = null
            if (_dashaSpotlightState.value.isEnabled) {
                _dashaSpotlightState.value = DashaSpotlightUiState()
            }
            if (_scrubberState.value.isExpanded) {
                _scrubberState.value = D1ScrubberUiState()
            }
        }
        viewModelScope.launch {
            val (vargaMap, lagnaIdx) = withContext(Dispatchers.Default) {
                computeVargaDistribution(currentChart, varga)
            }
            _chartState.update {
                it.copy(
                    selectedVarga = varga,
                    vargaBodiesByRasi = vargaMap,
                    vargaLagnaRasiIndex = lagnaIdx
                )
            }
        }
    }

    fun toggleDrishti(graha: Graha) {
        if (_chartState.value.selectedVarga != VargaType.D1) return
        if (!graha.isPhysicalDrishti) return
        val next = if (_drishtiState.value == graha) null else graha
        _drishtiState.value = next
        if (next != null && _dashaSpotlightState.value.isEnabled) {
            _dashaSpotlightState.value = DashaSpotlightUiState()
        }
    }

    fun clearDrishti() {
        _drishtiState.value = null
    }

    fun toggleDashaSpotlight() {
        if (_dashaSpotlightState.value.isEnabled) {
            _dashaSpotlightState.value = DashaSpotlightUiState()
            return
        }
        // Mutually exclusive with Drishti and forces D1 so highlights never clash
        _drishtiState.value = null
        if (_chartState.value.selectedVarga != VargaType.D1) {
            selectVarga(VargaType.D1)
        }
        syncDashaSpotlightAsync(forceEnable = true)
    }

    fun clearDashaSpotlight() {
        _dashaSpotlightState.value = DashaSpotlightUiState()
    }

    private fun syncDashaSpotlightAsync(forceEnable: Boolean = false) {
        if (!forceEnable && !_dashaSpotlightState.value.isEnabled) return
        val chart = _chartState.value.chart
        val dState = _dashaState.value
        val nowMs = System.currentTimeMillis()
        viewModelScope.launch {
            val next = withContext(Dispatchers.Default) {
                val activePath = dState.dashaLookupSummary
                    ?: VimshottariDashaEngine.findActiveAntaramPath(dState.dashaTree, nowMs)
                if (activePath == null) {
                    DashaSpotlightUiState(isEnabled = true)
                } else {
                    val md = activePath.maha.lord
                    val bd = activePath.bhukti.lord
                    val ad = activePath.antaram.lord
                    val mdRasi = chart.byGraha[md]?.rasiIndex ?: 0
                    val bdRasi = chart.byGraha[bd]?.rasiIndex ?: 0
                    val (relEn, relTa, relCol) = VargaAndDignityEngine.describeMdBdRelation(mdRasi, bdRasi)
                    DashaSpotlightUiState(
                        isEnabled = true,
                        mdLord = md,
                        bdLord = bd,
                        adLord = ad,
                        mdOwnedRasis = VargaAndDignityEngine.ownedRasis(md).toImmutableSet(),
                        bdOwnedRasis = VargaAndDignityEngine.ownedRasis(bd).toImmutableSet(),
                        relationLabelEn = relEn,
                        relationLabelTa = relTa,
                        relationColorHex = relCol
                    )
                }
            }
            _dashaSpotlightState.value = next
        }
    }

    fun toggleScrubberExpanded() {
        val cur = _scrubberState.value
        if (cur.isExpanded) {
            _scrubberState.value = D1ScrubberUiState()
            return
        }
        if (_chartState.value.selectedVarga != VargaType.D1) {
            selectVarga(VargaType.D1)
        }
        _scrubberState.value = D1ScrubberUiState(isExpanded = true, mode = ScrubberMode.BIRTH_OFFSET)
        birthScrubRequests.tryEmit(0)
    }

    fun setScrubberMode(mode: ScrubberMode) {
        val cur = _scrubberState.value
        if (cur.mode == mode) return
        if (mode == ScrubberMode.TRANSIT_MOTION) {
            _overlayTransitsState.value = true
            _scrubberState.update {
                it.copy(
                    mode = ScrubberMode.TRANSIT_MOTION,
                    birthOffsetSeconds = 0,
                    previewBodiesByRasi = emptyImmutableMap(),
                    previewLagnaRasiIndex = null,
                    lagnaSignChanged = false
                )
            }
            transitScrubRequests.tryEmit(cur.transitOffsetDays)
        } else {
            _scrubberState.update {
                it.copy(
                    mode = ScrubberMode.BIRTH_OFFSET,
                    scrubbedOverlayByRasi = emptyImmutableMap(),
                    hasExactHit = false,
                    exactHitEn = null,
                    exactHitTa = null
                )
            }
            birthScrubRequests.tryEmit(cur.birthOffsetSeconds)
        }
    }

    fun updateBirthScrubOffsetSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(-1800, 1800)
        _scrubberState.update { it.copy(birthOffsetSeconds = clamped) }
        birthScrubRequests.tryEmit(clamped)
    }

    fun stepBirthScrubOffsetSeconds(deltaSeconds: Int) {
        updateBirthScrubOffsetSeconds(_scrubberState.value.birthOffsetSeconds + deltaSeconds)
    }

    fun resetBirthScrubOffset() {
        updateBirthScrubOffsetSeconds(0)
    }

    fun applyBirthScrubOffset() {
        val offsetSec = _scrubberState.value.birthOffsetSeconds
        if (offsetSec == 0) return
        val cur = _chartState.value
        val baseEpoch = LocationAndTimezoneService.localToEpochMillis(cur.dateTime, cur.utcOffsetMinutes)
        val shiftedEpoch = baseEpoch + offsetSec * 1000L
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = shiftedEpoch + cur.utcOffsetMinutes * 60_000L
        }
        val nextDt = LocalDateTimeParts(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            second = cal.get(Calendar.SECOND)
        )
        _scrubberState.update {
            it.copy(
                birthOffsetSeconds = 0,
                previewBodiesByRasi = emptyImmutableMap(),
                previewLagnaRasiIndex = null,
                lagnaSignChanged = false
            )
        }
        applyDateTimeChange(nextDt)
    }

    fun updateTransitScrubOffsetDays(days: Int) {
        val clamped = days.coerceIn(-1825, 1825)
        if (!_overlayTransitsState.value) _overlayTransitsState.value = true
        _scrubberState.update { it.copy(transitOffsetDays = clamped) }
        transitScrubRequests.tryEmit(clamped)
    }

    fun stepTransitScrubOffsetDays(deltaDays: Int) {
        updateTransitScrubOffsetDays(_scrubberState.value.transitOffsetDays + deltaDays)
    }

    fun resetTransitScrubToToday() {
        updateTransitScrubOffsetDays(0)
    }

    private suspend fun computeBirthScrubPreview(offsetSeconds: Int) {
        val cState = _chartState.value
        val result = withContext(Dispatchers.Default) {
            val baseEpoch = LocationAndTimezoneService.localToEpochMillis(cState.dateTime, cState.utcOffsetMinutes)
            val targetEpoch = baseEpoch + offsetSeconds * 1000L
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = targetEpoch + cState.utcOffsetMinutes * 60_000L
            }
            val dtText = "%02d/%02d/%04d %02d:%02d:%02d".format(
                Locale.US,
                cal.get(Calendar.DAY_OF_MONTH),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.YEAR),
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE),
                cal.get(Calendar.SECOND)
            )
            val previewChart = if (offsetSeconds == 0) {
                cState.chart
            } else {
                EphemerisEngine.calculateChart(
                    epochMillis = targetEpoch,
                    latDeg = cState.latitude,
                    lonDeg = cState.longitude,
                    ayanamsaType = cState.ayanamsa,
                    nodeType = cState.nodeType
                )
            }
            val (vargaMap, lagnaIdx) = if (offsetSeconds == 0) {
                emptyImmutableMap<Int, ImmutableList<PlanetaryPosition>>() to null
            } else {
                val pair = computeVargaDistribution(previewChart, VargaType.D1)
                pair.first to pair.second
            }
            val bal = VimshottariDashaEngine.buildTree(targetEpoch, previewChart.moon.siderealLongitude).balanceAtBirth
            val lagna = previewChart.lagna
            val moon = previewChart.moon
            ScrubBirthBundle(
                bodiesByRasi = vargaMap,
                lagnaRasiIdx = lagnaIdx,
                lagnaChanged = offsetSeconds != 0 && lagna.rasiIndex != cState.chart.lagna.rasiIndex,
                lagnaEn = "${lagna.rasi.enName} ${lagna.formatCompactDeg()}",
                lagnaTa = "${lagna.rasi.taName} ${lagna.formatCompactDeg()}",
                moonEn = "${moon.rasi.enName} ${moon.formatCompactDeg()} • ${moon.nakshatra.enName} (${moon.pada})",
                moonTa = "${moon.rasi.taName} ${moon.formatCompactDeg()} • ${moon.nakshatra.taName} (${moon.pada})",
                dashaBalEn = "${bal.lord.enName} ${bal.years}y ${bal.months}m ${bal.days}d",
                dashaBalTa = "${bal.lord.taName} ${bal.years}ஆ ${bal.months}மா ${bal.days}நா",
                dtText = dtText
            )
        }
        _scrubberState.update { cur ->
            if (!cur.isExpanded || cur.mode != ScrubberMode.BIRTH_OFFSET) return@update cur
            cur.copy(
                previewBodiesByRasi = result.bodiesByRasi,
                previewLagnaRasiIndex = result.lagnaRasiIdx,
                lagnaSignChanged = result.lagnaChanged,
                previewLagnaTextEn = result.lagnaEn,
                previewLagnaTextTa = result.lagnaTa,
                previewMoonTextEn = result.moonEn,
                previewMoonTextTa = result.moonTa,
                previewDashaBalEn = result.dashaBalEn,
                previewDashaBalTa = result.dashaBalTa,
                previewDateTimeText = result.dtText
            )
        }
    }

    private suspend fun computeTransitScrubPreview(offsetDays: Int) {
        val cState = _chartState.value
        val natalChart = cState.chart
        val ayan = cState.ayanamsa
        val node = cState.nodeType
        val utcOff = cState.utcOffsetMinutes

        val result = withContext(Dispatchers.Default) {
            val targetMs = System.currentTimeMillis() + offsetDays.toLong() * 86_400_000L
            val jdUt = EphemerisEngine.epochMillisToJulianDayUt(targetMs)
            val jdTt = EphemerisEngine.julianDayTtFromUt(jdUt)
            val ayanDeg = EphemerisEngine.ayanamsaDegrees(jdTt, ayan)
            val deltaPsi = EphemerisEngine.computeNutationDeltaPsiDeg(jdTt)

            val rahuTrop = EphemerisEngine.grahaTropicalLongitude(Graha.RAHU, jdTt, node)
            val ketuTrop = EphemerisEngine.normalize360(rahuTrop + 180.0)
            val rahuRetro = EphemerisEngine.isRetrograde(Graha.RAHU, jdTt, node, rahuTrop)

            val overlayPositions = ArrayList<PlanetaryPosition>(5)
            for (g in Graha.OVERLAY_TRANSITS) {
                val trop = when (g) {
                    Graha.RAHU -> rahuTrop
                    Graha.KETU -> ketuTrop
                    else -> EphemerisEngine.grahaTropicalLongitudeFast(g, jdTt, node, deltaPsi)
                }
                val retro = when (g) {
                    Graha.RAHU, Graha.KETU -> rahuRetro
                    else -> EphemerisEngine.isRetrograde(g, jdTt, node, trop)
                }
                overlayPositions += EphemerisEngine.buildPosition(g, trop, ayanDeg, retro)
            }
            val grouped = overlayPositions
                .groupBy { it.rasiIndex }
                .mapValues { (_, list) -> list.toImmutableList() }
                .toImmutableMap()

            // Detect ±1.0° Exact Hit against any Natal Planet or Natal Lagna
            var bestOrb = 1.0001
            var hitTransit: Graha? = null
            var hitNatal: Graha? = null
            for (tPos in overlayPositions) {
                for (nPos in natalChart.positions) {
                    val orb = abs(EphemerisEngine.wrappedAngleDelta(tPos.siderealLongitude, nPos.siderealLongitude))
                    if (orb <= 1.0 && orb < bestOrb) {
                        bestOrb = orb
                        hitTransit = tPos.graha
                        hitNatal = nPos.graha
                    }
                }
            }
            val hitEn = if (hitTransit != null && hitNatal != null) {
                "${hitTransit.enTransitCode} ↔ ${hitNatal.enName} (${"%.2f".format(Locale.US, bestOrb)}°)"
            } else null
            val hitTa = if (hitTransit != null && hitNatal != null) {
                "${hitTransit.taTransitCode} ↔ ${hitNatal.taName} (${"%.2f".format(Locale.US, bestOrb)}°)"
            } else null

            ScrubTransitBundle(
                targetMs = targetMs,
                dateText = formatTimestampShort(targetMs, utcOff),
                overlayMap = grouped,
                hasHit = hitTransit != null,
                hitEn = hitEn,
                hitTa = hitTa
            )
        }
        _scrubberState.update { cur ->
            if (!cur.isExpanded || cur.mode != ScrubberMode.TRANSIT_MOTION) return@update cur
            cur.copy(
                transitTargetEpochMillis = result.targetMs,
                transitDateText = result.dateText,
                scrubbedOverlayByRasi = result.overlayMap,
                hasExactHit = result.hasHit,
                exactHitEn = result.hitEn,
                exactHitTa = result.hitTa
            )
        }
    }

    private data class ScrubBirthBundle(
        val bodiesByRasi: ImmutableMap<Int, ImmutableList<PlanetaryPosition>>,
        val lagnaRasiIdx: Int?,
        val lagnaChanged: Boolean,
        val lagnaEn: String,
        val lagnaTa: String,
        val moonEn: String,
        val moonTa: String,
        val dashaBalEn: String,
        val dashaBalTa: String,
        val dtText: String
    )

    private data class ScrubTransitBundle(
        val targetMs: Long,
        val dateText: String,
        val overlayMap: ImmutableMap<Int, ImmutableList<PlanetaryPosition>>,
        val hasHit: Boolean,
        val hitEn: String?,
        val hitTa: String?
    )

    // ---- Transits (Gochara / Peyarchi — Memoized by (epochDay, ayanamsa, nodeType)) ----

    fun toggleOverlayTransits() {
        _overlayTransitsState.update { !it }
    }

    fun resetTransitsToToday() {
        refreshTransits(targetEpochMillis = System.currentTimeMillis(), syncedDateLabel = null)
    }

    private fun refreshTransits(targetEpochMillis: Long, syncedDateLabel: String?) {
        transitJob?.cancel()
        val cState = _chartState.value
        val natalMoonRasi = cState.chart.moon.rasiIndex
        val ayan = cState.ayanamsa
        val node = cState.nodeType
        val utcOffsetMin = cState.utcOffsetMinutes

        transitJob = viewModelScope.launch {
            _transitsState.update { it.copy(isLoadingTransits = true, transitTargetDateLabel = syncedDateLabel) }
            val result = withContext(Dispatchers.Default) {
                val snapshot = GocharaEngine.computeGocharaSnapshot(
                    targetEpochMillis = targetEpochMillis,
                    natalMoonRasiIndex = natalMoonRasi,
                    ayanamsaType = ayan,
                    nodeType = node,
                    isSyncedToDashaDate = syncedDateLabel != null
                )
                val formattedCards = formatTransitCards(snapshot.cards, utcOffsetMin)
                val overlayByRasi = snapshot.overlayPositions.values
                    .groupBy { it.rasiIndex }
                    .mapValues { (_, list) -> list.toImmutableList() }
                    .toImmutableMap()
                Triple(snapshot, formattedCards, overlayByRasi)
            }
            _transitsState.update {
                it.copy(
                    gocharaSnapshot = result.first,
                    formattedCards = result.second,
                    overlayByRasi = result.third,
                    isLoadingTransits = false,
                    transitTargetDateLabel = syncedDateLabel
                )
            }
        }
    }

    // ---- 5-Level Vimshottari Dasha (Flattened Virtualized Rows on Dispatchers.Default) ----

    fun toggleDashaNode(node: DashaNode) {
        if (node.level >= 5) return
        val cur = _dashaState.value
        val utcOffsetMin = _chartState.value.utcOffsetMinutes
        val nowMs = System.currentTimeMillis()

        viewModelScope.launch {
            val isAlreadyExpanded = node.id in cur.expandedDashaIds
            val (nextExpanded, nextChildrenMap, flatRows) = withContext(Dispatchers.Default) {
                if (isAlreadyExpanded) {
                    val exp = (cur.expandedDashaIds.set - node.id).toImmutableSet()
                    val flat = flattenDashaTree(
                        tree = cur.dashaTree,
                        expandedIds = exp.set,
                        childrenMap = cur.dashaChildrenMap.map,
                        highlightedId = cur.highlightedDashaId,
                        targetLookupMillis = cur.targetLookupMillis,
                        targetLookupDateLabel = cur.targetLookupDateLabel,
                        utcOffsetMinutes = utcOffsetMin,
                        nowMs = nowMs
                    )
                    Triple(exp, cur.dashaChildrenMap, flat)
                } else {
                    val updatedMap = if (cur.dashaChildrenMap.map.containsKey(node.id)) {
                        cur.dashaChildrenMap
                    } else {
                        val children = VimshottariDashaEngine.computeChildren(node, cur.dashaTree.birthEpochMillis)
                        (cur.dashaChildrenMap.map + (node.id to children.toImmutableList())).toImmutableMap()
                    }
                    val exp = (cur.expandedDashaIds.set + node.id).toImmutableSet()
                    val flat = flattenDashaTree(
                        tree = cur.dashaTree,
                        expandedIds = exp.set,
                        childrenMap = updatedMap.map,
                        highlightedId = cur.highlightedDashaId,
                        targetLookupMillis = cur.targetLookupMillis,
                        targetLookupDateLabel = cur.targetLookupDateLabel,
                        utcOffsetMinutes = utcOffsetMin,
                        nowMs = nowMs
                    )
                    Triple(exp, updatedMap, flat)
                }
            }
            _dashaState.update {
                it.copy(
                    expandedDashaIds = nextExpanded,
                    dashaChildrenMap = nextChildrenMap,
                    flatVisibleRows = flatRows
                )
            }
        }
    }

    fun jumpToCurrentDasha() {
        val nowMs = System.currentTimeMillis()
        expandAndFocusDashaTimestampAsync(
            targetMillis = nowMs,
            isCustomLookup = false,
            formattedDateLabel = null
        )
        refreshTransits(targetEpochMillis = nowMs, syncedDateLabel = null)
    }

    fun clearDashaLookupError() {
        if (_dashaState.value.dashaLookupError != null) {
            _dashaState.update { it.copy(dashaLookupError = null) }
        }
    }

    fun submitDashaDateLookup(rawDigits: String) {
        val lang = _appearanceState.value.language
        val digits = rawDigits.filter { it in '0'..'9' }.take(8)
        if (digits.length != 8) {
            _dashaState.update {
                it.copy(
                    dashaLookupError = BilingualStrings.t(
                        lang,
                        "Enter 8 digits (DD/MM/YYYY)",
                        "8 இலக்க தேதி (DD/MM/YYYY) உள்ளிடவும்"
                    )
                )
            }
            return
        }
        val dd = digits.substring(0, 2).toInt()
        val mm = digits.substring(2, 4).toInt()
        val yyyy = digits.substring(4, 8).toInt()
        if (mm !in 1..12 || dd !in 1..LocationAndTimezoneService.maxDaysInMonth(yyyy, mm) || yyyy !in 1800..2250) {
            _dashaState.update {
                it.copy(
                    dashaLookupError = BilingualStrings.t(lang, "Invalid date", "தவறான தேதி")
                )
            }
            return
        }

        val formattedLabel = "%02d/%02d/%04d".format(Locale.US, dd, mm, yyyy)
        val utcOffsetMin = _chartState.value.utcOffsetMinutes
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(yyyy, mm - 1, dd, 12, 0, 0)
        val targetMs = cal.timeInMillis - utcOffsetMin * 60_000L

        expandAndFocusDashaTimestampAsync(
            targetMillis = targetMs,
            isCustomLookup = true,
            formattedDateLabel = formattedLabel
        )
    }

    fun clearDashaLookup() {
        val cur = _dashaState.value
        val utcOffsetMin = _chartState.value.utcOffsetMinutes
        val nowMs = System.currentTimeMillis()
        viewModelScope.launch {
            val flat = withContext(Dispatchers.Default) {
                flattenDashaTree(
                    tree = cur.dashaTree,
                    expandedIds = cur.expandedDashaIds.set,
                    childrenMap = cur.dashaChildrenMap.map,
                    highlightedId = null,
                    targetLookupMillis = null,
                    targetLookupDateLabel = null,
                    utcOffsetMinutes = utcOffsetMin,
                    nowMs = nowMs
                )
            }
            _dashaState.update {
                it.copy(
                    lookupResetToken = it.lookupResetToken + 1,
                    dashaLookupError = null,
                    dashaLookupSummary = null,
                    targetLookupMillis = null,
                    targetLookupDateLabel = null,
                    highlightedDashaId = null,
                    flatVisibleRows = flat
                )
            }
            syncDashaSpotlightAsync()
        }
        resetTransitsToToday()
    }

    fun consumeScrollToDashaEvent() {
        _dashaState.update { it.copy(scrollToDashaIdEvent = null) }
    }

    private fun expandAndFocusDashaTimestampAsync(
        targetMillis: Long,
        isCustomLookup: Boolean,
        formattedDateLabel: String?
    ) {
        dashaExpandJob?.cancel()
        val cur = _dashaState.value
        val tree = cur.dashaTree
        val lang = _appearanceState.value.language
        val utcOffsetMin = _chartState.value.utcOffsetMinutes
        val nowMs = System.currentTimeMillis()

        dashaExpandJob = viewModelScope.launch {
            val computed = withContext(Dispatchers.Default) {
                val path = VimshottariDashaEngine.findActiveAntaramPath(tree, targetMillis)
                    ?: return@withContext null
                val bhuktis = VimshottariDashaEngine.computeChildren(path.maha, tree.birthEpochMillis).toImmutableList()
                val antarams = VimshottariDashaEngine.computeChildren(path.bhukti, tree.birthEpochMillis).toImmutableList()
                val nextExpanded = setOf(path.maha.id, path.bhukti.id).toImmutableSet()
                val nextChildren = (cur.dashaChildrenMap.map +
                    (path.maha.id to bhuktis) +
                    (path.bhukti.id to antarams)).toImmutableMap()
                val targetLookupMs = if (isCustomLookup) targetMillis else null
                val targetLabel = if (isCustomLookup) formattedDateLabel else null
                val flatRows = flattenDashaTree(
                    tree = tree,
                    expandedIds = nextExpanded.set,
                    childrenMap = nextChildren.map,
                    highlightedId = path.antaram.id,
                    targetLookupMillis = targetLookupMs,
                    targetLookupDateLabel = targetLabel,
                    utcOffsetMinutes = utcOffsetMin,
                    nowMs = nowMs
                )
                DashaExpandBundle(path, nextExpanded, nextChildren, flatRows)
            }

            if (computed == null) {
                if (isCustomLookup) {
                    _dashaState.update {
                        it.copy(
                            dashaLookupError = BilingualStrings.t(
                                lang,
                                "Date outside 120-year Dasha span",
                                "120 ஆண்டு தசை வரம்பிற்கு வெளியே உள்ளது"
                            )
                        )
                    }
                }
                return@launch
            }

            _dashaState.update { state ->
                state.copy(
                    expandedDashaIds = computed.expandedIds,
                    dashaChildrenMap = computed.childrenMap,
                    flatVisibleRows = computed.flatRows,
                    highlightedDashaId = computed.path.antaram.id,
                    targetLookupMillis = if (isCustomLookup) targetMillis else null,
                    targetLookupDateLabel = if (isCustomLookup) formattedDateLabel else null,
                    dashaLookupSummary = if (isCustomLookup) computed.path else null,
                    dashaLookupError = null,
                    scrollToDashaIdEvent = computed.path.antaram.id
                )
            }

            if (isCustomLookup && formattedDateLabel != null) {
                refreshTransits(targetEpochMillis = targetMillis, syncedDateLabel = formattedDateLabel)
            }
            syncDashaSpotlightAsync()
        }
    }

    private fun resetDashaExpansionState(clearInputField: Boolean) {
        _dashaState.update {
            it.copy(
                expandedDashaIds = emptyImmutableSet(),
                dashaChildrenMap = emptyImmutableMap(),
                highlightedDashaId = null,
                targetLookupMillis = null,
                targetLookupDateLabel = null,
                lookupResetToken = if (clearInputField) it.lookupResetToken + 1 else it.lookupResetToken,
                dashaLookupSummary = null,
                dashaLookupError = null,
                scrollToDashaIdEvent = null
            )
        }
    }

    // ---- Saved Profiles & Deep Link (Persistence Strictly on Dispatchers.IO) ----

    fun saveCurrentChartAsProfile(name: String, notes: String, overwriteId: String? = null) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val cur = _chartState.value
        val lang = _appearanceState.value.language
        val profile = SavedProfile(
            id = overwriteId ?: UUID.randomUUID().toString(),
            name = cleanName,
            notes = notes.trim(),
            dateTime = cur.dateTime,
            utcOffsetMinutes = cur.utcOffsetMinutes,
            ianaTimezone = cur.ianaTimezone,
            cityName = cur.cityName,
            latitude = cur.latitude,
            longitude = cur.longitude,
            ayanamsa = cur.ayanamsa,
            nodeType = cur.nodeType,
            updatedAtMillis = System.currentTimeMillis()
        )
        val updated = (cur.savedProfiles.items.filterNot { it.id == profile.id } + profile)
            .sortedByDescending { it.updatedAtMillis }
        _chartState.update {
            it.copy(
                savedProfiles = updated.toImmutableList(),
                activeProfileId = profile.id,
                activeProfileName = profile.name,
                snackbarMessage = BilingualStrings.t(
                    lang,
                    "Saved \"${profile.name}\"",
                    "\"${profile.name}\" சேமிக்கப்பட்டது"
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveProfiles(updated)
        }
    }

    fun loadProfile(profile: SavedProfile) {
        val resolved = LocationAndTimezoneService.computeHistoricalOffset(
            profile.ianaTimezone,
            profile.dateTime
        )
        _appModeState.value = AppMode.BIRTH_CHART
        _chartState.update {
            it.copy(
                dateTime = profile.dateTime,
                dateDisplayText = formatDateDisplay(profile.dateTime),
                timeDisplayText = formatTimeDisplay(profile.dateTime),
                ageBadgeEn = AgeFormatter.formatAgeBadge(profile.dateTime, AppLanguage.EN),
                ageBadgeTa = AgeFormatter.formatAgeBadge(profile.dateTime, AppLanguage.TA),
                courtyardDateTimeText = formatCourtyardDateTime(profile.dateTime),
                courtyardCoordsText = formatCoordsDisplay(profile.latitude, profile.longitude),
                utcOffsetMinutes = profile.utcOffsetMinutes,
                utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(profile.utcOffsetMinutes),
                ianaTimezone = profile.ianaTimezone,
                zoneAbbreviation = resolved.zoneAbbreviation,
                isTimezoneManualOverride = false,
                cityName = profile.cityName,
                latitude = profile.latitude,
                longitude = profile.longitude,
                latitudeText = "%.4f".format(Locale.US, profile.latitude),
                longitudeText = "%.4f".format(Locale.US, profile.longitude),
                ayanamsa = profile.ayanamsa,
                nodeType = profile.nodeType,
                activeProfileId = profile.id,
                activeProfileName = profile.name
            )
        }
        resetDashaExpansionState(clearInputField = true)
        recomputeBirthChartAndDashaAsync(resetVargaAndDrishti = true)
    }

    fun renameOrUpdateProfile(profileId: String, newName: String, newNotes: String, updateWithCurrentInputs: Boolean) {
        val cleanName = newName.trim()
        if (cleanName.isBlank()) return
        val cur = _chartState.value
        val existing = cur.savedProfiles.items.firstOrNull { it.id == profileId } ?: return
        val updatedProfile = if (updateWithCurrentInputs) {
            existing.copy(
                name = cleanName,
                notes = newNotes.trim(),
                dateTime = cur.dateTime,
                utcOffsetMinutes = cur.utcOffsetMinutes,
                ianaTimezone = cur.ianaTimezone,
                cityName = cur.cityName,
                latitude = cur.latitude,
                longitude = cur.longitude,
                ayanamsa = cur.ayanamsa,
                nodeType = cur.nodeType,
                updatedAtMillis = System.currentTimeMillis()
            )
        } else {
            existing.copy(
                name = cleanName,
                notes = newNotes.trim(),
                updatedAtMillis = System.currentTimeMillis()
            )
        }
        val list = cur.savedProfiles.items.map { if (it.id == profileId) updatedProfile else it }
            .sortedByDescending { it.updatedAtMillis }
        _chartState.update {
            it.copy(
                savedProfiles = list.toImmutableList(),
                activeProfileName = if (it.activeProfileId == profileId) updatedProfile.name else it.activeProfileName
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveProfiles(list)
        }
    }

    fun deleteProfile(profileId: String) {
        val cur = _chartState.value
        val list = cur.savedProfiles.items.filterNot { it.id == profileId }
        _chartState.update {
            it.copy(
                savedProfiles = list.toImmutableList(),
                activeProfileId = if (it.activeProfileId == profileId) null else it.activeProfileId,
                activeProfileName = if (it.activeProfileId == profileId) null else it.activeProfileName
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveProfiles(list)
        }
    }

    fun backupProfilesToUri(context: Context, uri: Uri) {
        val profiles = _chartState.value.savedProfiles.items
        val lang = _appearanceState.value.language
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.serializeProfilesForBackup(profiles)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: throw IllegalStateException("Unable to open destination file.")
                    profiles.size
                }
            }
            result.fold(
                onSuccess = { count ->
                    _chartState.update {
                        it.copy(
                            snackbarMessage = BilingualStrings.t(
                                lang,
                                "Backed up $count profile${if (count == 1) "" else "s"} to JSON",
                                "$count ஜாதகங்கள் JSON காப்புப்பிரதி எடுக்கப்பட்டன"
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _chartState.update {
                        it.copy(
                            snackbarMessage = BilingualStrings.t(
                                lang,
                                "Backup failed: ${err.message ?: "Unable to write file"}",
                                "காப்புப்பிரதி தோல்வி: ${err.message ?: "கோப்பு பிழை"}"
                            )
                        )
                    }
                }
            )
        }
    }

    fun restoreProfilesFromUri(context: Context, uri: Uri) {
        val lang = _appearanceState.value.language
        val existing = _chartState.value.savedProfiles.items
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val rawText = context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: throw IllegalStateException("Unable to read selected file.")
                    val imported = repository.parseBackupJson(rawText)
                    val mergeResult = repository.mergeProfiles(existing, imported)
                    if (mergeResult.addedCount > 0) {
                        repository.saveProfiles(mergeResult.merged)
                    }
                    mergeResult
                }
            }
            result.fold(
                onSuccess = { merge ->
                    val msg = if (merge.addedCount == 0 && merge.skippedDuplicates > 0) {
                        BilingualStrings.t(
                            lang,
                            "All ${merge.skippedDuplicates} profiles already exist (0 duplicates added)",
                            "அனைத்து ${merge.skippedDuplicates} ஜாதகங்களும் ஏற்கனவே உள்ளன"
                        )
                    } else if (merge.skippedDuplicates > 0) {
                        BilingualStrings.t(
                            lang,
                            "Restored ${merge.addedCount} new profile${if (merge.addedCount == 1) "" else "s"} (${merge.skippedDuplicates} duplicates skipped)",
                            "${merge.addedCount} புதிய ஜாதகங்கள் மீட்டெடுக்கப்பட்டன (${merge.skippedDuplicates} நகல்கள் தவிர்க்கப்பட்டன)"
                        )
                    } else {
                        BilingualStrings.t(
                            lang,
                            "Restored ${merge.addedCount} profile${if (merge.addedCount == 1) "" else "s"} from JSON",
                            "${merge.addedCount} ஜாதகங்கள் JSON இலிருந்து மீட்டெடுக்கப்பட்டன"
                        )
                    }
                    _chartState.update {
                        it.copy(
                            savedProfiles = merge.merged.toImmutableList(),
                            snackbarMessage = msg
                        )
                    }
                },
                onFailure = { err ->
                    _chartState.update {
                        it.copy(
                            snackbarMessage = BilingualStrings.t(
                                lang,
                                "Restore failed: ${err.message ?: "Invalid JSON backup file"}",
                                "மீட்டெடுப்பு தோல்வி: தவறான JSON கோப்பு"
                            )
                        )
                    }
                }
            )
        }
    }

    fun applyDeepLink(uri: Uri?) {
        val parsed = ProfileRepository.parseDeepLink(uri) ?: return
        val iana = parsed.ianaTimezone ?: LocationAndTimezoneService.offlineTimezoneForCoordinates(
            parsed.latitude,
            parsed.longitude
        )
        val resolved = LocationAndTimezoneService.computeHistoricalOffset(iana, parsed.dateTime)
        val offset = parsed.utcOffsetMinutes ?: resolved.offsetMinutes
        _appModeState.value = AppMode.BIRTH_CHART
        _chartState.update {
            it.copy(
                dateTime = parsed.dateTime,
                dateDisplayText = formatDateDisplay(parsed.dateTime),
                timeDisplayText = formatTimeDisplay(parsed.dateTime),
                ageBadgeEn = AgeFormatter.formatAgeBadge(parsed.dateTime, AppLanguage.EN),
                ageBadgeTa = AgeFormatter.formatAgeBadge(parsed.dateTime, AppLanguage.TA),
                courtyardDateTimeText = formatCourtyardDateTime(parsed.dateTime),
                courtyardCoordsText = formatCoordsDisplay(parsed.latitude, parsed.longitude),
                cityName = parsed.cityName ?: "Shared Location",
                latitude = parsed.latitude,
                longitude = parsed.longitude,
                latitudeText = "%.4f".format(Locale.US, parsed.latitude),
                longitudeText = "%.4f".format(Locale.US, parsed.longitude),
                ianaTimezone = iana,
                utcOffsetMinutes = offset,
                utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(offset),
                zoneAbbreviation = resolved.zoneAbbreviation,
                isTimezoneManualOverride = parsed.utcOffsetMinutes != null && parsed.utcOffsetMinutes != resolved.offsetMinutes,
                ayanamsa = parsed.ayanamsa,
                nodeType = parsed.nodeType,
                activeProfileId = null,
                activeProfileName = parsed.name
            )
        }
        resetDashaExpansionState(clearInputField = true)
        recomputeBirthChartAndDashaAsync(resetVargaAndDrishti = true)
    }

    fun buildShareSummaryText(): String {
        val s = _chartState.value
        val lang = _appearanceState.value.language
        return ProfileRepository.buildShareText(
            profileName = s.activeProfileName,
            dt = s.dateTime,
            utcOffsetMinutes = s.utcOffsetMinutes,
            ianaTimezone = s.ianaTimezone,
            lat = s.latitude,
            lon = s.longitude,
            city = s.cityName,
            chart = s.chart,
            lang = lang
        )
    }

    // ---- Mode 2: Reverse Time-Machine Sandbox (50ms Throttled Progress + Pre-formatted Results) ----

    fun selectPoolGraha(graha: Graha?) {
        _timeMachineState.update {
            it.copy(selectedPoolGraha = if (it.selectedPoolGraha == graha) null else graha)
        }
    }

    fun placeGrahaInRasi(graha: Graha, rasiIndex: Int) {
        val next = _timeMachineState.value.sandboxPlacements.map.toMutableMap()
        next[graha] = rasiIndex
        if (graha == Graha.RAHU) {
            next[Graha.KETU] = (rasiIndex + 6) % 12
        } else if (graha == Graha.KETU) {
            next[Graha.RAHU] = (rasiIndex + 6) % 12
        }
        val warning = ReverseTimeMachineEngine.checkElongationImpossibility(next)
        _timeMachineState.update {
            it.copy(
                sandboxPlacements = next.toImmutableMap(),
                selectedPoolGraha = null,
                tmElongationWarning = warning
            )
        }
    }

    fun removeSandboxGraha(graha: Graha) {
        val next = _timeMachineState.value.sandboxPlacements.map.toMutableMap()
        next.remove(graha)
        if (graha == Graha.RAHU) next.remove(Graha.KETU)
        if (graha == Graha.KETU) next.remove(Graha.RAHU)
        val warning = ReverseTimeMachineEngine.checkElongationImpossibility(next)
        _timeMachineState.update {
            it.copy(
                sandboxPlacements = next.toImmutableMap(),
                tmElongationWarning = warning
            )
        }
    }

    fun clearSandbox() {
        timeMachineJob?.cancel()
        _timeMachineState.update {
            it.copy(
                sandboxPlacements = emptyImmutableMap(),
                selectedPoolGraha = null,
                tmElongationWarning = ElongationWarning(false, false),
                tmMatches = emptyImmutableList(),
                formattedMatches = emptyImmutableList(),
                tmHasSearched = false,
                tmIsSearching = false,
                tmProgress = 0f,
                tmProgressPercent = 0
            )
        }
    }

    fun updateTimeMachineYears(startText: String, endText: String) {
        _timeMachineState.update {
            it.copy(
                tmStartYearText = startText.filter { ch -> ch.isDigit() }.take(4),
                tmEndYearText = endText.filter { ch -> ch.isDigit() }.take(4)
            )
        }
    }

    fun selectTimeMachineLocation(loc: CityLocation) {
        _timeMachineState.update { it.copy(tmLocation = loc) }
    }

    fun toggleTimeMachineOverridePartial(enabled: Boolean) {
        _timeMachineState.update { it.copy(tmOverridePartial = enabled) }
    }

    fun startTimeMachineSearch() {
        val tm = _timeMachineState.value
        val cState = _chartState.value
        if (tm.sandboxPlacements.isEmpty()) return
        val startY = tm.tmStartYearText.toIntOrNull()?.coerceIn(1800, 2200) ?: 1950
        val endY = tm.tmEndYearText.toIntOrNull()?.coerceIn(1800, 2200) ?: 2050
        val allowPartial = if (tm.tmElongationWarning.hasWarning) tm.tmOverridePartial else true
        val refLoc = tm.tmLocation

        timeMachineJob?.cancel()
        timeMachineJob = viewModelScope.launch {
            _timeMachineState.update {
                it.copy(
                    tmIsSearching = true,
                    tmProgress = 0.01f,
                    tmProgressPercent = 1,
                    tmHasSearched = true,
                    tmMatches = emptyImmutableList(),
                    formattedMatches = emptyImmutableList()
                )
            }

            // Throttle progress updates to <= 20Hz (50ms) using SystemClock.uptimeMillis()
            var lastEmitUptime = 0L
            val searchBundle = withContext(Dispatchers.Default) {
                val result = ReverseTimeMachineEngine.search(
                    placements = tm.sandboxPlacements.map,
                    startYear = startY,
                    endYear = endY,
                    refLat = refLoc.latitude,
                    refLon = refLoc.longitude,
                    ayanamsaType = cState.ayanamsa,
                    nodeType = cState.nodeType,
                    allowPartialFallback = allowPartial,
                    onProgress = { prog ->
                        val nowUp = SystemClock.uptimeMillis()
                        if (nowUp - lastEmitUptime >= 50L || prog >= 0.999f) {
                            lastEmitUptime = nowUp
                            val pct = (prog * 100f).toInt().coerceIn(0, 100)
                            _timeMachineState.update {
                                it.copy(tmProgress = prog, tmProgressPercent = pct)
                            }
                        }
                    }
                )
                val nowParts = LocationAndTimezoneService.nowInTimezone(refLoc.ianaTimezone)
                val refOffset = LocationAndTimezoneService.computeHistoricalOffset(
                    refLoc.ianaTimezone,
                    nowParts
                ).offsetMinutes
                val formatted = formatTimeMachineMatches(result.matches, refOffset)
                result to formatted
            }

            val (result, formatted) = searchBundle
            _timeMachineState.update {
                it.copy(
                    tmIsSearching = false,
                    tmProgress = 1f,
                    tmProgressPercent = 100,
                    tmMatches = result.matches.toImmutableList(),
                    formattedMatches = formatted,
                    tmIsPartialFallback = result.isPartialFallback,
                    tmTotalFound = result.totalFoundBeforeCap
                )
            }
        }
    }

    fun cancelTimeMachineSearch() {
        timeMachineJob?.cancel()
        _timeMachineState.update { it.copy(tmIsSearching = false) }
    }

    fun loadTimeMachineMatchIntoMode1(match: TimeMachineMatch) {
        val loc = _timeMachineState.value.tmLocation
        val targetEpoch = match.midMillis
        val approxParts = LocationAndTimezoneService.epochMillisToLocalParts(targetEpoch, 0)
        val resolved = LocationAndTimezoneService.computeHistoricalOffset(loc.ianaTimezone, approxParts)
        val localParts = LocationAndTimezoneService.epochMillisToLocalParts(targetEpoch, resolved.offsetMinutes)
        val exactResolved = LocationAndTimezoneService.computeHistoricalOffset(loc.ianaTimezone, localParts)

        _appModeState.value = AppMode.BIRTH_CHART
        _chartState.update {
            it.copy(
                dateTime = localParts,
                dateDisplayText = formatDateDisplay(localParts),
                timeDisplayText = formatTimeDisplay(localParts),
                ageBadgeEn = AgeFormatter.formatAgeBadge(localParts, AppLanguage.EN),
                ageBadgeTa = AgeFormatter.formatAgeBadge(localParts, AppLanguage.TA),
                courtyardDateTimeText = formatCourtyardDateTime(localParts),
                courtyardCoordsText = formatCoordsDisplay(loc.latitude, loc.longitude),
                cityName = loc.name,
                latitude = loc.latitude,
                longitude = loc.longitude,
                latitudeText = "%.4f".format(Locale.US, loc.latitude),
                longitudeText = "%.4f".format(Locale.US, loc.longitude),
                ianaTimezone = exactResolved.ianaTimezone,
                utcOffsetMinutes = exactResolved.offsetMinutes,
                utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(exactResolved.offsetMinutes),
                zoneAbbreviation = exactResolved.zoneAbbreviation,
                isTimezoneManualOverride = false,
                activeProfileId = null,
                activeProfileName = null
            )
        }
        resetDashaExpansionState(clearInputField = true)
        recomputeBirthChartAndDashaAsync(resetVargaAndDrishti = true)
    }

    // ---- Mode 3: Lagna & Dasha Match (Porutham — Strictly Dispatchers.Default) ----

    fun loadSavedProfileIntoPorutham(isBride: Boolean, profile: SavedProfile) {
        val nextPerson = PoruthamPersonState(
            profileName = profile.name,
            dateTime = profile.dateTime,
            dateDisplayText = formatDateDisplay(profile.dateTime),
            timeDisplayText = formatTimeDisplay(profile.dateTime),
            ageBadgeEn = AgeFormatter.formatAgeBadge(profile.dateTime, AppLanguage.EN),
            ageBadgeTa = AgeFormatter.formatAgeBadge(profile.dateTime, AppLanguage.TA),
            cityName = profile.cityName,
            latitude = profile.latitude,
            longitude = profile.longitude,
            ianaTimezone = profile.ianaTimezone,
            utcOffsetMinutes = profile.utcOffsetMinutes,
            utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(profile.utcOffsetMinutes)
        )
        _poruthamState.update {
            if (isBride) it.copy(bride = nextPerson) else it.copy(groom = nextPerson)
        }
        recomputePoruthamAsync()
    }

    fun updatePoruthamDate(isBride: Boolean, year: Int, month: Int, day: Int) {
        val person = if (isBride) _poruthamState.value.bride else _poruthamState.value.groom
        val safeDay = day.coerceIn(1, LocationAndTimezoneService.maxDaysInMonth(year, month))
        val nextDt = person.dateTime.copy(year = year, month = month, day = safeDay)
        val resolved = LocationAndTimezoneService.computeHistoricalOffset(person.ianaTimezone, nextDt)
        val updated = person.copy(
            profileName = null,
            dateTime = nextDt,
            dateDisplayText = formatDateDisplay(nextDt),
            ageBadgeEn = AgeFormatter.formatAgeBadge(nextDt, AppLanguage.EN),
            ageBadgeTa = AgeFormatter.formatAgeBadge(nextDt, AppLanguage.TA),
            utcOffsetMinutes = resolved.offsetMinutes,
            utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(resolved.offsetMinutes)
        )
        _poruthamState.update {
            if (isBride) it.copy(bride = updated) else it.copy(groom = updated)
        }
        recomputePoruthamAsync()
    }

    fun updatePoruthamTime(isBride: Boolean, hour: Int, minute: Int, second: Int) {
        val person = if (isBride) _poruthamState.value.bride else _poruthamState.value.groom
        val nextDt = person.dateTime.copy(
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            second = second.coerceIn(0, 59)
        )
        val updated = person.copy(
            profileName = null,
            dateTime = nextDt,
            timeDisplayText = formatTimeDisplay(nextDt)
        )
        _poruthamState.update {
            if (isBride) it.copy(bride = updated) else it.copy(groom = updated)
        }
        recomputePoruthamAsync()
    }

    fun selectPoruthamCity(isBride: Boolean, city: CityLocation) {
        val person = if (isBride) _poruthamState.value.bride else _poruthamState.value.groom
        val resolved = LocationAndTimezoneService.computeHistoricalOffset(city.ianaTimezone, person.dateTime)
        val updated = person.copy(
            profileName = null,
            cityName = city.name,
            latitude = city.latitude,
            longitude = city.longitude,
            ianaTimezone = resolved.ianaTimezone,
            utcOffsetMinutes = resolved.offsetMinutes,
            utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(resolved.offsetMinutes)
        )
        _poruthamState.update {
            if (isBride) it.copy(bride = updated) else it.copy(groom = updated)
        }
        recomputePoruthamAsync()
    }

    fun swapPoruthamCharts() {
        _poruthamState.update {
            it.copy(bride = it.groom, groom = it.bride)
        }
        recomputePoruthamAsync()
    }

    fun updatePoruthamStartYear(year: Int) {
        val clamped = year.coerceIn(1980, 2060)
        if (clamped == _poruthamState.value.matchStartYear) return
        _poruthamState.update { it.copy(matchStartYear = clamped) }
        recomputePoruthamAsync()
    }

    fun togglePoruthamSideBySideCharts() {
        _poruthamState.update { it.copy(showSideBySideCharts = !it.showSideBySideCharts) }
    }

    private fun recomputePoruthamAsync() {
        poruthamJob?.cancel()
        val pState = _poruthamState.value
        val cState = _chartState.value
        val ayan = cState.ayanamsa
        val node = cState.nodeType
        val brideIn = pState.bride
        val groomIn = pState.groom
        val startYear = pState.matchStartYear

        poruthamJob = viewModelScope.launch {
            _poruthamState.update { it.copy(isComputing = true) }
            val computed = withContext(Dispatchers.Default) {
                val brideEpoch = LocationAndTimezoneService.localToEpochMillis(brideIn.dateTime, brideIn.utcOffsetMinutes)
                val groomEpoch = LocationAndTimezoneService.localToEpochMillis(groomIn.dateTime, groomIn.utcOffsetMinutes)
                val brideChart = EphemerisEngine.calculateChart(
                    epochMillis = brideEpoch,
                    latDeg = brideIn.latitude,
                    lonDeg = brideIn.longitude,
                    ayanamsaType = ayan,
                    nodeType = node
                )
                val groomChart = EphemerisEngine.calculateChart(
                    epochMillis = groomEpoch,
                    latDeg = groomIn.latitude,
                    lonDeg = groomIn.longitude,
                    ayanamsaType = ayan,
                    nodeType = node
                )
                val brideDasha = VimshottariDashaEngine.buildTree(brideEpoch, brideChart.moon.siderealLongitude)
                val groomDasha = VimshottariDashaEngine.buildTree(groomEpoch, groomChart.moon.siderealLongitude)
                val (brideD1Map, brideLagnaIdx) = computeVargaDistribution(brideChart, VargaType.D1)
                val (groomD1Map, groomLagnaIdx) = computeVargaDistribution(groomChart, VargaType.D1)
                val analysis = PoruthamEngine.analyze(
                    brideChart = brideChart,
                    brideDashaTree = brideDasha,
                    groomChart = groomChart,
                    groomDashaTree = groomDasha,
                    matchStartYear = startYear
                )
                ComputedPoruthamBundle(
                    brideChart = brideChart,
                    brideD1 = brideD1Map,
                    brideLagnaIdx = brideLagnaIdx,
                    groomChart = groomChart,
                    groomD1 = groomD1Map,
                    groomLagnaIdx = groomLagnaIdx,
                    analysis = analysis
                )
            }

            _poruthamState.update { cur ->
                cur.copy(
                    bride = cur.bride.copy(
                        chart = computed.brideChart,
                        d1BodiesByRasi = computed.brideD1,
                        lagnaRasiIndex = computed.brideLagnaIdx
                    ),
                    groom = cur.groom.copy(
                        chart = computed.groomChart,
                        d1BodiesByRasi = computed.groomD1,
                        lagnaRasiIndex = computed.groomLagnaIdx
                    ),
                    isComputing = false,
                    hasComputed = true,
                    analysis = computed.analysis,
                    clashChecks = computed.analysis.clashChecks.toImmutableList(),
                    timelineSegments = computed.analysis.timelineSegments.toImmutableList(),
                    asymmetricClashes = computed.analysis.asymmetricClashes.toImmutableList(),
                    doubleChallengingWindows = computed.analysis.doubleChallengingWindows.toImmutableList(),
                    dashaSandhiOverlaps = computed.analysis.dashaSandhiOverlaps.toImmutableList()
                )
            }
        }
    }

    private data class ComputedPoruthamBundle(
        val brideChart: ChartCalculation,
        val brideD1: ImmutableMap<Int, ImmutableList<PlanetaryPosition>>,
        val brideLagnaIdx: Int,
        val groomChart: ChartCalculation,
        val groomD1: ImmutableMap<Int, ImmutableList<PlanetaryPosition>>,
        val groomLagnaIdx: Int,
        val analysis: PoruthamAnalysis
    )

    // ---- Drawer Screen #2: Panchangam & Hora (Strictly Dispatchers.Default) ----

    fun stepPanchangamDay(deltaDays: Int) {
        val next = PanchangamEngine.shiftDateByDays(_panchangamState.value.selectedDate, deltaDays)
        _panchangamState.update { it.copy(selectedDate = next) }
        recomputePanchangamAsync()
    }

    fun setPanchangamToday() {
        val tz = _panchangamState.value.ianaTimezone
        val today = LocationAndTimezoneService.nowInTimezone(tz).copy(hour = 12, minute = 0, second = 0)
        val resolved = LocationAndTimezoneService.computeHistoricalOffset(tz, today)
        _panchangamState.update {
            it.copy(
                selectedDate = today,
                utcOffsetMinutes = resolved.offsetMinutes,
                utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(resolved.offsetMinutes)
            )
        }
        recomputePanchangamAsync()
    }

    fun setPanchangamDate(year: Int, month: Int, day: Int) {
        val safeDay = day.coerceIn(1, LocationAndTimezoneService.maxDaysInMonth(year, month))
        val next = LocalDateTimeParts(year, month, safeDay, 12, 0, 0)
        val resolved = LocationAndTimezoneService.computeHistoricalOffset(_panchangamState.value.ianaTimezone, next)
        _panchangamState.update {
            it.copy(
                selectedDate = next,
                utcOffsetMinutes = resolved.offsetMinutes,
                utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(resolved.offsetMinutes)
            )
        }
        recomputePanchangamAsync()
    }

    fun selectPanchangamCity(city: CityLocation) {
        val dt = _panchangamState.value.selectedDate
        val resolved = LocationAndTimezoneService.computeHistoricalOffset(city.ianaTimezone, dt)
        _panchangamState.update {
            it.copy(
                cityName = city.name,
                latitude = city.latitude,
                longitude = city.longitude,
                ianaTimezone = resolved.ianaTimezone,
                utcOffsetMinutes = resolved.offsetMinutes,
                utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(resolved.offsetMinutes)
            )
        }
        recomputePanchangamAsync()
    }

    fun togglePanchangamHoraExpanded() {
        _panchangamState.update { it.copy(isHoraListExpanded = !it.isHoraListExpanded) }
    }

    private fun recomputePanchangamAsync() {
        panchangamJob?.cancel()
        val pState = _panchangamState.value
        val ayan = _chartState.value.ayanamsa
        val saved = _chartState.value.savedProfiles.items

        panchangamJob = viewModelScope.launch {
            _panchangamState.update { it.copy(isComputing = true) }
            val snap = withContext(Dispatchers.Default) {
                PanchangamEngine.computePanchangam(
                    date = pState.selectedDate,
                    latDeg = pState.latitude,
                    lonDeg = pState.longitude,
                    utcOffsetMinutes = pState.utcOffsetMinutes,
                    ayanamsaType = ayan,
                    savedProfiles = saved,
                    nowEpochMillis = System.currentTimeMillis()
                )
            }
            _panchangamState.update {
                it.copy(
                    isComputing = false,
                    hasComputed = true,
                    snapshot = snap
                )
            }
        }
    }

    // ---- Native PNG & 2-Page A4 PDF Export (Off-Main-Thread Default/IO) ----

    fun requestExport(context: Context, format: ExportFormat, isDarkTheme: Boolean) {
        if (_chartState.value.isExporting) return
        val s = _chartState.value
        val d = _dashaState.value
        val lang = _appearanceState.value.language
        val payload = ExportPayload(
            profileName = s.activeProfileName,
            dateTime = s.dateTime,
            utcOffsetMinutes = s.utcOffsetMinutes,
            ianaTimezone = s.ianaTimezone,
            cityName = s.cityName,
            latitude = s.latitude,
            longitude = s.longitude,
            chart = s.chart,
            dashaTree = d.dashaTree,
            nowEpochMillis = System.currentTimeMillis(),
            isDarkTheme = isDarkTheme,
            language = lang
        )
        viewModelScope.launch {
            _chartState.update { it.copy(isExporting = true) }
            try {
                val generated = ExportEngine.generateExport(context, payload, format)
                _chartState.update { it.copy(isExporting = false, pendingExportFile = generated) }
            } catch (e: Throwable) {
                _chartState.update {
                    it.copy(
                        isExporting = false,
                        snackbarMessage = "Export failed: ${e.message ?: "Unknown error"}"
                    )
                }
            }
        }
    }

    fun savePendingExportToDevice(context: Context) {
        val pending = _chartState.value.pendingExportFile ?: return
        val lang = _appearanceState.value.language
        _chartState.update { it.copy(pendingExportFile = null) }
        viewModelScope.launch {
            try {
                val savedPath = ExportEngine.saveToDeviceDownloads(context, pending)
                _chartState.update {
                    it.copy(
                        snackbarMessage = BilingualStrings.t(
                            lang,
                            "Saved to $savedPath",
                            "சேமிக்கப்பட்டது: $savedPath"
                        )
                    )
                }
            } catch (e: Throwable) {
                _chartState.update {
                    it.copy(snackbarMessage = "Save failed: ${e.message}")
                }
            }
        }
    }

    fun sharePendingExport(context: Context) {
        val pending = _chartState.value.pendingExportFile ?: return
        _chartState.update { it.copy(pendingExportFile = null) }
        try {
            ExportEngine.launchShareIntent(context, pending)
        } catch (e: Throwable) {
            _chartState.update { it.copy(snackbarMessage = "Share failed: ${e.message}") }
        }
    }

    fun dismissExportDialog() {
        _chartState.update { it.copy(pendingExportFile = null) }
    }

    fun clearSnackbar() {
        _chartState.update { it.copy(snackbarMessage = null) }
    }

    // ---- Off-Main-Thread Chart + Varga + Flattened Dasha Recompute ----

    private fun recomputeBirthChartAndDashaAsync(resetVargaAndDrishti: Boolean) {
        chartComputeJob?.cancel()
        val s = _chartState.value
        val dState = _dashaState.value
        val targetVarga = if (resetVargaAndDrishti) VargaType.D1 else s.selectedVarga
        val dt = s.dateTime
        val offsetMin = s.utcOffsetMinutes
        val lat = s.latitude
        val lon = s.longitude
        val ayan = s.ayanamsa
        val node = s.nodeType
        if (resetVargaAndDrishti) {
            _drishtiState.value = null
        }

        chartComputeJob = viewModelScope.launch {
            val nowMs = System.currentTimeMillis()
            val result = withContext(Dispatchers.Default) {
                val epochMs = LocationAndTimezoneService.localToEpochMillis(dt, offsetMin)
                val nextChart = EphemerisEngine.calculateChart(
                    epochMillis = epochMs,
                    latDeg = lat,
                    lonDeg = lon,
                    ayanamsaType = ayan,
                    nodeType = node
                )
                val nextDasha = VimshottariDashaEngine.buildTree(epochMs, nextChart.moon.siderealLongitude)
                val (vargaMap, lagnaIdx) = computeVargaDistribution(nextChart, targetVarga)
                val (formattedPos, parivartanaPairs) = formatPositionRowsAndParivartana(nextChart)
                val ayanText = formatAyanamsaDeg(nextChart.ayanamsaDeg)
                val flatRows = flattenDashaTree(
                    tree = nextDasha,
                    expandedIds = if (resetVargaAndDrishti) emptySet() else dState.expandedDashaIds.set,
                    childrenMap = if (resetVargaAndDrishti) emptyMap() else dState.dashaChildrenMap.map,
                    highlightedId = if (resetVargaAndDrishti) null else dState.highlightedDashaId,
                    targetLookupMillis = if (resetVargaAndDrishti) null else dState.targetLookupMillis,
                    targetLookupDateLabel = if (resetVargaAndDrishti) null else dState.targetLookupDateLabel,
                    utcOffsetMinutes = offsetMin,
                    nowMs = nowMs
                )
                ComputedChartBundle(nextChart, formattedPos, parivartanaPairs, ayanText, nextDasha, flatRows, vargaMap, lagnaIdx)
            }

            _chartState.update {
                it.copy(
                    chart = result.chart,
                    formattedPositions = result.formattedPositions,
                    parivartanaPairs = result.parivartanaPairs,
                    ayanamsaDisplayText = result.ayanamsaText,
                    selectedVarga = targetVarga,
                    vargaBodiesByRasi = result.vargaBodiesByRasi,
                    vargaLagnaRasiIndex = result.vargaLagnaRasiIndex
                )
            }
            _dashaState.update {
                it.copy(
                    dashaTree = result.dashaTree,
                    flatVisibleRows = result.flatDashaRows
                )
            }

            syncDashaSpotlightAsync()

            val tState = _transitsState.value
            val transitTarget = tState.gocharaSnapshot?.targetEpochMillis ?: System.currentTimeMillis()
            refreshTransits(
                targetEpochMillis = transitTarget,
                syncedDateLabel = tState.transitTargetDateLabel
            )
        }
    }

    private data class DashaExpandBundle(
        val path: ActiveDashaPath,
        val expandedIds: ImmutableSet<String>,
        val childrenMap: ImmutableMap<String, ImmutableList<DashaNode>>,
        val flatRows: ImmutableList<FlatDashaRow>
    )

    private data class ComputedChartBundle(
        val chart: ChartCalculation,
        val formattedPositions: ImmutableList<FormattedPositionRow>,
        val parivartanaPairs: ImmutableList<Pair<Graha, Graha>>,
        val ayanamsaText: String,
        val dashaTree: VimshottariTree,
        val flatDashaRows: ImmutableList<FlatDashaRow>,
        val vargaBodiesByRasi: ImmutableMap<Int, ImmutableList<PlanetaryPosition>>,
        val vargaLagnaRasiIndex: Int
    )

    companion object {
        private val shortDateFormat = ThreadLocal.withInitial {
            SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
        }

        private val dateTimeFormat = ThreadLocal.withInitial {
            SimpleDateFormat("dd MMM yyyy HH:mm", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
        }

        private fun computeVargaDistribution(
            chart: ChartCalculation,
            varga: VargaType
        ): Pair<ImmutableMap<Int, ImmutableList<PlanetaryPosition>>, Int> {
            val grouped = chart.positions
                .groupBy { pos -> VargaAndDignityEngine.computeVargaRasi(pos.siderealLongitude, varga) }
                .mapValues { (_, list) -> list.toImmutableList() }
                .toImmutableMap()
            val lagnaIdx = VargaAndDignityEngine.computeVargaRasi(chart.lagna.siderealLongitude, varga)
            return grouped to lagnaIdx
        }

        private fun buildPersonState(
            profileName: String?,
            dt: LocalDateTimeParts,
            city: CityLocation,
            utcOffsetMinutes: Int
        ): PoruthamPersonState = PoruthamPersonState(
            profileName = profileName,
            dateTime = dt,
            dateDisplayText = formatDateDisplay(dt),
            timeDisplayText = formatTimeDisplay(dt),
            ageBadgeEn = AgeFormatter.formatAgeBadge(dt, AppLanguage.EN),
            ageBadgeTa = AgeFormatter.formatAgeBadge(dt, AppLanguage.TA),
            cityName = city.name,
            latitude = city.latitude,
            longitude = city.longitude,
            ianaTimezone = city.ianaTimezone,
            utcOffsetMinutes = utcOffsetMinutes,
            utcOffsetDisplayText = LocationAndTimezoneService.formatUtcOffset(utcOffsetMinutes)
        )

        private fun formatDateDisplay(dt: LocalDateTimeParts): String =
            "%02d/%02d/%04d".format(Locale.US, dt.day, dt.month, dt.year)

        private fun formatTimeDisplay(dt: LocalDateTimeParts): String =
            "%02d:%02d:%02d".format(Locale.US, dt.hour, dt.minute, dt.second)

        private fun formatCourtyardDateTime(dt: LocalDateTimeParts): String =
            "%02d/%02d/%04d  %02d:%02d".format(Locale.US, dt.day, dt.month, dt.year, dt.hour, dt.minute)

        private fun formatCoordsDisplay(lat: Double, lon: Double): String =
            "%.2f°, %.2f°".format(Locale.US, lat, lon)

        private fun formatAyanamsaDeg(deg: Double): String =
            "%.2f°".format(Locale.US, deg)

        private fun formatPositionRowsAndParivartana(
            chart: ChartCalculation
        ): Pair<ImmutableList<FormattedPositionRow>, ImmutableList<Pair<Graha, Graha>>> {
            val sunLon = chart.byGraha.getValue(Graha.SUN).siderealLongitude
            val pairs = VargaAndDignityEngine.computeParivartanaPairs(chart)
            val parivartanaSet = HashSet<Graha>(pairs.size * 2).apply {
                for ((a, b) in pairs) {
                    add(a)
                    add(b)
                }
            }
            val rows = chart.positions.map { pos ->
                FormattedPositionRow(
                    position = pos,
                    dmsText = pos.formatDms(),
                    padaText = pos.pada.toString(),
                    isCombust = VargaAndDignityEngine.isCombust(pos, sunLon),
                    isVargottama = VargaAndDignityEngine.isVargottama(pos),
                    isParivartana = pos.graha in parivartanaSet
                )
            }.toImmutableList()
            return rows to pairs.toImmutableList()
        }

        private fun formatTransitCards(
            cards: List<TransitCardData>,
            utcOffsetMinutes: Int
        ): ImmutableList<FormattedTransitCard> = cards.map { card ->
            val ketuDegText = if (card.graha == Graha.RAHU && card.ketuSubNoteDegree != null) {
                val kd = floor(card.ketuSubNoteDegree).toInt()
                val km = floor((card.ketuSubNoteDegree - kd) * 60.0).toInt()
                "%02d°%02d'".format(Locale.US, kd, km)
            } else {
                null
            }
            val entryStr = formatTimestampShort(card.peyarchiWindow.entryMillis, utcOffsetMinutes)
            val exitStr = formatTimestampShort(card.peyarchiWindow.exitMillis, utcOffsetMinutes)
            FormattedTransitCard(
                data = card,
                compactDegText = card.position.formatCompactDeg(),
                ketuDegText = ketuDegText,
                peyarchiWindowText = "$entryStr → $exitStr"
            )
        }.toImmutableList()

        private fun formatTimeMachineMatches(
            matches: List<TimeMachineMatch>,
            refOffsetMinutes: Int
        ): ImmutableList<FormattedTimeMachineMatch> = matches.mapIndexed { idx, match ->
            val startTxt = formatTimestampWithTime(match.startMillis, refOffsetMinutes)
            val endTxt = formatTimestampWithTime(match.endMillis, refOffsetMinutes)
            val durVal = String.format(Locale.US, "%.1f", match.durationDays)
            FormattedTimeMachineMatch(
                key = "${match.startMillis}_${match.endMillis}_$idx",
                match = match,
                windowText = "$startTxt — $endTxt",
                durationDaysEn = "$durVal days",
                durationDaysTa = "$durVal நாள்"
            )
        }.toImmutableList()

        private fun flattenDashaTree(
            tree: VimshottariTree,
            expandedIds: Set<String>,
            childrenMap: Map<String, ImmutableList<DashaNode>>,
            highlightedId: String?,
            targetLookupMillis: Long?,
            targetLookupDateLabel: String?,
            utcOffsetMinutes: Int,
            nowMs: Long
        ): ImmutableList<FlatDashaRow> {
            val out = ArrayList<FlatDashaRow>(32)

            fun appendNode(node: DashaNode) {
                val isExpanded = node.id in expandedIds
                val isActiveNow = node.contains(nowMs)
                val progress = if (isActiveNow) node.progressFraction(nowMs) else 0f
                val pctLabel = if (isActiveNow) "${(progress * 100f).toInt()}%" else ""
                val isLookupMatch = targetLookupMillis != null && node.contains(targetLookupMillis)
                val startStr = if (node.level >= 4) {
                    formatTimestampWithTime(node.startMillis, utcOffsetMinutes)
                } else {
                    formatTimestampShort(node.startMillis, utcOffsetMinutes)
                }
                val endStr = if (node.level >= 4) {
                    formatTimestampWithTime(node.endMillis, utcOffsetMinutes)
                } else {
                    formatTimestampShort(node.endMillis, utcOffsetMinutes)
                }

                out.add(
                    FlatDashaRow(
                        id = node.id,
                        node = node,
                        level = node.level,
                        lord = node.lord,
                        canExpand = node.level < 5,
                        isExpanded = isExpanded,
                        isActiveNow = isActiveNow,
                        progressFraction = progress,
                        progressPercentLabel = pctLabel,
                        isLookupMatch = isLookupMatch,
                        isFocusHighlight = highlightedId == node.id,
                        targetLookupDateLabel = if (isLookupMatch) targetLookupDateLabel else null,
                        dateRangeText = "$startStr – $endStr"
                    )
                )

                if (isExpanded && node.level < 5) {
                    val children = childrenMap[node.id]
                    if (children != null) {
                        for (child in children.items) {
                            appendNode(child)
                        }
                    }
                }
            }

            for (maha in tree.mahadashas) {
                appendNode(maha)
            }
            return out.toImmutableList()
        }

        fun formatTimestampShort(epochMillis: Long, utcOffsetMinutes: Int): String {
            val sdf = shortDateFormat.get()!!
            return sdf.format(Date(epochMillis + utcOffsetMinutes * 60_000L))
        }

        fun formatTimestampWithTime(epochMillis: Long, utcOffsetMinutes: Int): String {
            val sdf = dateTimeFormat.get()!!
            return sdf.format(Date(epochMillis + utcOffsetMinutes * 60_000L))
        }
    }
}

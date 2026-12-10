package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.AppLanguage
import com.example.data.CityLocation
import com.example.data.LocationAndTimezoneService
import com.example.data.SavedProfile
import com.example.export.ExportFormat
import com.example.export.GeneratedExportFile
import com.example.ui.BilingualStrings.caps
import com.example.ui.BilingualStrings.t
import com.example.ui.ImmutableList
import com.example.ui.ImmutableMap
import com.example.ui.theme.LocalJyotishColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitySearchBottomSheet(
    query: String,
    results: ImmutableList<CityLocation>,
    isSearching: Boolean,
    lang: AppLanguage,
    onQueryChange: (String) -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val capsSpacing = if (lang == AppLanguage.EN) 0.9.sp else 0.sp

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = t(lang, "Search Worldwide Birth City", "பிறந்த ஊர் தேடல் (உலகளாவிய)"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )

            val searchInteractionSource = remember { MutableInteractionSource() }
            val searchColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.accentGold,
                unfocusedBorderColor = colors.border,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary
            )
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accentGold),
                interactionSource = searchInteractionSource,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("city_search_field"),
                decorationBox = { innerTextField ->
                    OutlinedTextFieldDefaults.DecorationBox(
                        value = query,
                        innerTextField = innerTextField,
                        enabled = true,
                        singleLine = true,
                        visualTransformation = VisualTransformation.None,
                        interactionSource = searchInteractionSource,
                        placeholder = {
                            Text(
                                text = t(lang, "Type city name (e.g. Thanjavur, London, Tokyo)…", "ஊர் பெயரை உள்ளிடவும்…"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                softWrap = false,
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
                            if (isSearching) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { onQueryChange("") },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        colors = searchColors
                    )
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (query.trim().length < 2) {
                    item(key = "header_indian") {
                        Text(
                            text = caps(lang, "Indian Presets", "இந்திய நகரங்கள்"),
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = capsSpacing),
                            color = colors.accentGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    items(
                        items = LocationAndTimezoneService.INDIAN_PRESETS,
                        key = { "in_${it.name}_${it.latitude}" }
                    ) { city ->
                        CityRowItem(city = city, isGlobal = false, onClick = {
                            onSelectCity(city)
                            onDismiss()
                        })
                    }
                    item(key = "header_global") {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = caps(lang, "Global Hubs", "உலகளாவிய நகரங்கள்"),
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = capsSpacing),
                            color = colors.accentIndigo,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    items(
                        items = LocationAndTimezoneService.GLOBAL_HUBS,
                        key = { "gl_${it.name}_${it.latitude}" }
                    ) { city ->
                        CityRowItem(city = city, isGlobal = true, onClick = {
                            onSelectCity(city)
                            onDismiss()
                        })
                    }
                } else {
                    items(
                        items = results.items,
                        key = { "res_${it.displayTitle}_${it.latitude}_${it.longitude}" }
                    ) { city ->
                        CityRowItem(city = city, isGlobal = !city.isIndianPreset, onClick = {
                            onSelectCity(city)
                            onDismiss()
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun CityRowItem(
    city: CityLocation,
    isGlobal: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalJyotishColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.elevated,
        border = BorderStroke(0.8.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isGlobal) Icons.Default.Public else Icons.Default.LocationCity,
                    contentDescription = null,
                    tint = if (isGlobal) colors.accentIndigo else colors.accentGold,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = city.displayTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${"%.4f".format(Locale.US, city.latitude)}°, ${"%.4f".format(Locale.US, city.longitude)}° • ${city.ianaTimezone}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedProfilesBottomSheet(
    savedProfiles: ImmutableList<SavedProfile>,
    profileSearchMeta: ImmutableMap<String, String>,
    activeProfileId: String?,
    activeProfileName: String?,
    lang: AppLanguage,
    isPickerOnly: Boolean = false,
    onSaveProfile: (String, String) -> Unit = { _, _ -> },
    onLoadProfile: (SavedProfile) -> Unit,
    onTogglePinProfile: (String) -> Unit = {},
    onRenameOrUpdate: (String, String, String, Boolean) -> Unit = { _, _, _, _ -> },
    onDeleteProfile: (String) -> Unit = {},
    onBackupProfilesToUri: (Uri) -> Unit = {},
    onRestoreProfilesFromUri: (Uri) -> Unit = {},
    onDismiss: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newName by remember { mutableStateOf(activeProfileName ?: "") }
    var newNotes by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var editingProfile by remember { mutableStateOf<SavedProfile?>(null) }

    val filteredProfiles = remember(savedProfiles, profileSearchMeta, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            savedProfiles.items
        } else {
            val tokens = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
            savedProfiles.items.filter { profile ->
                val dt = profile.dateTime
                val dobSlash = "%02d/%02d/%04d".format(Locale.US, dt.day, dt.month, dt.year)
                val dobDash = "%04d-%02d-%02d".format(Locale.US, dt.year, dt.month, dt.day)
                val meta = profileSearchMeta.map[profile.id] ?: ""
                val haystack = "${profile.name} ${profile.notes} ${profile.cityName} $dobSlash $dobDash $meta"
                    .lowercase(Locale.ROOT)
                tokens.all { tok -> haystack.contains(tok) }
            }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onBackupProfilesToUri(uri)
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onRestoreProfilesFromUri(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = t(lang, "Saved Charts & Profiles", "சேமிக்கப்பட்ட ஜாதகங்கள்"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )

            if (!isPickerOnly) {
                // JSON Backup & Restore Controls strictly inside Saved Profiles Sheet header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val cal = java.util.Calendar.getInstance()
                            val dateStamp = "%04d%02d%02d".format(
                                Locale.US,
                                cal.get(java.util.Calendar.YEAR),
                                cal.get(java.util.Calendar.MONTH) + 1,
                                cal.get(java.util.Calendar.DAY_OF_MONTH)
                            )
                            backupLauncher.launch("Thirukanidham_Profiles_Backup_$dateStamp.json")
                        },
                        enabled = savedProfiles.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, colors.accentGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("backup_profiles_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileUpload,
                            contentDescription = null,
                            tint = colors.accentGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = t(lang, "Backup (.json)", "காப்புப்பிரதி"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentGold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, colors.accentIndigo.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("restore_profiles_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = null,
                            tint = colors.accentIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = t(lang, "Restore (.json)", "மீட்டெடு"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentIndigo,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Save Current Chart Form
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.elevated,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            label = { Text(t(lang, "Profile Name", "பெயர்")) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input")
                        )
                        OutlinedTextField(
                            value = newNotes,
                            onValueChange = { newNotes = it },
                            label = { Text(t(lang, "Optional Notes", "குறிப்புகள் (விருப்பம்)")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (newName.isNotBlank()) {
                                    onSaveProfile(newName, newNotes)
                                    newNotes = ""
                                }
                            },
                            enabled = newName.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.BookmarkAdd,
                                contentDescription = null,
                                tint = colors.onAccentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = t(lang, "Save Current Chart", "தற்போதைய ஜாதகத்தைச் சேமி"),
                                fontWeight = FontWeight.Bold,
                                color = colors.onAccentPrimary
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.border)
            }

            if (savedProfiles.isEmpty()) {
                Text(
                    text = if (isPickerOnly) {
                        t(lang, "No saved charts yet. Save a chart from Birth Chart mode first.", "சேமிக்கப்பட்ட ஜாதகங்கள் எதுவும் இல்லை.")
                    } else {
                        t(lang, "No saved charts yet. Save the current chart above.", "சேமிக்கப்பட்ட ஜாதகங்கள் எதுவும் இல்லை.")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                // Compact Instant Search Bar (Name, Notes, City, DOB, Rasi/Lagna)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = t(
                                lang,
                                "Search name, city, DOB, Rasi, Lagna…",
                                "பெயர், ஊர், தேதி, ராசி, லக்னம் தேடு…"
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
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("saved_profiles_search_clear")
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
                        .testTag("saved_profiles_search_input")
                )

                if (filteredProfiles.isEmpty()) {
                    Text(
                        text = t(
                            lang,
                            "No saved profiles match \"$searchQuery\".",
                            "\"$searchQuery\" உடன் பொருந்தும் ஜாதகங்கள் இல்லை."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isPickerOnly) 380.dp else 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredProfiles, key = { it.id }) { profile ->
                            val isActive = !isPickerOnly && activeProfileId == profile.id
                            val pinGold = Color(0xFFF59E0B)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    isActive -> colors.accentGold.copy(alpha = 0.14f)
                                    profile.isPinned -> pinGold.copy(alpha = if (colors.isDark) 0.10f else 0.08f)
                                    else -> colors.elevated
                                },
                                border = BorderStroke(
                                    width = if (isActive || profile.isPinned) 1.1.dp else 1.dp,
                                    color = when {
                                        isActive -> colors.accentGold
                                        profile.isPinned -> pinGold.copy(alpha = 0.65f)
                                        else -> colors.border
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("saved_profile_row_${profile.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onLoadProfile(profile)
                                            onDismiss()
                                        }
                                        .padding(
                                            horizontal = if (isPickerOnly) 12.dp else 8.dp,
                                            vertical = 10.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (!isPickerOnly) {
                                        // 1-Tap Star / Pin Favorite Button
                                        IconButton(
                                            onClick = { onTogglePinProfile(profile.id) },
                                            modifier = Modifier
                                                .size(38.dp)
                                                .testTag("pin_profile_${profile.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (profile.isPinned) Icons.Default.Star else Icons.Default.StarOutline,
                                                contentDescription = if (profile.isPinned) {
                                                    t(lang, "Unpin favorite", "பிடித்ததை நீக்கு")
                                                } else {
                                                    t(lang, "Pin favorite to top", "மேலே பின் செய்")
                                                },
                                                tint = if (profile.isPinned) pinGold else colors.textSecondary.copy(alpha = 0.65f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    } else if (profile.isPinned) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = t(lang, "Pinned favorite", "பிடித்தவை"),
                                            tint = pinGold,
                                            modifier = Modifier
                                                .padding(end = 8.dp)
                                                .size(18.dp)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = if (isPickerOnly) 0.dp else 4.dp)
                                    ) {
                                        Text(
                                            text = profile.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "%02d/%02d/%04d %02d:%02d • %s".format(
                                                Locale.US,
                                                profile.dateTime.day, profile.dateTime.month, profile.dateTime.year,
                                                profile.dateTime.hour, profile.dateTime.minute,
                                                profile.cityName
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (profile.notes.isNotBlank()) {
                                            Text(
                                                text = profile.notes,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.accentIndigo,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (!isPickerOnly) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { editingProfile = profile },
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Rename or update profile",
                                                    tint = colors.accentIndigo,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteProfile(profile.id) },
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete profile",
                                                    tint = Color(0xFFEF4444),
                                                    modifier = Modifier.size(18.dp)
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
        }
    }

    editingProfile?.let { prof ->
        var editName by remember(prof.id) { mutableStateOf(prof.name) }
        var editNotes by remember(prof.id) { mutableStateOf(prof.notes) }
        var overwriteWithCurrent by remember(prof.id) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { editingProfile = null },
            containerColor = colors.card,
            title = {
                Text(
                    text = t(lang, "Rename / Update Profile", "பெயர் மாற்றம் / புதுப்பி"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text(t(lang, "Profile Name", "பெயர்")) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editNotes,
                        onValueChange = { editNotes = it },
                        label = { Text(t(lang, "Notes", "குறிப்புகள்")) },
                        singleLine = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = overwriteWithCurrent,
                            onCheckedChange = { overwriteWithCurrent = it }
                        )
                        Text(
                            text = t(lang, "Also update with current chart inputs", "தற்போதைய பிறப்பு விவரங்களைப் புதுப்பி"),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameOrUpdate(prof.id, editName, editNotes, overwriteWithCurrent)
                        editingProfile = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentGold)
                ) {
                    Text(
                        text = t(lang, "Save", "சேமி"),
                        fontWeight = FontWeight.Bold,
                        color = colors.onAccentPrimary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { editingProfile = null }) {
                    Text(t(lang, "Cancel", "ரத்து"))
                }
            }
        )
    }
}

/**
 * Confirmed Phase 1 choice: Ask "Save to Device" or "Share" each time an export is generated.
 */
@Composable
fun ExportChoiceDialog(
    exported: GeneratedExportFile,
    lang: AppLanguage,
    onSaveToDevice: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val formatTitle = if (exported.format == ExportFormat.PDF) {
        t(lang, "2-Page A4 PDF Ready", "2-பக்க A4 PDF தயாராக உள்ளது")
    } else {
        t(lang, "High-Res PNG Ready", "உயர்தர PNG தயாராக உள்ளது")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = {
            Text(
                text = formatTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = exported.fileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.accentGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = t(
                        lang,
                        "Choose whether to save this chart directly to your Downloads folder or share it via another app.",
                        "இந்த ஜாதகக் கோப்பை Downloads-இல் சேமிக்கலாமா அல்லது பிற செயலிகளில் பகிரலாமா?"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSaveToDevice,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentGold),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_save_device_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = colors.onAccentPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = t(lang, "Save", "சேமி"),
                            color = colors.onAccentPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onShare,
                        border = BorderStroke(1.dp, colors.accentIndigo),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = colors.accentIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = t(lang, "Share", "பகிர்"),
                            color = colors.accentIndigo,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t(lang, "Close", "மூடு"))
            }
        }
    )
}

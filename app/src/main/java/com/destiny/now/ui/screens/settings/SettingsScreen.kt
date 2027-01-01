package com.destiny.now.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.destiny.now.R
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.destiny.now.BuildConfig
import com.destiny.now.data.prefs.AppFont
import com.destiny.now.data.prefs.AppPreferences
import com.destiny.now.data.prefs.CardDensity
import com.destiny.now.data.prefs.MotionMode
import com.destiny.now.data.prefs.SortBias
import com.destiny.now.data.prefs.ThemeMode
import com.destiny.now.data.prefs.WidgetBgScale
import com.destiny.now.data.prefs.WidgetMode
import com.destiny.now.data.prefs.WidgetSize
import com.destiny.now.ui.components.CustomColorSheet
import com.destiny.now.ui.theme.AccentSwatches
import com.destiny.now.ui.theme.bouncyPress
import com.destiny.now.ui.theme.fontFamilyFor
import com.destiny.now.ui.theme.parseHexColor
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsHubScreen(
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenWidget: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenData: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.settings

    val colorSummary = when {
        s.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> "Material You"
        s.useCustomColor -> s.customSeedHex
        else -> s.accentPalette.label
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumTopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    val backInteraction = remember { MutableInteractionSource() }
                    FilledTonalIconButton(
                        onClick = onBack,
                        interactionSource = backInteraction,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .bouncyPress(backInteraction, pressedScale = 0.86f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SettingsHubGroup {
                SettingsHubRow(
                    icon = Icons.Rounded.Palette,
                    title = "Appearance",
                    subtitle = "${s.themeMode.label} · $colorSummary · ${s.appFont.label}",
                    onClick = onOpenAppearance
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 68.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )
                SettingsHubRow(
                    icon = Icons.Rounded.Widgets,
                    title = "Home Widget",
                    subtitle = "${s.widgetBgHex} · ${s.widgetOpacityPercent}% · ${s.widgetFont.label}",
                    onClick = onOpenWidget
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 68.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )
                SettingsHubRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Reminders & Focus",
                    subtitle = if (s.adhdMode) "ADHD Mode ON · ${s.defaultFocusMinutes}m focus" else "Minimal Mode · ${s.defaultFocusMinutes}m focus",
                    onClick = onOpenReminders
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 68.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )
                SettingsHubRow(
                    icon = Icons.Rounded.Schedule,
                    title = "Carry-Over & Sorting",
                    subtitle = "${s.sortBias.label} sort · %02d:%02d rollover".format(s.rolloverHour, s.rolloverMinute),
                    onClick = onOpenSchedule
                )
            }

            SettingsHubGroup {
                SettingsHubRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "AI Assistant",
                    subtitle = if (state.hasApiKey) "${s.aiModel} · Key saved" else "Optional · Bring your own key",
                    onClick = onOpenAi
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 68.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )
                SettingsHubRow(
                    icon = Icons.Rounded.Storage,
                    title = "Data & Backup",
                    subtitle = "Export, import JSON, reset local data",
                    onClick = onOpenData
                )
            }

            SettingsHubGroup {
                SettingsHubRow(
                    icon = Icons.Rounded.Info,
                    title = "About",
                    subtitle = "v${BuildConfig.VERSION_NAME} · 100% offline-first",
                    onClick = onOpenAbout
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.settings
    var showColorSheet by remember { mutableStateOf(false) }

    SettingsSubScaffold(title = "Appearance", status = state.statusMessage, onClearStatus = viewModel::clearStatus, onBack = onBack) {
        SettingsSectionHeader("Theme & Color")
        SettingsCard {
            SettingLabel("Theme")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = s.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }

            SettingsSwitchRow(
                title = "AMOLED Pure Black",
                subtitle = "True #000000 background in Dark mode",
                checked = s.amoledBlack,
                onCheckedChange = viewModel::setAmoledBlack
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingsSwitchRow(
                    title = "Dynamic Color",
                    subtitle = "Use wallpaper palette (Material You)",
                    checked = s.dynamicColor,
                    onCheckedChange = viewModel::setDynamicColor
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingLabel("Accent Color (auto-disables Dynamic Color)")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AccentSwatches.forEach { swatch ->
                        val selected = !s.dynamicColor && !s.useCustomColor && s.accentPalette == swatch.palette
                        val scale by animateFloatAsState(
                            targetValue = if (selected) 1.16f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "swatch_scale"
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .graphicsLayer { scaleX = scale; scaleY = scale }
                                .clip(CircleShape)
                                .background(swatch.previewColor)
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape
                                )
                                .clickable { viewModel.setAccentPalette(swatch.palette) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = swatch.palette.label,
                                    tint = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    val customSelected = !s.dynamicColor && s.useCustomColor
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (customSelected) parseHexColor(s.customSeedHex)
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .border(
                                width = if (customSelected) 3.dp else 1.dp,
                                color = if (customSelected) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                            .clickable { showColorSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Colorize,
                            contentDescription = "Custom color",
                            tint = if (customSelected) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (s.useCustomColor) {
                    TextButton(onClick = { showColorSheet = true }) {
                        Text("Edit custom color (${s.customSeedHex})")
                    }
                }
            }
        }

        SettingsSectionHeader("Typography & Feel")
        SettingsCard {
            SettingLabel("Typography / Font")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppFont.entries.forEach { font ->
                    FilterChip(
                        selected = s.appFont == font,
                        onClick = { viewModel.setAppFont(font) },
                        label = {
                            Text(
                                text = font.label,
                                fontFamily = fontFamilyFor(font),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }

            SettingLabel("Card Density")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CardDensity.entries.forEach { d ->
                    FilterChip(
                        selected = s.cardDensity == d,
                        onClick = { viewModel.setCardDensity(d) },
                        label = { Text(d.label) }
                    )
                }
            }

            SettingLabel("Motion Feel")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MotionMode.entries.forEach { m ->
                    FilterChip(
                        selected = s.motionMode == m,
                        onClick = { viewModel.setMotionMode(m) },
                        label = { Text(m.label) }
                    )
                }
            }
        }

        SettingsCard {
            SettingLabel("App Icon")
            Text(
                text = "Choose your launcher logo style. Launchers may take 1–2s to refresh.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                com.destiny.now.data.prefs.AppIconStyle.entries.forEach { style ->
                    val selected = s.appIconStyle == style
                    val previewBrush = when (style) {
                        com.destiny.now.data.prefs.AppIconStyle.STATIC_SOLID ->
                            androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color(0xFF0D0D0E))
                        com.destiny.now.data.prefs.AppIconStyle.STATIC_GRADIENT ->
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(
                                    androidx.compose.ui.graphics.Color(0xFF09090B),
                                    androidx.compose.ui.graphics.Color(0xFF18181B),
                                    androidx.compose.ui.graphics.Color(0xFF2E2E32)
                                )
                            )
                        com.destiny.now.data.prefs.AppIconStyle.EXPRESSIVE ->
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary
                                )
                            )
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { viewModel.setAppIconStyle(style) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = if (selected) {
                            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(previewBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    if (showColorSheet) {
        CustomColorSheet(
            initialHex = s.customSeedHex,
            onApply = { viewModel.setCustomSeedColor(it) },
            onDismiss = { showColorSheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.settings
    val bgPresets = listOf("#1B1E2E", "#000000", "#2C2236", "#1D2F27", "#F3F4FA", "#FFF4E6")
    val textPresets = listOf("AUTO", "#FFFFFF", "#000000", "#B7C4FF", "#C1F0CE", "#FFDADE", "#FFE0B2")
    var showBgPicker by remember { mutableStateOf(false) }
    var showTextPicker by remember { mutableStateOf(false) }
    val parsedBg = parseHexColor(s.widgetBgHex)
    val isLight = s.widgetOpacityPercent > 25 && androidx.core.graphics.ColorUtils.calculateLuminance(
        android.graphics.Color.rgb(
            (parsedBg.red * 255f).toInt(),
            (parsedBg.green * 255f).toInt(),
            (parsedBg.blue * 255f).toInt()
        )
    ) > 0.5
    val autoInk = if (isLight) androidx.compose.ui.graphics.Color(0xFF1A1C22) else androidx.compose.ui.graphics.Color.White
    val previewInk = if (s.widgetTextHex.equals("AUTO", ignoreCase = true)) autoInk else parseHexColor(s.widgetTextHex)

    SettingsSubScaffold(title = "Home Widget", status = state.statusMessage, onClearStatus = viewModel::clearStatus, onBack = onBack) {
        SettingsSectionHeader("Preview")
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = parsedBg.copy(alpha = s.widgetOpacityPercent / 100f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Today",
                        color = previewInk,
                        fontFamily = fontFamilyFor(s.widgetFont),
                        fontSize = androidx.compose.ui.unit.TextUnit(s.widgetSize.titleSp, androidx.compose.ui.unit.TextUnitType.Sp),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "3 active   +",
                        color = previewInk.copy(alpha = 0.9f),
                        fontFamily = fontFamilyFor(s.widgetFont),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "● 16:30  Tap task on widget to mark done",
                    color = previewInk.copy(alpha = 0.88f),
                    fontFamily = fontFamilyFor(s.widgetFont),
                    fontSize = androidx.compose.ui.unit.TextUnit(s.widgetSize.bodySp, androidx.compose.ui.unit.TextUnitType.Sp)
                )
                Text(
                    "◐ 18:00  Review weekly notes",
                    color = previewInk.copy(alpha = 0.72f),
                    fontFamily = fontFamilyFor(s.widgetFont),
                    fontSize = androidx.compose.ui.unit.TextUnit(s.widgetSize.bodySp, androidx.compose.ui.unit.TextUnitType.Sp)
                )
            }
        }

        SettingsCard {
            SettingLabel("Background Color")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bgPresets.forEach { hex ->
                    val selected = s.widgetBgHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .clickable { viewModel.setWidgetBgHex(hex) }
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable { showBgPicker = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Colorize,
                        contentDescription = "Pick custom background color",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column {
                Text(
                    "Background Opacity: ${s.widgetOpacityPercent}%",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = s.widgetOpacityPercent.toFloat(),
                    onValueChange = { viewModel.setWidgetOpacityPercent(it.toInt()) },
                    valueRange = 0f..100f
                )
            }

            SettingLabel("Text Color")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                textPresets.forEach { hex ->
                    val selected = s.widgetTextHex.equals(hex, ignoreCase = true)
                    if (hex == "AUTO") {
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setWidgetTextHex("AUTO") },
                            label = { Text("Auto") }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { viewModel.setWidgetTextHex(hex) }
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable { showTextPicker = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Colorize,
                        contentDescription = "Pick custom text color",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            SettingLabel("Element & Font Size")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetSize.entries.forEach { sz ->
                    FilterChip(
                        selected = s.widgetSize == sz,
                        onClick = { viewModel.setWidgetSize(sz) },
                        label = { Text(sz.label) }
                    )
                }
            }

            SettingLabel("Widget Font")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppFont.entries.forEach { font ->
                    FilterChip(
                        selected = s.widgetFont == font,
                        onClick = { viewModel.setWidgetFont(font) },
                        label = {
                            Text(
                                font.label,
                                fontFamily = fontFamilyFor(font),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }
        }

        SettingsCard {
            val imagePicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                uri?.let { viewModel.setWidgetBgImageFromUri(it) }
            }
            val hasImage = s.widgetBgImagePath.isNotBlank()

            SettingLabel("Background Image")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (hasImage) "Change Image" else "Pick from Gallery")
                }
                if (hasImage) {
                    OutlinedButton(onClick = viewModel::clearWidgetBgImage) {
                        Text("Remove")
                    }
                }
            }

            if (hasImage) {
                SettingsSwitchRow(
                    title = "Use Image Background",
                    subtitle = "Shows your photo behind widget tasks/quote",
                    checked = s.widgetBgImageEnabled,
                    onCheckedChange = viewModel::setWidgetBgImageEnabled
                )

                Column {
                    Text(
                        text = "Image Opacity: ${s.widgetOpacityPercent}%",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Slider(
                        value = s.widgetOpacityPercent.toFloat(),
                        onValueChange = { viewModel.setWidgetOpacityPercent(it.toInt()) },
                        valueRange = 0f..100f
                    )
                }

                Column {
                    Text(
                        text = "Tint / Dim Overlay: ${s.widgetBgImageDimPercent}%",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Slider(
                        value = s.widgetBgImageDimPercent.toFloat(),
                        onValueChange = { viewModel.setWidgetBgImageDimPercent(it.toInt()) },
                        valueRange = 0f..85f
                    )
                }

                SettingLabel("Image Fit")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WidgetBgScale.entries.forEach { scale ->
                        FilterChip(
                            selected = s.widgetBgImageScale == scale,
                            onClick = { viewModel.setWidgetBgImageScale(scale) },
                            label = { Text(scale.label) }
                        )
                    }
                }
            }
        }

        SettingsCard {
            SettingLabel("Widget Mode")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetMode.entries.forEach { mode ->
                    FilterChip(
                        selected = s.widgetMode == mode,
                        onClick = { viewModel.setWidgetMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }

            SettingsSwitchRow(
                title = "Chip Mode",
                subtitle = "Pill background behind each task (stays visible at 0% bg opacity)",
                checked = s.widgetChipMode,
                onCheckedChange = viewModel::setWidgetChipMode
            )

            if (s.widgetChipMode) {
                var showChipColorPicker by remember { mutableStateOf(false) }
                SettingLabel("Chip Color")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = s.widgetChipBgHex.equals("AUTO", ignoreCase = true),
                        onClick = { viewModel.setWidgetChipBgHex("AUTO") },
                        label = { Text("Auto") }
                    )
                    bgPresets.forEach { hex ->
                        val selected = s.widgetChipBgHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { viewModel.setWidgetChipBgHex(hex) }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable { showChipColorPicker = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Colorize,
                            contentDescription = "Pick custom chip color",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = "Chip Opacity: ${s.widgetChipOpacityPercent}%",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Slider(
                        value = s.widgetChipOpacityPercent.toFloat(),
                        onValueChange = { viewModel.setWidgetChipOpacityPercent(it.toInt()) },
                        valueRange = 10f..100f
                    )
                }

                if (showChipColorPicker) {
                    CustomColorSheet(
                        initialHex = if (s.widgetChipBgHex.equals("AUTO", ignoreCase = true)) "#181A24" else s.widgetChipBgHex,
                        onApply = { viewModel.setWidgetChipBgHex(it) },
                        onDismiss = { showChipColorPicker = false }
                    )
                }
            }

            SettingsSwitchRow(
                title = "Show Header (Today & Count)",
                subtitle = "Hide for minimal quote-only look",
                checked = s.widgetShowHeader,
                onCheckedChange = viewModel::setWidgetShowHeader
            )

            SettingsSwitchRow(
                title = "Show Controls (+ Button)",
                subtitle = "Hide quick-add icon in widget header",
                checked = s.widgetShowControls,
                onCheckedChange = viewModel::setWidgetShowControls
            )

            var quoteInput by remember(s.widgetQuote) { mutableStateOf(s.widgetQuote) }
            OutlinedTextField(
                value = quoteInput,
                onValueChange = { quoteInput = it },
                label = { Text("Quote text") },
                maxLines = 2,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
                val saveQuoteInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { viewModel.setWidgetQuote(quoteInput) },
                    interactionSource = saveQuoteInteraction,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bouncyPress(saveQuoteInteraction, pressedScale = 0.94f)
                ) { Text("Save Quote") }
        }
    }

    if (showBgPicker) {
        CustomColorSheet(
            initialHex = s.widgetBgHex,
            onApply = { viewModel.setWidgetBgHex(it) },
            onDismiss = { showBgPicker = false }
        )
    }

    if (showTextPicker) {
        CustomColorSheet(
            initialHex = if (s.widgetTextHex.equals("AUTO", ignoreCase = true)) "#FFFFFF" else s.widgetTextHex,
            onApply = { viewModel.setWidgetTextHex(it) },
            onDismiss = { showTextPicker = false }
        )
    }
}

@Composable
fun RemindersSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.settings
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SettingsSubScaffold(title = "Reminders & Focus", status = state.statusMessage, onClearStatus = viewModel::clearStatus, onBack = onBack) {
        SettingsSectionHeader("Personalisation")
        SettingsCard {
            var nameInput by remember(s.userName) { mutableStateOf(s.userName) }
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text("Your name (optional)") },
                placeholder = { Text("e.g. Alex") },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = if (nameInput.trim().isNotEmpty()) {
                    "Preview: Hey ${nameInput.trim()}, time to finish this task"
                } else {
                    "Leave blank to show only the task title."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val saveNameInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = { viewModel.setUserName(nameInput) },
                interactionSource = saveNameInteraction,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncyPress(saveNameInteraction, pressedScale = 0.94f)
            ) { Text("Save Name") }
        }

        SettingsSectionHeader("Reminders")
        SettingsCard {
            SettingsSwitchRow(
                title = "ADHD Mode",
                subtitle = "Wavy urgency bars, guilt-free rollovers & auto-snooze loop",
                checked = s.adhdMode,
                onCheckedChange = viewModel::setAdhdMode
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            if (!state.canScheduleExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Button(
                    onClick = { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)) },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Allow Exact Alarms") }
            } else {
                Text(
                    text = "Exact alarms enabled for persistent reminders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column {
                Text(
                    text = "Auto-snooze loop: ${s.autoSnoozeMinutes} min",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = s.autoSnoozeMinutes.toFloat(),
                    onValueChange = { viewModel.setAutoSnoozeMinutes(it.toInt()) },
                    valueRange = 5f..10f,
                    steps = 4
                )
            }
        }

        SettingsSectionHeader("Focus Timer")
        SettingsCard {
            SettingLabel("Default Focus Timer")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 25, 45).forEach { mins ->
                    FilterChip(
                        selected = s.defaultFocusMinutes == mins,
                        onClick = { viewModel.setDefaultFocusMinutes(mins) },
                        label = { Text("${mins}m") }
                    )
                }
            }

            SettingsSwitchRow(
                title = "Haptic Feedback",
                subtitle = "Tactile taps on check, swipe, and timer controls",
                checked = s.hapticsEnabled,
                onCheckedChange = viewModel::setHapticsEnabled
            )
        }
    }
}

@Composable
fun ScheduleSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.settings

    SettingsSubScaffold(title = "Carry-Over & Sorting", status = state.statusMessage, onClearStatus = viewModel::clearStatus, onBack = onBack) {
        SettingsSectionHeader("Sorting")
        SettingsCard {
            SettingLabel("Smart Sort Bias")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SortBias.entries.forEach { bias ->
                    FilterChip(
                        selected = s.sortBias == bias,
                        onClick = { viewModel.setSortBias(bias) },
                        label = { Text(bias.label) }
                    )
                }
            }
            Text(
                text = "Locally scores priority, deadline proximity, and carry-over count. Zero AI required.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SettingsSectionHeader("Nightly Rollover")
        SettingsCard {
            SettingLabel("Nightly Rollover Time")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to 5, 2 to 0, 4 to 0).forEach { (h, m) ->
                    FilterChip(
                        selected = s.rolloverHour == h && s.rolloverMinute == m,
                        onClick = { viewModel.setRolloverTime(h, m) },
                        label = { Text("%02d:%02d".format(h, m)) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.settings
    var keyInput by remember { mutableStateOf("") }
    var nicknameInput by remember(s.aiNickname) { mutableStateOf(s.aiNickname) }

    SettingsSubScaffold(title = "AI Assistant", status = state.statusMessage, onClearStatus = viewModel::clearStatus, onBack = onBack) {
        SettingsSectionHeader("Nickname")
        SettingsCard {
            Text(
                text = "Shown on the Voice widget and used as your assistant's name.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = nicknameInput,
                onValueChange = { nicknameInput = it },
                label = { Text("Assistant nickname") },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { viewModel.setAiNickname(nicknameInput) },
                shape = CircleShape
            ) { Text("Save Name") }
        }

        SettingsSectionHeader("API Key")
        SettingsCard {
            Text(
                text = if (state.hasApiKey) "Encrypted key saved: ${state.maskedKey}"
                else "Optional. Bring your own Gemini API key. Stored with Android Keystore AES-GCM.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = { Text("Paste Gemini API key") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val saveKeyInteraction = remember { MutableInteractionSource() }
                val testKeyInteraction = remember { MutableInteractionSource() }
                val clearKeyInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { viewModel.saveApiKey(keyInput); keyInput = "" },
                    enabled = keyInput.isNotBlank(),
                    interactionSource = saveKeyInteraction,
                    shape = CircleShape,
                    modifier = Modifier.bouncyPress(saveKeyInteraction, pressedScale = 0.92f)
                ) { Text("Save") }
                OutlinedButton(
                    onClick = viewModel::testApiKey,
                    enabled = state.hasApiKey && !state.testingKey,
                    interactionSource = testKeyInteraction,
                    shape = CircleShape,
                    modifier = Modifier.bouncyPress(testKeyInteraction, pressedScale = 0.92f)
                ) { Text(if (state.testingKey) "Testing..." else "Test") }
                if (state.hasApiKey) {
                    OutlinedButton(
                        onClick = viewModel::clearApiKey,
                        interactionSource = clearKeyInteraction,
                        shape = CircleShape,
                        modifier = Modifier.bouncyPress(clearKeyInteraction, pressedScale = 0.92f)
                    ) { Text("Clear") }
                }
            }
        }

        SettingsSectionHeader("Model")
        SettingsCard {
            SettingLabel("Gemini Model")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppPreferences.SUPPORTED_MODELS.forEach { model ->
                    FilterChip(
                        selected = s.aiModel == model,
                        onClick = { viewModel.setModel(model) },
                        label = {
                            Text(
                                text = model.removePrefix("gemini-"),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun DataSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showResetDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportBackup(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importBackup(uri) }

    SettingsSubScaffold(title = "Data & Backup", status = state.statusMessage, onClearStatus = viewModel::clearStatus, onBack = onBack) {
        SettingsSectionHeader("Backup")
        SettingsCard {
            Text(
                text = "Local JSON export saves tasks, subtasks, and appearance settings. API key is never exported.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val exportInteraction = remember { MutableInteractionSource() }
                val importInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { exportLauncher.launch("destiny-now-backup.json") },
                    interactionSource = exportInteraction,
                    shape = CircleShape,
                    modifier = Modifier.bouncyPress(exportInteraction, pressedScale = 0.92f)
                ) {
                    Text("Export JSON")
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    interactionSource = importInteraction,
                    shape = CircleShape,
                    modifier = Modifier.bouncyPress(importInteraction, pressedScale = 0.92f)
                ) {
                    Text("Import JSON")
                }
            }
        }

        SettingsSectionHeader("Maintenance")
        SettingsCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val clearDoneInteraction = remember { MutableInteractionSource() }
                val resetInteraction = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = viewModel::clearCompleted,
                    interactionSource = clearDoneInteraction,
                    shape = CircleShape,
                    modifier = Modifier.bouncyPress(clearDoneInteraction, pressedScale = 0.92f)
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Clear Done")
                }
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    interactionSource = resetInteraction,
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.bouncyPress(resetInteraction, pressedScale = 0.92f)
                ) { Text("Reset All") }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset all tasks?") },
            text = { Text("This permanently deletes all local tasks and subtasks. Consider exporting a JSON backup first.") },
            confirmButton = {
                Button(
                    onClick = { viewModel.resetAllData(); showResetDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete All") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    SettingsSubScaffold(title = "About", status = null, onClearStatus = {}, onBack = onBack) {
        // Expressive M3 Hero Card
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.foundation.Image(
                        painter = painterResource(id = R.drawable.ic_launcher_background),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                    androidx.compose.foundation.Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = "Destiny Now icon",
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Destiny Now",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = "Task manager with ADHD mode",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "Free, open-source, 100% offline-first focus companion. Built for calm momentum with zero tracking and zero backend servers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Offline-first", "ADHD Mode", "FOSS", "Zero tracking").forEach { tag ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Links & Support",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp)
        )

        SettingsHubGroup {
            SettingsHubRow(
                icon = Icons.Rounded.Code,
                title = "GitHub · himanshu07p",
                subtitle = "github.com/himanshu07p · Source code & issues",
                onClick = { openUrl("https://github.com/himanshu07p") }
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 68.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
            SettingsHubRow(
                icon = Icons.Rounded.Favorite,
                title = "Buy Me a Coffee",
                subtitle = "buymeacoffee.com/himanshu07p · Support development",
                onClick = { openUrl("https://buymeacoffee.com/himanshu07p") }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSubScaffold(
    title: String,
    status: String?,
    onClearStatus: () -> Unit,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumTopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    val backInteraction = remember { MutableInteractionSource() }
                    FilledTonalIconButton(
                        onClick = onBack,
                        interactionSource = backInteraction,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .bouncyPress(backInteraction, pressedScale = 0.86f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimatedVisibility(visible = status != null) {
                status?.let { msg ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = onClearStatus) { Text("OK") }
                        }
                    }
                }
            }
            content()
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SettingsHubGroup(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsHubRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val rowInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyPress(rowInteraction, pressedScale = 0.96f)
            .clickable(
                interactionSource = rowInteraction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 4.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun SettingLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

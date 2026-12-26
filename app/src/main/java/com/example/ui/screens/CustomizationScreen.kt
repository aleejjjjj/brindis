package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.WrappedStats
import com.example.prefs.AppFontStyle
import com.example.prefs.AppIconStyle
import com.example.prefs.AppPreferences
import com.example.prefs.AppThemeId
import com.example.prefs.CardStyle
import com.example.prefs.CornerStyle
import com.example.prefs.StartTabChoice
import com.example.widget.AppIconManager
import com.example.widget.BrindisWidgetProvider

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizationScreen(
    preferences: AppPreferences,
    stats: WrappedStats,
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onResetPreferences: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var wrappedTitleDraft by remember(preferences.customWrappedTitle) {
        mutableStateOf(preferences.customWrappedTitle)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "PERSONALIZACIÓN",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Estilo",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Adapta temas, logo, widgets y funciones de tu Brindis.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Live Home Widget Preview + Pin button
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "WIDGET DE PANTALLA DE INICIO",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    // Live styled preview matching active theme & prefs
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surface,
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        )
                                    )
                                )
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = preferences.customWrappedTitle.ifBlank { "Brindis Wrapped" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stats.totalOutings.toString(),
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "SALIDAS / ${preferences.annualGoal}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!preferences.hideExactDrinkCounts) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stats.totalDrinks.toString(),
                                            style = MaterialTheme.typography.displaySmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = "BEBIDAS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "★ ${stats.topDrinkCategory?.category?.pluralLabel ?: "Sin registros"}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    Button(
                        onClick = {
                            BrindisWidgetProvider.updateAllWidgets(context)
                            val pinned = BrindisWidgetProvider.requestPinWidget(context)
                            if (pinned) {
                                onMessage("Confirma para añadir el widget en tu inicio.")
                            } else {
                                onMessage("Widget actualizado. Añádelo desde el selector de widgets de Android.")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pin_home_widget_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Fijar widget en pantalla de inicio")
                    }
                }
            }
        }

        // Color Themes
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "TEMAS DE COLOR (${AppThemeId.entries.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    val themePairs = AppThemeId.entries.chunked(2)
                    themePairs.forEach { rowThemes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowThemes.forEach { theme ->
                                val selected = preferences.themeId == theme
                                ThemeSwatchCard(
                                    theme = theme,
                                    selected = selected,
                                    onClick = {
                                        onUpdatePreferences { it.copy(themeId = theme) }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowThemes.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // App Icon / Logo Switcher
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "LOGO DE LA APP",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = "Elige cómo se verá Brindis en la pantalla de inicio de tu teléfono.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppIconStyle.entries.forEach { iconStyle ->
                            val selected = preferences.iconStyle == iconStyle
                            AppLogoOption(
                                iconStyle = iconStyle,
                                selected = selected,
                                onClick = {
                                    onUpdatePreferences { it.copy(iconStyle = iconStyle) }
                                    AppIconManager.applyIcon(context, iconStyle)
                                        .onSuccess {
                                            onMessage("Logo cambiado a ${iconStyle.displayName}. Puede tardar unos segundos en reflejarse.")
                                        }
                                        .onFailure {
                                            onMessage("Logo guardado en la app.")
                                        }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // In-app Dashboard Widgets toggles
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "WIDGETS EN TU INICIO",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    PreferenceToggleRow(
                        title = "Resumen de contadores",
                        subtitle = "Salidas, bebidas y amigos arriba del feed",
                        checked = preferences.showKpiWidget,
                        onCheckedChange = { v -> onUpdatePreferences { it.copy(showKpiWidget = v) } },
                        tag = "toggle_widget_kpi"
                    )
                    PreferenceToggleRow(
                        title = "Banner de Wrapped",
                        subtitle = "Acceso rápido para reproducir tus historias",
                        checked = preferences.showWrappedBannerWidget,
                        onCheckedChange = { v ->
                            onUpdatePreferences { it.copy(showWrappedBannerWidget = v) }
                        },
                        tag = "toggle_widget_banner"
                    )
                    PreferenceToggleRow(
                        title = "Widget de meta anual",
                        subtitle = "Barra de progreso hacia tu meta de salidas",
                        checked = preferences.showGoalWidget,
                        onCheckedChange = { v -> onUpdatePreferences { it.copy(showGoalWidget = v) } },
                        tag = "toggle_widget_goal"
                    )
                    if (preferences.showGoalWidget) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Meta anual de salidas",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        onUpdatePreferences {
                                            it.copy(annualGoal = (it.annualGoal - 2).coerceAtLeast(2))
                                        }
                                    },
                                    modifier = Modifier.testTag("goal_minus_button")
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Reducir meta")
                                }
                                Text(
                                    text = "${preferences.annualGoal}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = {
                                        onUpdatePreferences {
                                            it.copy(annualGoal = (it.annualGoal + 2).coerceAtMost(200))
                                        }
                                    },
                                    modifier = Modifier.testTag("goal_plus_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Aumentar meta")
                                }
                            }
                        }
                    }
                    PreferenceToggleRow(
                        title = "Widget de bebida estrella",
                        subtitle = "Destaca la bebida más registrada del periodo",
                        checked = preferences.showTopDrinkWidget,
                        onCheckedChange = { v ->
                            onUpdatePreferences { it.copy(showTopDrinkWidget = v) }
                        },
                        tag = "toggle_widget_top_drink"
                    )
                    PreferenceToggleRow(
                        title = "Widget de tu Squad",
                        subtitle = "Muestra tu top 3 de amigos en el inicio",
                        checked = preferences.showSquadWidget,
                        onCheckedChange = { v ->
                            onUpdatePreferences { it.copy(showSquadWidget = v) }
                        },
                        tag = "toggle_widget_squad"
                    )
                }
            }
        }

        // Visual styling: Font, Cards, Corners
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "DISEÑO Y TIPOGRAFÍA",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Fuente de títulos",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppFontStyle.entries.forEach { font ->
                                FilterChip(
                                    selected = preferences.fontStyle == font,
                                    onClick = { onUpdatePreferences { it.copy(fontStyle = font) } },
                                    label = { Text("${font.displayName} (${font.subtitle})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("font_chip_${font.name}")
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Estilo de tarjetas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CardStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = preferences.cardStyle == style,
                                    onClick = { onUpdatePreferences { it.copy(cardStyle = style) } },
                                    label = { Text(style.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier.testTag("card_style_chip_${style.name}")
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Esquinas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CornerStyle.entries.forEach { corner ->
                                FilterChip(
                                    selected = preferences.cornerStyle == corner,
                                    onClick = { onUpdatePreferences { it.copy(cornerStyle = corner) } },
                                    label = { Text(corner.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onTertiary
                                    ),
                                    modifier = Modifier.testTag("corner_chip_${corner.name}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Extra Features & Privacy
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "MÁS FUNCIONES",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )

                    OutlinedTextField(
                        value = wrappedTitleDraft,
                        onValueChange = {
                            if (it.length <= 40) {
                                wrappedTitleDraft = it
                                onUpdatePreferences { p -> p.copy(customWrappedTitle = it) }
                            }
                        },
                        label = { Text("Título personalizado de tu Wrapped") },
                        placeholder = { Text("Ej. Tour de la terraza 2026") },
                        singleLine = true,
                        supportingText = { Text("${wrappedTitleDraft.length}/40") },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_wrapped_title_input")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Pantalla al abrir la app",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StartTabChoice.entries.forEach { choice ->
                                FilterChip(
                                    selected = preferences.startTab == choice,
                                    onClick = { onUpdatePreferences { it.copy(startTab = choice) } },
                                    label = { Text(choice.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }

                    PreferenceToggleRow(
                        title = "Mostrar emojis de vibe",
                        subtitle = "Incluye íconos expresivos en cada etiqueta",
                        checked = preferences.showMoodEmojis,
                        onCheckedChange = { v ->
                            onUpdatePreferences { it.copy(showMoodEmojis = v) }
                        },
                        tag = "toggle_mood_emojis"
                    )
                    PreferenceToggleRow(
                        title = "Mostrar lugar en tarjetas",
                        subtitle = "Enseña el spot debajo del título en el feed",
                        checked = preferences.showLocationOnCards,
                        onCheckedChange = { v ->
                            onUpdatePreferences { it.copy(showLocationOnCards = v) }
                        },
                        tag = "toggle_show_location"
                    )
                    PreferenceToggleRow(
                        title = "Ocultar conteo de bebidas",
                        subtitle = "Ideal para capturas o modo discreto",
                        checked = preferences.hideExactDrinkCounts,
                        onCheckedChange = { v ->
                            onUpdatePreferences { it.copy(hideExactDrinkCounts = v) }
                        },
                        tag = "toggle_hide_drinks"
                    )
                }
            }
        }

        // Reset button
        item {
            OutlinedButton(
                onClick = {
                    onResetPreferences()
                    AppIconManager.applyIcon(context, AppIconStyle.CLASSIC)
                    onMessage("Estilo restablecido al tema Medianoche.")
                },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("reset_style_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Restablecer personalización")
            }
        }
    }
}

@Composable
private fun ThemeSwatchCard(
    theme: AppThemeId,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = theme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.dp,
            color = if (selected) theme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("theme_card_${theme.name}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(theme.primary)
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(theme.secondary)
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(theme.tertiary)
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(theme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Seleccionado",
                            tint = theme.onAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            Column {
                Text(
                    text = theme.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = theme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = theme.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AppLogoOption(
    iconStyle: AppIconStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current && iconStyle == AppIconStyle.CLASSIC) {
        painterResource(R.drawable.img_brindis_icon_1798250341688)
    } else null

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag("logo_option_${iconStyle.name}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = iconStyle.previewBg,
            border = BorderStroke(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.size(62.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                when (iconStyle) {
                    AppIconStyle.CLASSIC -> AsyncImage(
                        model = R.drawable.img_brindis_icon_1798250341688,
                        contentDescription = iconStyle.displayName,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    AppIconStyle.LIME -> Image(
                        painter = painterResource(R.drawable.ic_logo_lime_fg),
                        contentDescription = iconStyle.displayName,
                        modifier = Modifier.fillMaxSize()
                    )

                    AppIconStyle.CORAL -> Image(
                        painter = painterResource(R.drawable.ic_logo_coral_fg),
                        contentDescription = iconStyle.displayName,
                        modifier = Modifier.fillMaxSize()
                    )

                    AppIconStyle.GOLD -> Image(
                        painter = painterResource(R.drawable.ic_logo_gold_fg),
                        contentDescription = iconStyle.displayName,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        Text(
            text = iconStyle.displayName,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            ),
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

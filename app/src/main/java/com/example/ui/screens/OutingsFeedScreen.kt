package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DrinkCategory
import com.example.data.UnifiedOuting
import com.example.data.WrappedStats
import com.example.data.normalizeInviteCode
import com.example.prefs.AppPreferences
import com.example.prefs.CardStyle
import com.example.ui.UiState
import com.example.ui.components.Base64Image
import com.example.ui.components.FriendChipBadge
import com.example.ui.components.KpiPill
import com.example.ui.components.StarRow
import com.example.ui.components.TagPill
import com.example.ui.components.accentColor
import com.example.ui.components.formatOutingDate
import com.example.ui.components.icon

@Composable
fun OutingsFeedScreen(
    outingsState: UiState<List<UnifiedOuting>>,
    filteredOutings: List<UnifiedOuting>,
    availableYears: List<Int>,
    selectedYear: Int?,
    stats: WrappedStats,
    preferences: AppPreferences,
    isJoining: Boolean = false,
    onSelectYear: (Int?) -> Unit,
    onOpenOuting: (UnifiedOuting) -> Unit,
    onAddOuting: () -> Unit,
    onOpenWrapped: () -> Unit,
    onJoinByCode: (String) -> Unit = {},
    hasMoreOutings: Boolean = false,
    onLoadMore: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    var showJoinDialog by remember { mutableStateOf(false) }
    var inviteCodeInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "TU DIARIO SOCIAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = primary
                        )
                        Text(
                            text = "Brindis",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                inviteCodeInput = ""
                                showJoinDialog = true
                            },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("header_join_shared_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GroupAdd,
                                    contentDescription = stringResource(R.string.join_outing),
                                    tint = primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.join_outing),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        if (filteredOutings.isNotEmpty()) {
                            Surface(
                                onClick = onOpenWrapped,
                                shape = RoundedCornerShape(50),
                                color = secondary,
                                modifier = Modifier.testTag("header_play_wrapped_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Wrapped",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedYear == null,
                        onClick = { onSelectYear(null) },
                        label = { Text(stringResource(R.string.all_years)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("year_chip_all")
                    )
                    availableYears.forEach { year ->
                        FilterChip(
                            selected = selectedYear == year,
                            onClick = { onSelectYear(year) },
                            label = { Text(year.toString()) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("year_chip_$year")
                        )
                    }
                }
            }
        }

        when (outingsState) {
            UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = primary)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "No pudimos cargar tus salidas",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = outingsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            is UiState.Success -> {
                if (filteredOutings.isEmpty()) {
                    item {
                        EmptyOutingsCard(onAddOuting = onAddOuting)
                    }
                } else {
                    // Widget 1: KPI summary
                    if (preferences.showKpiWidget) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KpiPill(
                                    value = stats.totalOutings.toString(),
                                    label = "SALIDAS",
                                    accent = primary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!preferences.hideExactDrinkCounts) {
                                    KpiPill(
                                        value = stats.totalDrinks.toString(),
                                        label = "BEBIDAS",
                                        accent = tertiary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                KpiPill(
                                    value = stats.uniqueFriendsCount.toString(),
                                    label = "AMIGOS",
                                    accent = secondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Widget 2: Annual Goal progress
                    if (preferences.showGoalWidget) {
                        item {
                            val goal = preferences.annualGoal.coerceAtLeast(1)
                            val progress = (stats.totalOutings.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Flag,
                                                contentDescription = null,
                                                tint = secondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "META ANUAL",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = secondary
                                            )
                                        }
                                        Text(
                                            text = "${stats.totalOutings} / $goal salidas",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(progress)
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    Brush.horizontalGradient(listOf(primary, secondary))
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Widget 3: Wrapped teaser banner
                    if (preferences.showWrappedBannerWidget) {
                        item {
                            val bannerTitle = preferences.customWrappedTitle.ifBlank {
                                "Revive tus mejores noches"
                            }
                            Surface(
                                onClick = onOpenWrapped,
                                shape = MaterialTheme.shapes.large,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.large)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(primary, tertiary, secondary)
                                        )
                                    )
                                    .testTag("feed_wrapped_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "WRAPPED ${stats.label.uppercase()}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = bannerTitle,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.28f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Widget 4: Top Drink Spotlight
                    if (preferences.showTopDrinkWidget && stats.topDrinkCategory != null) {
                        val top = stats.topDrinkCategory
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(top.category.accentColor().copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = top.category.icon(),
                                            contentDescription = null,
                                            tint = top.category.accentColor(),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "BEBIDA ESTRELLA",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = top.category.accentColor()
                                        )
                                        Text(
                                            text = top.category.pluralLabel,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (!preferences.hideExactDrinkCounts) {
                                        Text(
                                            text = "×${top.count}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = top.category.accentColor()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Widget 5: Mini Squad Widget
                    if (preferences.showSquadWidget && stats.topFriends.isNotEmpty()) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "TOP SQUAD",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = tertiary
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        stats.topFriends.take(3).forEachIndexed { idx, friend ->
                                            Surface(
                                                shape = MaterialTheme.shapes.medium,
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = "#${idx + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = primary
                                                    )
                                                    Text(
                                                        text = friend.name,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Outings list
                    items(filteredOutings, key = { it.key }) { item ->
                        OutingMemoryCard(
                            unified = item,
                            preferences = preferences,
                            onClick = { onOpenOuting(item) }
                        )
                    }

                    if (hasMoreOutings) {
                        item(key = "load_more_outings") {
                            TextButton(
                                onClick = onLoadMore,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .testTag("load_more_outings_button")
                            ) {
                                Text(
                                    text = "Cargar más salidas",
                                    color = primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showJoinDialog) {
        AlertDialog(
            onDismissRequest = { if (!isJoining) showJoinDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Unirse a salida compartida") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pide el código de 8 letras a tu amigo y escríbelo aquí para ver y agregar fotos y anécdotas juntos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = inviteCodeInput,
                        onValueChange = { inviteCodeInput = normalizeInviteCode(it) },
                        label = { Text("Código de invitación") },
                        placeholder = { Text("Ej. K7M4P9XR") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("join_code_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val code = inviteCodeInput
                        showJoinDialog = false
                        onJoinByCode(code)
                    },
                    enabled = inviteCodeInput.length >= 6 && !isJoining,
                    modifier = Modifier.testTag("join_code_confirm_button")
                ) {
                    Text(
                        text = "Unirme",
                        color = primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OutingMemoryCard(
    unified: UnifiedOuting,
    preferences: AppPreferences,
    onClick: () -> Unit
) {
    val outing = unified.outing
    val sharedMemberCount = unified.shared?.memberUids?.size ?: 0
    val mood = outing.moodEnum
    val moodText = if (preferences.showMoodEmojis) "${mood.emoji} ${mood.label}" else mood.label
    val drinkEntries = DrinkCategory.entries
        .map { it to outing.countFor(it) }
        .filter { it.second > 0 }

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    if (preferences.cardStyle == CardStyle.COMPACT) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .clickable(onClick = onClick)
                .testTag("outing_card_${outing.id}")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!outing.coverPhotoBase64.isNullOrBlank()) {
                    Base64Image(
                        base64 = outing.coverPhotoBase64,
                        contentDescription = stringResource(R.string.cd_outing_photo),
                        modifier = Modifier
                            .size(74.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = formatOutingDate(outing.outingDateMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = tertiary
                    )
                    Text(
                        text = outing.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (preferences.showLocationOnCards && outing.location.isNotBlank()) {
                        Text(
                            text = outing.location,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StarRow(rating = outing.rating, size = 12.dp)
                        Text(
                            text = moodText,
                            style = MaterialTheme.typography.labelSmall,
                            color = primary
                        )
                        if (unified.isShared) {
                            TagPill(
                                text = "$sharedMemberCount",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = primary,
                                icon = Icons.Rounded.Groups
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val isPolaroid = preferences.cardStyle == CardStyle.POLAROID
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("outing_card_${outing.id}")
    ) {
        Column(modifier = if (isPolaroid) Modifier.padding(12.dp) else Modifier) {
            if (!outing.coverPhotoBase64.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (isPolaroid) 4f / 3f else 16f / 9f)
                        .clip(if (isPolaroid) MaterialTheme.shapes.medium else RoundedCornerShape(0.dp))
                ) {
                    Base64Image(
                        base64 = outing.coverPhotoBase64,
                        contentDescription = stringResource(R.string.cd_outing_photo),
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0xBB000000)),
                                    startY = 120f
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TagPill(
                            text = formatOutingDate(outing.outingDateMillis),
                            containerColor = Color(0xB8120C1E),
                            contentColor = Color(0xFFFFD166)
                        )
                        if (outing.photoCount > 1) {
                            TagPill(
                                text = "${outing.photoCount}",
                                containerColor = Color(0xB8120C1E),
                                contentColor = Color.White,
                                icon = Icons.Rounded.PhotoLibrary
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TagPill(
                            text = moodText,
                            containerColor = primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                        if (unified.isShared) {
                            TagPill(
                                text = "Compartida · $sharedMemberCount",
                                containerColor = Color(0xCC120C1E),
                                contentColor = Color.White,
                                icon = Icons.Rounded.Groups
                            )
                        }
                        StarRow(rating = outing.rating, size = 14.dp)
                    }
                }
            }

            Column(
                modifier = Modifier.padding(
                    horizontal = if (isPolaroid) 4.dp else 16.dp,
                    vertical = if (isPolaroid) 12.dp else 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (outing.coverPhotoBase64.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatOutingDate(outing.outingDateMillis),
                            style = MaterialTheme.typography.labelMedium,
                            color = tertiary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (unified.isShared) {
                                TagPill(
                                    text = "Compartida · $sharedMemberCount",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = primary,
                                    icon = Icons.Rounded.Groups
                                )
                            }
                            TagPill(
                                text = moodText,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = outing.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (preferences.showLocationOnCards && outing.location.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = outing.location,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (outing.coverPhotoBase64.isNullOrBlank()) {
                        Spacer(Modifier.width(8.dp))
                        StarRow(rating = outing.rating, size = 14.dp)
                    }
                }

                if (outing.anecdote.isNotBlank()) {
                    Text(
                        text = "“${outing.anecdote}”",
                        style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (drinkEntries.isNotEmpty() || outing.favoriteDrinkName.isNotBlank()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        drinkEntries.forEach { (cat, count) ->
                            val accent = cat.accentColor()
                            val label = if (preferences.hideExactDrinkCounts) {
                                cat.label
                            } else {
                                "$count ${if (count == 1) cat.label else cat.pluralLabel}"
                            }
                            TagPill(
                                text = label,
                                containerColor = accent.copy(alpha = 0.16f),
                                contentColor = accent,
                                icon = cat.icon()
                            )
                        }
                        if (outing.favoriteDrinkName.isNotBlank()) {
                            TagPill(
                                text = "Fav: ${outing.favoriteDrinkName}",
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (outing.friends.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        outing.friends.take(5).forEach { friend ->
                            FriendChipBadge(name = friend)
                        }
                        if (outing.friends.size > 5) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "+${outing.friends.size - 5}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
private fun EmptyOutingsCard(onAddOuting: () -> Unit) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_outings_1798250345352)
    } else null

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AsyncImage(
                model = R.drawable.img_empty_outings_1798250345352,
                contentDescription = stringResource(R.string.cd_empty_outings),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(MaterialTheme.shapes.large)
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.empty_outings_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.empty_outings_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onAddOuting,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("empty_add_outing_button")
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.empty_outings_cta),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

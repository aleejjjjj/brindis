package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.WrappedStats
import com.example.ui.components.Base64Image
import com.example.ui.components.accentColor
import com.example.ui.components.formatOutingDate
import com.example.ui.components.icon
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.MidnightPlum
import com.example.ui.theme.WarmAmberGold

@Composable
fun WrappedStoryScreen(
    stats: WrappedStats,
    customTitle: String = "",
    hideDrinkCounts: Boolean = false,
    onClose: () -> Unit,
    onShare: () -> Unit
) {
    BackHandler { onClose() }

    val totalSlides = 6
    var currentSlide by remember { mutableIntStateOf(0) }

    val useLimeBg = currentSlide % 2 == 1
    val bgRes = if (useLimeBg) {
        R.drawable.img_wrapped_bg_lime_1798250344747
    } else {
        R.drawable.img_wrapped_bg_coral_1798250343360
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(bgRes) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightPlum)
    ) {
        // Poster background image
        AsyncImage(
            model = bgRes,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x80120C1E),
                            Color(0x66120C1E),
                            Color(0xD9120C1E)
                        )
                    )
                )
        )

        // Tap left / right story navigation zones
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(0.35f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (currentSlide > 0) currentSlide--
                    }
                    .testTag("story_tap_prev")
            )
            Box(
                modifier = Modifier
                    .weight(0.65f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (currentSlide < totalSlides - 1) currentSlide++
                        else onClose()
                    }
                    .testTag("story_tap_next")
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top progress bars + close button
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    repeat(totalSlides) { index ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (index <= currentSlide) Color.White
                                    else Color.White.copy(alpha = 0.28f)
                                )
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = (customTitle.ifBlank { "BRINDIS WRAPPED" }).uppercase() +
                            " · ${stats.label.uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("story_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = Color.White
                        )
                    }
                }
            }

            // Slide center content
            AnimatedContent(
                targetState = currentSlide,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "wrapped_slide"
            ) { slide ->
                when (slide) {
                    0 -> SlideIntro(stats, customTitle)
                    1 -> SlideTotals(stats, hideDrinkCounts)
                    2 -> SlideTopDrink(stats, hideDrinkCounts)
                    3 -> SlideSquad(stats)
                    4 -> SlideSpotAndVibe(stats)
                    else -> SlideBestMemory(stats, onShare)
                }
            }

            // Footer hint
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${currentSlide + 1} / $totalSlides",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.72f)
                )
                Text(
                    text = if (currentSlide < totalSlides - 1) "Toca para continuar →"
                    else "Toca para salir",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun SlideIntro(stats: WrappedStats, customTitle: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = WarmAmberGold,
            modifier = Modifier.size(48.dp)
        )
        Text(
            text = customTitle.ifBlank { "Este fue\ntu año en\nBrindis" },
            style = MaterialTheme.typography.displayLarge,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = ElectricLime
        ) {
            Text(
                text = stats.label.uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = MidnightPlum,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
            )
        }
        Text(
            text = "Prepárate para revivir tus salidas, tus amigos y las anécdotas más épicas.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.88f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SlideTotals(stats: WrappedStats, hideDrinkCounts: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "TUS NÚMEROS",
            style = MaterialTheme.typography.labelMedium,
            color = ElectricLime
        )
        BigStoryNumber(value = stats.totalOutings.toString(), label = "salidas inolvidables", color = ElectricLime)
        if (!hideDrinkCounts) {
            BigStoryNumber(value = stats.totalDrinks.toString(), label = "bebidas brindadas", color = WarmAmberGold)
        } else {
            BigStoryNumber(value = stats.uniqueFriendsCount.toString(), label = "amigos contigo", color = WarmAmberGold)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StoryMiniCard(stats.totalPhotos.toString(), "fotos", Modifier.weight(1f))
            StoryMiniCard(stats.totalAnecdotes.toString(), "anécdotas", Modifier.weight(1f))
        }
    }
}

@Composable
private fun SlideTopDrink(stats: WrappedStats, hideDrinkCounts: Boolean) {
    val top = stats.topDrinkCategory
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = "TU BEBIDA ESTRELLA",
            style = MaterialTheme.typography.labelMedium,
            color = WarmAmberGold
        )
        if (top != null) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(top.category.accentColor().copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = top.category.icon(),
                    contentDescription = null,
                    tint = top.category.accentColor(),
                    modifier = Modifier.size(48.dp)
                )
            }
            Text(
                text = top.category.pluralLabel,
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            if (!hideDrinkCounts) {
                Text(
                    text = "${top.count} veces en tu copa este periodo.",
                    style = MaterialTheme.typography.titleLarge,
                    color = top.category.accentColor(),
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = "Tu elección #1 de este periodo.",
                    style = MaterialTheme.typography.titleLarge,
                    color = top.category.accentColor(),
                    textAlign = TextAlign.Center
                )
            }
            stats.topDrinkName?.let { fav ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "Favorita: $fav",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        } else {
            Text(
                text = "Sin bebidas\nregistradas aún",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SlideSquad(stats: WrappedStats) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "TU SQUAD INSEPARABLE",
            style = MaterialTheme.typography.labelMedium,
            color = ElectricLime
        )
        if (stats.topFriends.isEmpty()) {
            Text(
                text = "Etiqueta a tus amigos\nen tus próximas salidas",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                text = "${stats.uniqueFriendsCount} amigos\nbrindaron contigo",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            stats.topFriends.take(4).forEachIndexed { idx, friend ->
                val accent = when (idx) {
                    0 -> WarmAmberGold
                    1 -> ElectricLime
                    else -> ElectricCoral
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xCC1B132B),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = accent
                            )
                            Text(
                                text = friend.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "${friend.count} ${if (friend.count == 1) "salida" else "salidas"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideSpotAndVibe(stats: WrappedStats) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = "TU ESCENARIO FAVORITO",
            style = MaterialTheme.typography.labelMedium,
            color = WarmAmberGold
        )
        Icon(
            imageVector = Icons.Rounded.LocationOn,
            contentDescription = null,
            tint = ElectricCoral,
            modifier = Modifier.size(44.dp)
        )
        Text(
            text = stats.topLocation?.name ?: "Siempre cambiando de spot",
            style = MaterialTheme.typography.displaySmall,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        stats.topMood?.let { (mood, count) ->
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xCC1B132B),
                border = BorderStroke(1.dp, ElectricCoral.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "TU VIBE PRINCIPAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCoral
                    )
                    Text(
                        text = "${mood.emoji} ${mood.label}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Presente en $count ${if (count == 1) "salida" else "salidas"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }
        stats.topDayOfWeek?.let { day ->
            Text(
                text = "Tu día favorito para salir: ${day.name}",
                style = MaterialTheme.typography.titleMedium,
                color = ElectricLime,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SlideBestMemory(stats: WrappedStats, onShare: () -> Unit) {
    val best = stats.bestOuting
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "LA ANÉCDOTA DEL AÑO",
            style = MaterialTheme.typography.labelMedium,
            color = ElectricLime
        )
        if (best != null) {
            if (!best.coverPhotoBase64.isNullOrBlank()) {
                Base64Image(
                    base64 = best.coverPhotoBase64,
                    contentDescription = stringResource(R.string.cd_outing_photo),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(24.dp))
                )
            }
            Text(
                text = best.title,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatOutingDate(best.outingDateMillis),
                style = MaterialTheme.typography.labelMedium,
                color = WarmAmberGold
            )
            if (best.anecdote.isNotBlank()) {
                Text(
                    text = "“${best.anecdote}”",
                    style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                    color = Color.White.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Button(
            onClick = onShare,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricLime,
                contentColor = MidnightPlum
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("story_share_button")
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.share_wrapped),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun BigStoryNumber(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.displayLarge,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White
        )
    }
}

@Composable
private fun StoryMiniCard(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xCC1B132B),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f)
            )
        }
    }
}

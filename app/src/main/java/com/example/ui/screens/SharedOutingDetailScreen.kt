package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ImageEncoding
import com.example.data.SharedEntry
import com.example.data.SharedOuting
import com.example.data.SharedPhoto
import com.example.data.buildSharedOutingInviteText
import com.example.ui.UiState
import com.example.ui.components.Base64Image
import com.example.ui.components.FriendChipBadge
import com.example.ui.components.StarRow
import com.example.ui.components.TagPill
import com.example.ui.components.formatOutingDate
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedOutingDetailScreen(
    shared: SharedOuting,
    currentUserId: String,
    entriesState: UiState<List<SharedEntry>>,
    photosState: UiState<List<SharedPhoto>>,
    isDeleting: Boolean,
    isPostingEntry: Boolean,
    isUploadingPhoto: Boolean,
    message: String?,
    onConsumeMessage: () -> Unit,
    onBack: () -> Unit,
    onEdit: (SharedOuting) -> Unit,
    onDelete: (String) -> Unit,
    onLeave: (String) -> Unit,
    onAddEntry: (text: String, drinkName: String, drinksCount: Int, onDone: () -> Unit) -> Unit,
    onDeleteEntry: (SharedEntry) -> Unit,
    onUploadPhoto: (base64: String, caption: String) -> Unit,
    onDeletePhoto: (SharedPhoto) -> Unit,
    hasMoreEntries: Boolean = false,
    hasMorePhotos: Boolean = false,
    onLoadMoreEntries: () -> Unit = {},
    onLoadMorePhotos: () -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val isOwner = shared.ownerId == currentUserId

    var showDeleteOrLeaveDialog by remember { mutableStateOf(false) }
    var isProcessingLocalPhoto by remember { mutableStateOf(false) }
    var pendingPhotoBase64 by remember { mutableStateOf<String?>(null) }
    var photoCaptionInput by remember { mutableStateOf("") }

    // Entry composer state
    var entryText by remember { mutableStateOf("") }
    var entryDrink by remember { mutableStateOf("") }
    var entryCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            onConsumeMessage()
        }
    }

    val handlePickedUri: (android.net.Uri?) -> Unit = { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingLocalPhoto = true
                ImageEncoding.compressUriToBase64(context, uri)
                    .onSuccess { b64 ->
                        photoCaptionInput = ""
                        pendingPhotoBase64 = b64
                    }
                    .onFailure { err ->
                        snackbarHostState.showSnackbar(
                            err.localizedMessage ?: context.getString(R.string.error_photo_failed)
                        )
                    }
                isProcessingLocalPhoto = false
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedUri(uri) }

    val fallbackContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> handlePickedUri(uri) }

    val launchAddPhoto: () -> Unit = {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: Exception) {
            try {
                fallbackContentLauncher.launch("image/*")
            } catch (_: Exception) {
                scope.launch {
                    snackbarHostState.showSnackbar("No pudimos abrir tu galería de fotos.")
                }
            }
        }
    }

    val photos = (photosState as? UiState.Success)?.data ?: emptyList()
    val entries = (entriesState as? UiState.Success)?.data ?: emptyList()
    val members = shared.displayMembers()

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("shared_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isOwner) {
                            IconButton(
                                onClick = { onEdit(shared) },
                                modifier = Modifier.testTag("shared_detail_edit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.cd_edit),
                                    tint = secondary
                                )
                            }
                        }
                        IconButton(
                            onClick = { showDeleteOrLeaveDialog = true },
                            enabled = !isDeleting,
                            modifier = Modifier.testTag("shared_detail_delete_or_leave_button")
                        ) {
                            Icon(
                                imageVector = if (isOwner) Icons.Rounded.Delete else Icons.AutoMirrored.Rounded.ExitToApp,
                                contentDescription = if (isOwner) "Eliminar salida" else "Salir de la salida",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Invite code & Members card
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                        imageVector = Icons.Rounded.Groups,
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "SALIDA COMPARTIDA · ${members.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = primary
                                    )
                                }
                                Text(
                                    text = "En vivo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = secondary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        Text(
                                            text = "Código para invitar",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = shared.displayCode,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 2.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(
                                            ClipData.newPlainText("Código Brindis", shared.displayCode)
                                        )
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Código copiado: ${shared.displayCode}")
                                        }
                                    },
                                    modifier = Modifier.testTag("copy_invite_code_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copiar código",
                                        tint = primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val text = buildSharedOutingInviteText(shared.title, shared.displayCode)
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, text)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Invitar amigos"))
                                    },
                                    modifier = Modifier.testTag("share_invite_code_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Compartir código",
                                        tint = secondary
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                members.forEach { (uid, name) ->
                                    val label = if (uid == currentUserId) "$name (tú)" else name
                                    FriendChipBadge(name = label)
                                }
                            }
                        }
                    }

                    // Collaborative Photos Gallery
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ÁLBUM COMPARTIDO (${photos.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tertiary
                                )
                                OutlinedButton(
                                    onClick = launchAddPhoto,
                                    enabled = !isProcessingLocalPhoto && !isUploadingPhoto,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.testTag("shared_add_photo_button")
                                ) {
                                    if (isProcessingLocalPhoto || isUploadingPhoto) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AddAPhoto,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("Subir foto")
                                }
                            }

                            if (photos.isEmpty()) {
                                Text(
                                    text = "Aún no hay fotos. Sube la primera para que todos la vean en sus teléfonos.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                val pagerState = rememberPagerState(pageCount = { photos.size })
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(4f / 3f)
                                        .clip(RoundedCornerShape(18.dp))
                                ) {
                                    HorizontalPager(
                                        state = pagerState,
                                        modifier = Modifier.fillMaxSize()
                                    ) { page ->
                                        val photo = photos[page]
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            Base64Image(
                                                base64 = photo.imageBase64,
                                                contentDescription = stringResource(R.string.cd_outing_photo),
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color(0xBB120C1E),
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(10.dp)
                                            ) {
                                                Text(
                                                    text = if (photo.caption.isNotBlank())
                                                        "${photo.uploaderName}: ${photo.caption}"
                                                    else "Por ${photo.uploaderName}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                            if (photo.uploaderUid == currentUserId || isOwner) {
                                                IconButton(
                                                    onClick = { onDeletePhoto(photo) },
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                        .testTag("shared_delete_photo_$page")
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(0xBB120C1E)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Delete,
                                                            contentDescription = "Eliminar foto",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (photos.size > 1) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        repeat(photos.size) { index ->
                                            Box(
                                                modifier = Modifier
                                                    .padding(horizontal = 3.dp)
                                                    .size(if (pagerState.currentPage == index) 8.dp else 6.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (pagerState.currentPage == index) primary
                                                        else MaterialTheme.colorScheme.outline
                                                    )
                                            )
                                        }
                                    }
                                }
                                if (hasMorePhotos) {
                                    TextButton(
                                        onClick = onLoadMorePhotos,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("load_more_shared_photos_button")
                                    ) {
                                        Text(
                                            text = "Cargar más fotos",
                                            color = tertiary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Main info
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatOutingDate(shared.outingDateMillis),
                            style = MaterialTheme.typography.labelMedium,
                            color = tertiary
                        )
                        TagPill(
                            text = "${shared.moodEnum.emoji} ${shared.moodEnum.label}",
                            containerColor = primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    Text(
                        text = shared.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StarRow(rating = shared.rating, size = 18.dp)
                        if (shared.location.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = shared.location,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (shared.anecdote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "DESCRIPCIÓN PRINCIPAL",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = primary
                                )
                                Text(
                                    text = "“${shared.anecdote}”",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Collaborative Wall: Notes, Anecdotes & Drinks
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "APORTES DEL GRUPO (${entries.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = secondary
                                )
                                Text(
                                    text = "${maxOf(shared.totalDrinks, shared.computedTotalDrinks())} bebidas",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tertiary
                                )
                            }

                            OutlinedTextField(
                                value = entryText,
                                onValueChange = { if (it.length <= 1000) entryText = it },
                                placeholder = { Text("Agrega tu anécdota, frase épica o momento…") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("shared_entry_text_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = entryDrink,
                                    onValueChange = { if (it.length <= 80) entryDrink = it },
                                    placeholder = { Text("Bebida (opcional)") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalBar,
                                            contentDescription = null,
                                            tint = tertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("shared_entry_drink_input")
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { if (entryCount > 0) entryCount-- },
                                        enabled = entryCount > 0
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Restar bebida")
                                    }
                                    Text(
                                        text = "$entryCount",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (entryCount > 0) tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IconButton(
                                        onClick = { if (entryCount < 20) entryCount++ }
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Sumar bebida", tint = tertiary)
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    onAddEntry(entryText, entryDrink, entryCount) {
                                        entryText = ""
                                        entryDrink = ""
                                        entryCount = 0
                                    }
                                },
                                enabled = !isPostingEntry &&
                                    (entryText.isNotBlank() || entryDrink.isNotBlank() || entryCount > 0),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("shared_entry_post_button")
                            ) {
                                if (isPostingEntry) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Publicar aporte", fontWeight = FontWeight.Bold)
                                }
                            }

                            if (entries.isEmpty()) {
                                Text(
                                    text = "Todavía nadie ha escrito nada. ¡Sé el primero en sumar un recuerdo!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                entries.forEach { entry ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                FriendChipBadge(name = entry.authorName)
                                                if (entry.authorUid == currentUserId || isOwner) {
                                                    IconButton(
                                                        onClick = { onDeleteEntry(entry) },
                                                        modifier = Modifier.testTag("shared_delete_entry_${entry.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Delete,
                                                            contentDescription = "Borrar aporte",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (entry.text.isNotBlank()) {
                                                Text(
                                                    text = entry.text,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            if (entry.drinkName.isNotBlank() || entry.drinksCount > 0) {
                                                val label = buildString {
                                                    if (entry.drinksCount > 0) append("${entry.drinksCount} × ")
                                                    append(entry.drinkName.ifBlank { "bebida(s)" })
                                                }
                                                TagPill(
                                                    text = label,
                                                    containerColor = tertiary.copy(alpha = 0.18f),
                                                    contentColor = tertiary,
                                                    icon = Icons.Rounded.LocalBar
                                                )
                                            }
                                        }
                                    }
                                }
                                if (hasMoreEntries) {
                                    TextButton(
                                        onClick = onLoadMoreEntries,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("load_more_shared_entries_button")
                                    ) {
                                        Text(
                                            text = "Cargar más aportes",
                                            color = secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    // Optional caption dialog after picking a photo
    pendingPhotoBase64?.let { base64 ->
        AlertDialog(
            onDismissRequest = { pendingPhotoBase64 = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Subir foto al álbum") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Base64Image(
                        base64 = base64,
                        contentDescription = stringResource(R.string.cd_outing_photo),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    OutlinedTextField(
                        value = photoCaptionInput,
                        onValueChange = { if (it.length <= 200) photoCaptionInput = it },
                        label = { Text("Comentario (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val caption = photoCaptionInput
                    pendingPhotoBase64 = null
                    onUploadPhoto(base64, caption)
                }) {
                    Text("Subir", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPhotoBase64 = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showDeleteOrLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteOrLeaveDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(if (isOwner) "Eliminar salida compartida" else "Salir de la salida") },
            text = {
                Text(
                    if (isOwner) "Se eliminará \"${shared.title}\" para todos los miembros junto con sus fotos y aportes."
                    else "Dejarás de ver \"${shared.title}\" en tu app y tu Wrapped."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteOrLeaveDialog = false
                    if (isOwner) onDelete(shared.id) else onLeave(shared.id)
                }) {
                    Text(
                        text = if (isOwner) stringResource(R.string.delete) else "Salir",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteOrLeaveDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

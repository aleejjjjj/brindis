package com.example.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutUser
import com.example.data.Outing
import com.example.data.OutingDraft
import com.example.data.OutingRepository
import com.example.data.SharedOutingRepository
import com.example.data.buildShareText
import com.example.prefs.AppPreferences
import com.example.prefs.StartTabChoice
import com.example.prefs.WidgetPrefsBridge
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomizationScreen
import com.example.ui.screens.OutingDetailScreen
import com.example.ui.screens.OutingEditorScreen
import com.example.ui.screens.OutingsFeedScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SharedOutingDetailScreen
import com.example.ui.screens.WrappedDashboardScreen
import com.example.ui.screens.WrappedStoryScreen
import com.example.widget.BrindisWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class BrindisTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    OUTINGS(R.string.tab_outings, Icons.Rounded.Celebration, Icons.Outlined.Celebration, "nav_tab_outings"),
    WRAPPED(R.string.tab_wrapped, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_tab_wrapped"),
    STYLE(R.string.tab_style, Icons.Rounded.Palette, Icons.Outlined.Palette, "nav_tab_style"),
    PROFILE(R.string.tab_profile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_tab_profile")
}

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class Detail(val outingId: String) : OverlayRoute
    data class SharedDetail(val sharedId: String) : OverlayRoute
    data class Editor(val initialDraft: OutingDraft) : OverlayRoute
    data object WrappedStories : OverlayRoute
}

@Composable
fun BrindisApp(
    preferences: AppPreferences = AppPreferences(),
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit = {},
    onResetPreferences: () -> Unit = {}
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedBrindisShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: "",
                email = user.email ?: "",
                preferences = preferences,
                onUpdatePreferences = onUpdatePreferences,
                onResetPreferences = onResetPreferences
            )
        }
    }
}

@Composable
private fun AuthenticatedBrindisShell(
    currentUserId: String,
    displayName: String,
    email: String,
    preferences: AppPreferences,
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onResetPreferences: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BrindisViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                BrindisViewModel(
                    repository = OutingRepository(db),
                    sharedRepository = SharedOutingRepository(db),
                    currentUserId = currentUserId,
                    currentUserName = displayName.ifBlank { email.substringBefore("@") }
                )
            }
        }
    )

    val outingsState by viewModel.outingsState.collectAsStateWithLifecycle()
    val sharedOutingsState by viewModel.sharedOutingsState.collectAsStateWithLifecycle()
    val unifiedOutingsState by viewModel.unifiedOutingsState.collectAsStateWithLifecycle()
    val filteredOutings by viewModel.filteredUnifiedOutings.collectAsStateWithLifecycle()
    val availableYears by viewModel.availableYears.collectAsStateWithLifecycle()
    val selectedYear by viewModel.selectedYear.collectAsStateWithLifecycle()
    val wrappedStats by viewModel.wrappedStats.collectAsStateWithLifecycle()
    val allTimeStats by viewModel.allTimeStats.collectAsStateWithLifecycle()
    val knownFriends by viewModel.knownFriends.collectAsStateWithLifecycle()
    val selectedPhotos by viewModel.selectedPhotos.collectAsStateWithLifecycle()
    val sharedEntriesState by viewModel.sharedEntriesState.collectAsStateWithLifecycle()
    val sharedPhotosState by viewModel.sharedPhotosState.collectAsStateWithLifecycle()
    val hasMoreOutings by viewModel.hasMoreOutings.collectAsStateWithLifecycle()
    val hasMoreSharedEntries by viewModel.hasMoreSharedEntries.collectAsStateWithLifecycle()
    val hasMoreSharedPhotos by viewModel.hasMoreSharedPhotos.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isDeleting by viewModel.isDeleting.collectAsStateWithLifecycle()
    val isJoining by viewModel.isJoining.collectAsStateWithLifecycle()
    val isPostingEntry by viewModel.isPostingEntry.collectAsStateWithLifecycle()
    val isUploadingSharedPhoto by viewModel.isUploadingSharedPhoto.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    var activeTab by remember {
        mutableStateOf(
            if (preferences.startTab == StartTabChoice.WRAPPED) BrindisTab.WRAPPED
            else BrindisTab.OUTINGS
        )
    }
    var overlayRoute by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        message?.let { text ->
            snackbarHostState.showSnackbar(text)
            viewModel.consumeMessage()
        }
    }

    // Keep Android Home Screen Widget stats in sync whenever outings change
    LaunchedEffect(wrappedStats) {
        WidgetPrefsBridge.saveStatsForWidget(
            context = context,
            outings = wrappedStats.totalOutings,
            drinks = wrappedStats.totalDrinks,
            topDrink = wrappedStats.topDrinkCategory?.category?.pluralLabel ?: "Sin registros"
        )
        BrindisWidgetProvider.updateAllWidgets(context)
    }

    val shareWrapped: () -> Unit = {
        val shareText = buildShareText(wrappedStats)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir tu Brindis Wrapped"))
    }

    val allOutings = (outingsState as? UiState.Success)?.data ?: emptyList()
    val allSharedOutings = (sharedOutingsState as? UiState.Success)?.data ?: emptyList()

    LaunchedEffect(overlayRoute) {
        val activeSharedId = (overlayRoute as? OverlayRoute.SharedDetail)?.sharedId
        viewModel.setActiveSharedOuting(activeSharedId)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when (val route = overlayRoute) {
            is OverlayRoute.Detail -> {
                val outing = allOutings.firstOrNull { it.id == route.outingId }
                if (outing != null) {
                    OutingDetailScreen(
                        outing = outing,
                        photosState = selectedPhotos,
                        isDeleting = isDeleting,
                        onLoadPhotos = { viewModel.loadPhotosForOuting(it) },
                        onBack = { overlayRoute = OverlayRoute.None },
                        onEdit = { target, photos ->
                            overlayRoute = OverlayRoute.Editor(target.toDraft(photos))
                        },
                        onDelete = { id ->
                            viewModel.deleteOuting(id) {
                                overlayRoute = OverlayRoute.None
                            }
                        },
                        onConvertToShared = { target, photos ->
                            viewModel.convertPersonalToShared(target, photos) { sharedCode ->
                                overlayRoute = OverlayRoute.SharedDetail(sharedCode)
                            }
                        }
                    )
                } else {
                    overlayRoute = OverlayRoute.None
                }
            }

            is OverlayRoute.SharedDetail -> {
                val shared = allSharedOutings.firstOrNull { it.id == route.sharedId }
                if (shared != null) {
                    SharedOutingDetailScreen(
                        shared = shared,
                        currentUserId = currentUserId,
                        entriesState = sharedEntriesState,
                        photosState = sharedPhotosState,
                        isDeleting = isDeleting,
                        isPostingEntry = isPostingEntry,
                        isUploadingPhoto = isUploadingSharedPhoto,
                        message = message,
                        onConsumeMessage = { viewModel.consumeMessage() },
                        onBack = { overlayRoute = OverlayRoute.None },
                        onEdit = { target ->
                            overlayRoute = OverlayRoute.Editor(target.toDraft())
                        },
                        onDelete = { id ->
                            viewModel.deleteSharedOuting(id) {
                                overlayRoute = OverlayRoute.None
                            }
                        },
                        onLeave = { id ->
                            viewModel.leaveSharedOuting(id) {
                                overlayRoute = OverlayRoute.None
                            }
                        },
                        onAddEntry = { text, drinkName, count, onDone ->
                            viewModel.addSharedEntry(shared.id, text, drinkName, count, onDone)
                        },
                        onDeleteEntry = { entry ->
                            viewModel.deleteSharedEntry(shared, entry)
                        },
                        onUploadPhoto = { b64, caption ->
                            viewModel.addSharedPhoto(shared, b64, caption)
                        },
                        onDeletePhoto = { photo ->
                            viewModel.deleteSharedPhoto(shared, photo)
                        },
                        hasMoreEntries = hasMoreSharedEntries,
                        hasMorePhotos = hasMoreSharedPhotos,
                        onLoadMoreEntries = { viewModel.loadMoreSharedEntries() },
                        onLoadMorePhotos = { viewModel.loadMoreSharedPhotos() }
                    )
                } else if (sharedOutingsState is UiState.Success) {
                    // Wait briefly after join/create before dismissing if snapshot hasn't arrived
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.CircularProgressIndicator()
                    }
                } else {
                    overlayRoute = OverlayRoute.None
                }
            }

            is OverlayRoute.Editor -> {
                OutingEditorScreen(
                    initialDraft = route.initialDraft,
                    knownFriends = knownFriends,
                    isSaving = isSaving,
                    onSave = { draft ->
                        viewModel.saveOuting(draft) { savedId, isShared ->
                            overlayRoute = if (isShared) {
                                OverlayRoute.SharedDetail(savedId)
                            } else {
                                OverlayRoute.None
                            }
                        }
                    },
                    onCancel = {
                        overlayRoute = if (route.initialDraft.isShared && !route.initialDraft.existingId.isNullOrBlank()) {
                            OverlayRoute.SharedDetail(route.initialDraft.existingId)
                        } else {
                            OverlayRoute.None
                        }
                    },
                    onError = { msg -> viewModel.showMessage(msg) }
                )
            }

            OverlayRoute.WrappedStories -> {
                WrappedStoryScreen(
                    stats = wrappedStats,
                    customTitle = preferences.customWrappedTitle,
                    hideDrinkCounts = preferences.hideExactDrinkCounts,
                    onClose = { overlayRoute = OverlayRoute.None },
                    onShare = shareWrapped
                )
            }

            OverlayRoute.None -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        floatingActionButton = {
                            if (activeTab == BrindisTab.OUTINGS) {
                                FloatingActionButton(
                                    onClick = {
                                        overlayRoute = OverlayRoute.Editor(OutingDraft())
                                    },
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.testTag("fab_add_outing")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.cd_add_outing)
                                    )
                                }
                            }
                        },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    BrindisTab.entries.forEach { tab ->
                                        val selected = activeTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { activeTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primary,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                ) {
                                    Spacer(Modifier.weight(1f))
                                    BrindisTab.entries.forEach { tab ->
                                        val selected = activeTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { activeTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primary,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                }
                            }

                            Box(
                                modifier = Modifier.weight(1f).fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                when (activeTab) {
                                    BrindisTab.OUTINGS -> OutingsFeedScreen(
                                        outingsState = unifiedOutingsState,
                                        filteredOutings = filteredOutings,
                                        availableYears = availableYears,
                                        selectedYear = selectedYear,
                                        stats = wrappedStats,
                                        preferences = preferences,
                                        isJoining = isJoining,
                                        onSelectYear = { viewModel.selectYear(it) },
                                        onOpenOuting = { unified ->
                                            overlayRoute = if (unified.isShared && unified.shared != null) {
                                                OverlayRoute.SharedDetail(unified.shared.id)
                                            } else {
                                                OverlayRoute.Detail(unified.outing.id)
                                            }
                                        },
                                        onAddOuting = {
                                            overlayRoute = OverlayRoute.Editor(OutingDraft())
                                        },
                                        onOpenWrapped = {
                                            if (filteredOutings.isNotEmpty()) {
                                                overlayRoute = OverlayRoute.WrappedStories
                                            } else {
                                                activeTab = BrindisTab.WRAPPED
                                            }
                                        },
                                        onJoinByCode = { code ->
                                            viewModel.joinSharedOuting(code) { joinedCode ->
                                                overlayRoute = OverlayRoute.SharedDetail(joinedCode)
                                            }
                                        },
                                        hasMoreOutings = hasMoreOutings,
                                        onLoadMore = { viewModel.loadMoreOutings() }
                                    )

                                    BrindisTab.WRAPPED -> WrappedDashboardScreen(
                                        stats = wrappedStats,
                                        availableYears = availableYears,
                                        selectedYear = selectedYear,
                                        preferences = preferences,
                                        onSelectYear = { viewModel.selectYear(it) },
                                        onPlayWrapped = {
                                            overlayRoute = OverlayRoute.WrappedStories
                                        },
                                        onShareWrapped = shareWrapped,
                                        onAddOuting = {
                                            overlayRoute = OverlayRoute.Editor(OutingDraft())
                                        }
                                    )

                                    BrindisTab.STYLE -> CustomizationScreen(
                                        preferences = preferences,
                                        stats = wrappedStats,
                                        onUpdatePreferences = onUpdatePreferences,
                                        onResetPreferences = onResetPreferences,
                                        onMessage = { msg -> viewModel.showMessage(msg) }
                                    )

                                    BrindisTab.PROFILE -> ProfileScreen(
                                        displayName = displayName,
                                        email = email,
                                        allTimeStats = allTimeStats,
                                        onSignOut = {
                                            signOutUser(credentialManager, scope)
                                        }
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

private fun Outing.toDraft(photosBase64: List<String>): OutingDraft = OutingDraft(
    existingId = id,
    title = title,
    anecdote = anecdote,
    location = location,
    outingDateMillis = outingDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
    mood = moodEnum,
    rating = rating.coerceIn(1, 5),
    favoriteDrinkName = favoriteDrinkName,
    beerCount = beerCount,
    wineCount = wineCount,
    cocktailCount = cocktailCount,
    spiritCount = spiritCount,
    mocktailCount = mocktailCount,
    otherCount = otherCount,
    friends = friends,
    photosBase64 = photosBase64
)

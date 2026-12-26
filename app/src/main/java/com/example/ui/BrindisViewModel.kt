package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Outing
import com.example.data.OutingDraft
import com.example.data.OutingPhoto
import com.example.data.OutingRepository
import com.example.data.SharedEntry
import com.example.data.SharedOuting
import com.example.data.SharedOutingRepository
import com.example.data.SharedPhoto
import com.example.data.UnifiedOuting
import com.example.data.WrappedStats
import com.example.data.computeWrappedStats
import com.example.data.normalizeInviteCode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class BrindisViewModel(
    private val repository: OutingRepository,
    private val sharedRepository: SharedOutingRepository,
    val currentUserId: String,
    val currentUserName: String
) : ViewModel() {

    private val currentCalendarYear: Int = Calendar.getInstance().get(Calendar.YEAR)

    private val _selectedYear = MutableStateFlow<Int?>(null)
    val selectedYear: StateFlow<Int?> = _selectedYear.asStateFlow()

    private val _personalLimit = MutableStateFlow(OutingRepository.DEFAULT_PAGE_SIZE)
    private val _sharedLimit = MutableStateFlow(SharedOutingRepository.DEFAULT_SHARED_PAGE_SIZE)
    private val _sharedEntriesLimit = MutableStateFlow(SharedOutingRepository.DEFAULT_ENTRIES_PAGE_SIZE)
    private val _sharedPhotosLimit = MutableStateFlow(SharedOutingRepository.DEFAULT_PHOTOS_PAGE_SIZE)

    private val _discoveredYears = MutableStateFlow(setOf(currentCalendarYear))
    private val _lastAllTimeStats = MutableStateFlow(computeWrappedStats(emptyList(), "Histórico"))

    private val photosCache = mutableMapOf<String, List<OutingPhoto>>()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isDeleting = MutableStateFlow(false)
    val isDeleting: StateFlow<Boolean> = _isDeleting.asStateFlow()

    private val _isJoining = MutableStateFlow(false)
    val isJoining: StateFlow<Boolean> = _isJoining.asStateFlow()

    private val _isPostingEntry = MutableStateFlow(false)
    val isPostingEntry: StateFlow<Boolean> = _isPostingEntry.asStateFlow()

    private val _isUploadingSharedPhoto = MutableStateFlow(false)
    val isUploadingSharedPhoto: StateFlow<Boolean> = _isUploadingSharedPhoto.asStateFlow()

    private val _selectedPhotos = MutableStateFlow<UiState<List<OutingPhoto>>>(UiState.Success(emptyList()))
    val selectedPhotos: StateFlow<UiState<List<OutingPhoto>>> = _selectedPhotos.asStateFlow()

    private val _activeSharedId = MutableStateFlow<String?>(null)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    // Personal outings real-time flow (server-side year filter + pagination limit)
    val outingsState: StateFlow<UiState<List<Outing>>> = combine(_selectedYear, _personalLimit) { year, limit ->
        year to limit
    }.flatMapLatest { (year, limit) ->
        repository.observeOutings(currentUserId, yearFilter = year, limit = limit)
            .map<List<Outing>, UiState<List<Outing>>> { list ->
                if (list.isNotEmpty()) {
                    _discoveredYears.value = _discoveredYears.value + list.map { it.year }
                }
                UiState.Success(list)
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing outings", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "No pudimos cargar tus salidas."))
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    // Shared outings real-time flow (server-side ordering, year filter + pagination limit)
    val sharedOutingsState: StateFlow<UiState<List<SharedOuting>>> = combine(_selectedYear, _sharedLimit) { year, limit ->
        year to limit
    }.flatMapLatest { (year, limit) ->
        sharedRepository.observeSharedOutings(currentUserId, yearFilter = year, limit = limit)
            .map<List<SharedOuting>, UiState<List<SharedOuting>>> { list ->
                if (list.isNotEmpty()) {
                    _discoveredYears.value = _discoveredYears.value + list.map { it.year }
                }
                UiState.Success(list)
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing shared outings", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "No pudimos cargar las salidas compartidas."))
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    // Merged feed: personal + shared outings sorted newest-first
    val unifiedOutingsState: StateFlow<UiState<List<UnifiedOuting>>> =
        combine(outingsState, sharedOutingsState) { personal, shared ->
            when {
                personal is UiState.Error && shared is UiState.Error ->
                    UiState.Error(personal.message)
                personal is UiState.Loading && shared is UiState.Loading ->
                    UiState.Loading
                else -> {
                    val personalList = (personal as? UiState.Success)?.data
                        ?.map { UnifiedOuting(outing = it, isShared = false) }
                        ?: emptyList()
                    val sharedList = (shared as? UiState.Success)?.data
                        ?.map { UnifiedOuting(outing = it.toOuting(), isShared = true, shared = it) }
                        ?: emptyList()
                    val merged = (personalList + sharedList)
                        .sortedByDescending { it.outing.outingDateMillis }
                    if (_selectedYear.value == null) {
                        _lastAllTimeStats.value = computeWrappedStats(merged.map { it.outing }, "Histórico")
                    }
                    UiState.Success(merged)
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val hasMoreOutings: StateFlow<Boolean> = combine(
        outingsState,
        sharedOutingsState,
        _personalLimit,
        _sharedLimit
    ) { personal, shared, pLimit, sLimit ->
        val pCount = (personal as? UiState.Success)?.data?.size ?: 0
        val sCount = (shared as? UiState.Success)?.data?.size ?: 0
        (pCount >= pLimit && pLimit < OutingRepository.MAX_QUERY_LIMIT) ||
            (sCount >= sLimit && sLimit < SharedOutingRepository.MAX_SHARED_LIMIT)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = false
    )

    val sharedEntriesState: StateFlow<UiState<List<SharedEntry>>> = combine(
        _activeSharedId,
        _sharedEntriesLimit
    ) { sharedId, limit -> sharedId to limit }
        .flatMapLatest { (sharedId, limit) ->
            if (sharedId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                sharedRepository.observeEntries(sharedId, limit = limit)
                    .map<List<SharedEntry>, UiState<List<SharedEntry>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreError(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing shared entries", firestoreError ?: error)
                        emit(UiState.Error("No pudimos cargar los aportes del grupo."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    val hasMoreSharedEntries: StateFlow<Boolean> = combine(
        sharedEntriesState,
        _sharedEntriesLimit
    ) { state, limit ->
        val count = (state as? UiState.Success)?.data?.size ?: 0
        count >= limit && limit < SharedOutingRepository.MAX_ENTRIES_LIMIT
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = false
    )

    val sharedPhotosState: StateFlow<UiState<List<SharedPhoto>>> = combine(
        _activeSharedId,
        _sharedPhotosLimit
    ) { sharedId, limit -> sharedId to limit }
        .flatMapLatest { (sharedId, limit) ->
            if (sharedId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                sharedRepository.observePhotos(sharedId, limit = limit)
                    .map<List<SharedPhoto>, UiState<List<SharedPhoto>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreError(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing shared photos", firestoreError ?: error)
                        emit(UiState.Error("No pudimos cargar las fotos compartidas."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    val hasMoreSharedPhotos: StateFlow<Boolean> = combine(
        sharedPhotosState,
        _sharedPhotosLimit
    ) { state, limit ->
        val count = (state as? UiState.Success)?.data?.size ?: 0
        count >= limit && limit < SharedOutingRepository.MAX_PHOTOS_LIMIT
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = false
    )

    val availableYears: StateFlow<List<Int>> = _discoveredYears
        .map { years -> (years + currentCalendarYear).sortedDescending() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = listOf(currentCalendarYear)
        )

    val filteredUnifiedOutings: StateFlow<List<UnifiedOuting>> =
        combine(unifiedOutingsState, selectedYear) { state, year ->
            val all = (state as? UiState.Success)?.data ?: emptyList()
            if (year == null) all else all.filter { it.outing.year == year }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val wrappedStats: StateFlow<WrappedStats> = combine(filteredUnifiedOutings, selectedYear) { unified, year ->
        val label = year?.toString() ?: currentCalendarYear.toString()
        val scopeLabel = if (year == null) "Histórico" else label
        computeWrappedStats(unified.map { it.outing }, scopeLabel)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = computeWrappedStats(emptyList(), "Histórico")
    )

    val allTimeStats: StateFlow<WrappedStats> = _lastAllTimeStats.asStateFlow()

    val knownFriends: StateFlow<List<String>> = unifiedOutingsState
        .map { state ->
            if (state !is UiState.Success) return@map emptyList()
            state.data
                .flatMap { it.outing.friends }
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .take(24)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun selectYear(year: Int?) {
        if (_selectedYear.value != year) {
            _selectedYear.value = year
            _personalLimit.value = OutingRepository.DEFAULT_PAGE_SIZE
            _sharedLimit.value = SharedOutingRepository.DEFAULT_SHARED_PAGE_SIZE
        }
    }

    fun loadMoreOutings() {
        val nextPersonal = (_personalLimit.value + OutingRepository.DEFAULT_PAGE_SIZE)
            .coerceAtMost(OutingRepository.MAX_QUERY_LIMIT)
        val nextShared = (_sharedLimit.value + SharedOutingRepository.DEFAULT_SHARED_PAGE_SIZE)
            .coerceAtMost(SharedOutingRepository.MAX_SHARED_LIMIT)
        _personalLimit.value = nextPersonal
        _sharedLimit.value = nextShared
    }

    fun loadMoreSharedEntries() {
        _sharedEntriesLimit.value = (_sharedEntriesLimit.value + SharedOutingRepository.DEFAULT_ENTRIES_PAGE_SIZE)
            .coerceAtMost(SharedOutingRepository.MAX_ENTRIES_LIMIT)
    }

    fun loadMoreSharedPhotos() {
        _sharedPhotosLimit.value = (_sharedPhotosLimit.value + SharedOutingRepository.DEFAULT_PHOTOS_PAGE_SIZE)
            .coerceAtMost(SharedOutingRepository.MAX_PHOTOS_LIMIT)
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun showMessage(text: String) {
        _message.value = text
    }

    fun setActiveSharedOuting(sharedId: String?) {
        if (_activeSharedId.value != sharedId) {
            _activeSharedId.value = sharedId
            _sharedEntriesLimit.value = SharedOutingRepository.DEFAULT_ENTRIES_PAGE_SIZE
            _sharedPhotosLimit.value = SharedOutingRepository.DEFAULT_PHOTOS_PAGE_SIZE
        }
    }

    fun loadPhotosForOuting(outingId: String) {
        if (outingId.isBlank()) {
            _selectedPhotos.value = UiState.Success(emptyList())
            return
        }
        photosCache[outingId]?.let { cached ->
            _selectedPhotos.value = UiState.Success(cached)
            return
        }
        _selectedPhotos.value = UiState.Loading
        viewModelScope.launch {
            repository.getOutingPhotos(currentUserId, outingId)
                .onSuccess { photos ->
                    photosCache[outingId] = photos
                    _selectedPhotos.value = UiState.Success(photos)
                }
                .onFailure { err ->
                    _selectedPhotos.value = UiState.Error(
                        err.localizedMessage ?: "No se pudieron cargar las fotos."
                    )
                }
        }
    }

    fun saveOuting(draft: OutingDraft, onSuccess: (String, Boolean) -> Unit) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            if (draft.isShared) {
                val existingSharedId = draft.existingId
                if (existingSharedId.isNullOrBlank()) {
                    sharedRepository.createSharedOuting(currentUserId, currentUserName, draft)
                        .onSuccess { code ->
                            _isSaving.value = false
                            _message.value = "¡Salida compartida creada! Código: $code"
                            onSuccess(code, true)
                        }
                        .onFailure { err ->
                            _isSaving.value = false
                            _message.value = err.localizedMessage ?: "No pudimos crear la salida compartida."
                        }
                } else {
                    sharedRepository.updateSharedOuting(currentUserId, existingSharedId, draft)
                        .onSuccess {
                            _isSaving.value = false
                            _message.value = "Salida compartida actualizada."
                            onSuccess(existingSharedId, true)
                        }
                        .onFailure { err ->
                            _isSaving.value = false
                            _message.value = err.localizedMessage ?: "No pudimos actualizar la salida."
                        }
                }
            } else {
                repository.saveOuting(currentUserId, draft)
                    .onSuccess { savedId ->
                        photosCache.remove(savedId)
                        _isSaving.value = false
                        _message.value = if (draft.existingId == null) {
                            "¡Salida guardada en tu Wrapped!"
                        } else {
                            "Salida actualizada."
                        }
                        onSuccess(savedId, false)
                    }
                    .onFailure { err ->
                        _isSaving.value = false
                        _message.value = err.localizedMessage ?: "No pudimos guardar la salida."
                    }
            }
        }
    }

    fun convertPersonalToShared(
        outing: Outing,
        photosBase64: List<String>,
        onSuccess: (String) -> Unit
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val draft = OutingDraft(
                isShared = true,
                title = outing.title,
                anecdote = outing.anecdote,
                location = outing.location,
                outingDateMillis = outing.outingDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                mood = outing.moodEnum,
                rating = outing.rating.coerceIn(1, 5),
                favoriteDrinkName = outing.favoriteDrinkName,
                beerCount = outing.beerCount,
                wineCount = outing.wineCount,
                cocktailCount = outing.cocktailCount,
                spiritCount = outing.spiritCount,
                mocktailCount = outing.mocktailCount,
                otherCount = outing.otherCount,
                friends = outing.friends,
                photosBase64 = photosBase64.take(3)
            )
            sharedRepository.createSharedOuting(currentUserId, currentUserName, draft)
                .onSuccess { code ->
                    // Remove personal copy only after shared copy is confirmed committed
                    val deleteResult = repository.deleteOuting(currentUserId, outing.id)
                    photosCache.remove(outing.id)
                    _isSaving.value = false
                    _message.value = if (deleteResult.isSuccess) {
                        "¡Ahora es compartida! Comparte el código $code"
                    } else {
                        "Compartida con código $code, pero no pudimos borrar la copia privada."
                    }
                    onSuccess(code)
                }
                .onFailure { err ->
                    _isSaving.value = false
                    _message.value = err.localizedMessage ?: "No pudimos compartir la salida."
                }
        }
    }

    fun joinSharedOuting(rawCode: String, onSuccess: (String) -> Unit) {
        val code = normalizeInviteCode(rawCode)
        val alreadyJoined = (sharedOutingsState.value as? UiState.Success)
            ?.data?.any { it.id == code } == true
        if (alreadyJoined) {
            _message.value = "Ya formas parte de esta salida."
            onSuccess(code)
            return
        }
        if (_isJoining.value) return
        viewModelScope.launch {
            _isJoining.value = true
            sharedRepository.joinByInviteCode(currentUserId, currentUserName, code)
                .onSuccess { joinedCode ->
                    _isJoining.value = false
                    _message.value = "¡Te uniste a la salida compartida!"
                    onSuccess(joinedCode)
                }
                .onFailure { err ->
                    _isJoining.value = false
                    _message.value = err.localizedMessage ?: "No pudimos unirte con ese código."
                }
        }
    }

    fun deleteOuting(outingId: String, onSuccess: () -> Unit) {
        if (_isDeleting.value) return
        viewModelScope.launch {
            _isDeleting.value = true
            repository.deleteOuting(currentUserId, outingId)
                .onSuccess {
                    photosCache.remove(outingId)
                    _isDeleting.value = false
                    _message.value = "Salida eliminada."
                    onSuccess()
                }
                .onFailure { err ->
                    _isDeleting.value = false
                    _message.value = err.localizedMessage ?: "No pudimos eliminar la salida."
                }
        }
    }

    fun deleteSharedOuting(sharedId: String, onSuccess: () -> Unit) {
        if (_isDeleting.value) return
        viewModelScope.launch {
            _isDeleting.value = true
            sharedRepository.deleteSharedOuting(currentUserId, sharedId)
                .onSuccess {
                    _isDeleting.value = false
                    _message.value = "Salida compartida eliminada."
                    onSuccess()
                }
                .onFailure { err ->
                    _isDeleting.value = false
                    _message.value = err.localizedMessage ?: "No pudimos eliminar la salida."
                }
        }
    }

    fun leaveSharedOuting(sharedId: String, onSuccess: () -> Unit) {
        if (_isDeleting.value) return
        viewModelScope.launch {
            _isDeleting.value = true
            sharedRepository.leaveSharedOuting(currentUserId, sharedId)
                .onSuccess {
                    _isDeleting.value = false
                    _message.value = "Saliste de la salida compartida."
                    onSuccess()
                }
                .onFailure { err ->
                    _isDeleting.value = false
                    _message.value = err.localizedMessage ?: "No pudimos salir de la salida."
                }
        }
    }

    fun addSharedEntry(
        sharedId: String,
        text: String,
        drinkName: String,
        drinksCount: Int,
        onSuccess: () -> Unit
    ) {
        if (_isPostingEntry.value) return
        viewModelScope.launch {
            _isPostingEntry.value = true
            sharedRepository.addEntry(
                sharedId = sharedId,
                authorUid = currentUserId,
                authorName = currentUserName,
                text = text,
                drinkName = drinkName,
                drinksCount = drinksCount
            ).onSuccess {
                _isPostingEntry.value = false
                onSuccess()
            }.onFailure { err ->
                _isPostingEntry.value = false
                _message.value = err.localizedMessage ?: "No pudimos publicar tu aporte."
            }
        }
    }

    fun deleteSharedEntry(shared: SharedOuting, entry: SharedEntry) {
        viewModelScope.launch {
            sharedRepository.deleteEntry(
                sharedId = shared.id,
                entryId = entry.id,
                currentEntryCount = shared.entryCount,
                currentTotalDrinks = shared.totalDrinks,
                drinksToSubtract = entry.drinksCount
            ).onFailure { err ->
                _message.value = err.localizedMessage ?: "No se pudo borrar el aporte."
            }
        }
    }

    fun addSharedPhoto(
        shared: SharedOuting,
        imageBase64: String,
        caption: String
    ) {
        if (_isUploadingSharedPhoto.value) return
        viewModelScope.launch {
            _isUploadingSharedPhoto.value = true
            sharedRepository.addPhoto(
                sharedId = shared.id,
                uploaderUid = currentUserId,
                uploaderName = currentUserName,
                imageBase64 = imageBase64,
                caption = caption,
                shouldSetCover = shared.coverPhotoBase64.isNullOrBlank()
            ).onSuccess {
                _isUploadingSharedPhoto.value = false
                _message.value = "¡Foto subida al álbum compartido!"
            }.onFailure { err ->
                _isUploadingSharedPhoto.value = false
                _message.value = err.localizedMessage ?: "No pudimos subir la foto."
            }
        }
    }

    fun deleteSharedPhoto(shared: SharedOuting, photo: SharedPhoto) {
        viewModelScope.launch {
            sharedRepository.deletePhoto(
                sharedId = shared.id,
                photoId = photo.id,
                currentPhotoCount = shared.photoCount
            ).onSuccess {
                _message.value = "Foto eliminada."
            }.onFailure { err ->
                _message.value = err.localizedMessage ?: "No pudimos eliminar la foto."
            }
        }
    }

    private companion object {
        const val TAG = "BrindisVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

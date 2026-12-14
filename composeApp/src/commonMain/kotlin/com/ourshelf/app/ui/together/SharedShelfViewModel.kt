package com.ourshelf.app.ui.together

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.ourshelf.app.core.model.MediaSearchResult
import com.ourshelf.app.core.model.MediaStatus
import com.ourshelf.app.core.model.MediaType
import com.ourshelf.app.data.cloud.ActivityEvent
import com.ourshelf.app.data.cloud.CloudException
import com.ourshelf.app.data.cloud.SharedItem
import com.ourshelf.app.data.cloud.SharedShelf
import com.ourshelf.app.data.cloud.SharedShelfRepository
import com.ourshelf.app.data.repository.MediaRepository
import com.ourshelf.app.data.repository.SearchRepository
import com.ourshelf.app.ui.navigation.SharedShelfRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface InviteState {
    data object Hidden : InviteState
    data object Loading : InviteState
    data object Failed : InviteState
    data class Ready(val token: String) : InviteState
}

data class SharedShelfUiState(
    val isLoading: Boolean = true,
    /** Raf silinmiş ya da üyelikten çıkarılmışım. */
    val gone: Boolean = false,
    /** Son yenileme başarısız; ekrandaki veri eski olabilir. */
    val offline: Boolean = false,
    val shelf: SharedShelf? = null,
    val items: List<SharedItem> = emptyList(),
    val activity: List<ActivityEvent> = emptyList(),
    val myUid: String = "",
    val invite: InviteState = InviteState.Hidden,
    val addQuery: String = "",
    val addResults: List<MediaSearchResult> = emptyList(),
    val addLoading: Boolean = false,
) {
    val memberUids: List<String> get() = shelf?.members.orEmpty().map { it.uid }
    val myName: String get() = shelf?.members?.firstOrNull { it.uid == myUid }?.name.orEmpty()
    val isOwner: Boolean get() = shelf != null && shelf.ownerUid == myUid
    val sections: ShelfSections get() = sectionsFor(items, memberUids, myUid)
    val undecidedCount: Int get() = items.count { !it.isDecidedBy(myUid) }
    val onShelf: Set<String> get() = items.mapTo(HashSet()) { it.externalId }
}

/**
 * Paylaşılan raf ekranı. Ekran açıkken raf belgesi birkaç saniyede bir yoklanır; `updatedAt` değiştiyse içerik
 * yeniden yüklenir (başkalarının eklediği eserler ve oylar kısa sürede görünür).
 */
class SharedShelfViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: SharedShelfRepository,
    private val mediaRepository: MediaRepository,
    private val searchRepository: SearchRepository,
) : ViewModel() {

    val shelfId: String = savedStateHandle.toRoute<SharedShelfRoute>().shelfId

    private val state = MutableStateFlow(SharedShelfUiState())
    val uiState: StateFlow<SharedShelfUiState> = state.asStateFlow()

    private val closed = Channel<Unit>(Channel.BUFFERED)

    /** Raftan ayrıldım ya da rafı sildim: ekran kapanmalı. */
    val closedFlow: Flow<Unit> = closed.receiveAsFlow()

    private val addQuery = MutableStateFlow("")
    private var pollJob: Job? = null
    private var inviteToken: String? = null

    init {
        // "Rafa ekle": sorgu boşken kendi kütüphanem, yazınca tüm türlerde çevrimiçi arama.
        viewModelScope.launch {
            combine(addQuery.debounce(ADD_DEBOUNCE_MS), mediaRepository.observeLibrary()) { q, lib -> q.trim() to lib }
                .collectLatest { (query, library) ->
                    if (query.length < 2) {
                        val mine = library.filter { it.status != MediaStatus.COMPLETED }.map { it.toSearchResult() }
                        state.update { it.copy(addResults = mine, addLoading = false) }
                    } else {
                        state.update { it.copy(addLoading = true) }
                        val results = runCatching { searchRepository.search(query, MediaType.entries) }
                            .getOrDefault(emptyList())
                            .flatMap { it.results.take(4) }
                        state.update { it.copy(addResults = results, addLoading = false) }
                    }
                }
        }
    }

    fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            reload(force = true)
            while (isActive) {
                delay(POLL_INTERVAL_MS)
                reload(force = false)
            }
        }
    }

    fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    private suspend fun reload(force: Boolean) {
        try {
            val uid = repository.myUid()
            val shelf = repository.shelf(shelfId)
            if (shelf == null) {
                state.update { it.copy(isLoading = false, gone = true) }
                return
            }
            if (force || shelf.updatedAt != state.value.shelf?.updatedAt) {
                val items = repository.items(shelfId)
                val activity = repository.activity(shelfId)
                state.update {
                    it.copy(isLoading = false, offline = false, shelf = shelf, items = items, activity = activity, myUid = uid)
                }
            } else {
                state.update { it.copy(offline = false) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: CloudException.PermissionDenied) {
            state.update { it.copy(isLoading = false, gone = true) }
        } catch (e: Exception) {
            state.update { it.copy(isLoading = false, offline = true) }
        }
    }

    /** İşlemi yapar, ardından içeriği sunucudan tazeler. Hata olursa "çevrimdışı" uyarısı gösterilir. */
    private fun act(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update { it.copy(offline = true) }
            }
            reload(force = true)
        }
    }

    /** true = "ben de varım", false = "bana göre değil", null = oyu geri al. Ekranda hemen yansır. */
    fun vote(item: SharedItem, wantIt: Boolean?) {
        val uid = state.value.myUid
        state.update { s -> s.copy(items = s.items.map { if (it.id == item.id) it.withVote(uid, wantIt) else it }) }
        act { repository.setVote(shelfId, item.id, wantIt) }
    }

    fun add(result: MediaSearchResult) = act { repository.addItem(shelfId, result, state.value.myName) }

    fun remove(item: SharedItem) = act { repository.removeItem(shelfId, item, state.value.myName) }

    /** Rafta "bitirdim" olarak işaretler; FIN. mührü kişisel kütüphaneme de düşer. */
    fun complete(item: SharedItem) = act {
        repository.markCompleted(shelfId, item, state.value.myName)
        val localId = mediaRepository.addFromSearch(item.toSearchResult(), MediaStatus.COMPLETED)
        if (mediaRepository.observeItem(localId).first()?.status != MediaStatus.COMPLETED) {
            mediaRepository.setStatus(localId, MediaStatus.COMPLETED)
        }
    }

    fun showInvite() {
        inviteToken?.let { token ->
            state.update { it.copy(invite = InviteState.Ready(token)) }
            return
        }
        state.update { it.copy(invite = InviteState.Loading) }
        viewModelScope.launch {
            val token = runCatching { repository.createInvite(shelfId) }.getOrNull()
            inviteToken = token
            state.update { it.copy(invite = token?.let(InviteState::Ready) ?: InviteState.Failed) }
        }
    }

    fun hideInvite() = state.update { it.copy(invite = InviteState.Hidden) }

    fun onAddQueryChange(query: String) {
        addQuery.value = query
        state.update { it.copy(addQuery = query) }
    }

    fun leave() {
        viewModelScope.launch {
            runCatching { repository.leave(shelfId, state.value.myName) }
            closed.send(Unit)
        }
    }

    fun deleteShelf() {
        viewModelScope.launch {
            runCatching { repository.deleteShelf(shelfId) }
            closed.send(Unit)
        }
    }

    private companion object {
        const val POLL_INTERVAL_MS = 8_000L
        const val ADD_DEBOUNCE_MS = 350L
    }
}

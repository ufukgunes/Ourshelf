package com.ourshelf.app.ui.together

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ourshelf.app.core.DeepLinks
import com.ourshelf.app.data.cloud.CloudException
import com.ourshelf.app.data.cloud.SharedShelf
import com.ourshelf.app.data.cloud.SharedShelfRepository
import com.ourshelf.app.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TogetherDialog {
    data object Create : TogetherDialog
    data class Join(val prefill: String) : TogetherDialog
}

enum class TogetherError { NETWORK, INVALID_INVITE, NEEDS_PLUS }

data class TogetherUiState(
    /** Firebase yapılandırılmamışsa bölüm hiç gösterilmez. */
    val available: Boolean = false,
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    val shelves: List<SharedShelf> = emptyList(),
    val displayName: String = "",
    val dialog: TogetherDialog? = null,
    val busy: Boolean = false,
    val error: TogetherError? = null,
)

/**
 * "Bizim raflar": paylaşılan rafların listesi, raf kurma ve davetle katılma.
 * Kullanıcı paylaşımı hiç kullanmadıysa ağ isteği yapılmaz ve hesap açılmaz.
 */
class TogetherViewModel(
    private val repository: SharedShelfRepository,
    private val preferences: UserPreferencesRepository,
) : ViewModel() {

    private val state = MutableStateFlow(TogetherUiState(available = repository.isAvailable))
    val uiState: StateFlow<TogetherUiState> = state.asStateFlow()

    private val opened = Channel<String>(Channel.BUFFERED)

    /** Kurulan ya da katılınan rafın kimliği; arayüz o rafı açar. */
    val openedShelf: Flow<String> = opened.receiveAsFlow()

    init {
        viewModelScope.launch {
            preferences.preferences.collect { p -> state.update { it.copy(displayName = p.displayName) } }
        }
        // Davet bağlantısıyla açıldıysa katılma penceresini kodla birlikte göster.
        viewModelScope.launch {
            DeepLinks.pendingInvite.filterNotNull().collect { token ->
                if (repository.isAvailable) state.update { it.copy(dialog = TogetherDialog.Join(token), error = null) }
                DeepLinks.consume()
            }
        }
    }

    fun refresh() {
        if (!repository.isAvailable) return
        viewModelScope.launch {
            try {
                if (!repository.hasAccount()) {
                    state.update { it.copy(shelves = emptyList(), isLoading = false, loadFailed = false) }
                    return@launch
                }
                state.update { it.copy(isLoading = it.shelves.isEmpty()) }
                val shelves = repository.myShelves()
                state.update { it.copy(shelves = shelves, isLoading = false, loadFailed = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update { it.copy(isLoading = false, loadFailed = true) }
            }
        }
    }

    fun openCreate() = state.update { it.copy(dialog = TogetherDialog.Create, error = null) }

    fun openJoin(prefill: String = "") = state.update { it.copy(dialog = TogetherDialog.Join(prefill), error = null) }

    fun dismissDialog() = state.update { if (it.busy) it else it.copy(dialog = null, error = null) }

    fun create(name: String, emoji: String, myName: String) = submit(myName) {
        repository.createShelf(name, emoji, myName.trim())
    }

    fun join(codeOrLink: String, myName: String) {
        val token = SharedShelfRepository.parseInviteToken(codeOrLink)
        if (token == null) {
            state.update { it.copy(error = TogetherError.INVALID_INVITE) }
            return
        }
        submit(myName) { repository.join(token, myName.trim()) }
    }

    /** Adı kaydeder, işlemi yapar ve başarılıysa rafı açtırır. */
    private fun submit(myName: String, action: suspend () -> String) {
        if (state.value.busy || myName.isBlank()) return
        state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                preferences.setDisplayName(myName)
                repository.saveProfileName(myName)
                val shelfId = action()
                state.update { it.copy(busy = false, dialog = null) }
                opened.send(shelfId)
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val creating = state.value.dialog is TogetherDialog.Create
                val error = when (e) {
                    is CloudException.NotFound -> TogetherError.INVALID_INVITE
                    is CloudException.PermissionDenied ->
                        if (creating) TogetherError.NEEDS_PLUS else TogetherError.INVALID_INVITE
                    else -> TogetherError.NETWORK
                }
                state.update { it.copy(busy = false, error = error) }
            }
        }
    }
}

package com.ourshelf.app.ui.together

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.ourshelf.app.core.model.MediaType
import com.ourshelf.app.data.cloud.SharedShelfRepository
import com.ourshelf.app.data.remote.tmdb.TmdbProvider
import com.ourshelf.app.data.repository.MediaProviderRegistry
import com.ourshelf.app.ui.navigation.MatchRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MatchUiState(
    val isLoading: Boolean = true,
    val failed: Boolean = false,
    val shelfName: String = "",
    /** İlk eleman en üstteki karttır. */
    val deck: List<MatchCard> = emptyList(),
    /** Az önce eşleşen eserin adı; doluyken kutlama gösterilir. */
    val matchedTitle: String? = null,
    val matchCount: Int = 0,
    val swipedCount: Int = 0,
)

/**
 * Eşleşme modu: kartları sağa ("varım") ya da sola ("pas") kaydırırsın.
 * - Raftaki bir eserde oyum kaydedilir; benimle birlikte herkes istemiş olduysa "Eşleşme!" olur.
 * - Keşif önerisini sağa kaydırırsam eser rafa eklenir (oyumla birlikte) ve diğerlerinin destesine düşer.
 */
class MatchViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: SharedShelfRepository,
    private val registry: MediaProviderRegistry,
) : ViewModel() {

    private val shelfId: String = savedStateHandle.toRoute<MatchRoute>().shelfId

    private val state = MutableStateFlow(MatchUiState())
    val uiState: StateFlow<MatchUiState> = state.asStateFlow()

    private var myUid = ""
    private var myName = ""
    private var memberUids: List<String> = emptyList()

    init {
        load()
    }

    fun load() {
        state.update { it.copy(isLoading = true, failed = false) }
        viewModelScope.launch {
            try {
                myUid = repository.myUid()
                val shelf = repository.shelf(shelfId) ?: error("shelf not found")
                memberUids = shelf.members.map { it.uid }
                myName = shelf.members.firstOrNull { it.uid == myUid }?.name.orEmpty()
                val items = repository.items(shelfId)
                // Keşif önerileri isteğe bağlıdır; alınamazsa yalnızca raftaki eserler oylanır.
                val discovery = (registry.providerFor(MediaType.MOVIE) as? TmdbProvider)
                    ?.trending()?.getOrNull().orEmpty()
                state.update {
                    it.copy(isLoading = false, shelfName = shelf.name, deck = buildMatchDeck(items, myUid, discovery))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update { it.copy(isLoading = false, failed = true) }
            }
        }
    }

    fun swipe(card: MatchCard, like: Boolean) {
        val item = card.shelfItem
        val matched = like && item != null && item.withVote(myUid, true).isMatch(memberUids)
        state.update { s ->
            s.copy(
                deck = s.deck.filterNot { it.key == card.key },
                swipedCount = s.swipedCount + 1,
                matchedTitle = if (matched) card.result.title else s.matchedTitle,
                matchCount = s.matchCount + if (matched) 1 else 0,
            )
        }
        viewModelScope.launch {
            runCatching {
                when {
                    item != null -> repository.setVote(shelfId, item.id, like)
                    like -> repository.addItem(shelfId, card.result, myName)
                }
            }
        }
    }

    fun dismissMatch() = state.update { it.copy(matchedTitle = null) }
}

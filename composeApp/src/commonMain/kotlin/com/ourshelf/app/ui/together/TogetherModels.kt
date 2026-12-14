package com.ourshelf.app.ui.together

import com.ourshelf.app.core.model.MediaItem
import com.ourshelf.app.core.model.MediaMetadata
import com.ourshelf.app.core.model.MediaSearchResult
import com.ourshelf.app.core.model.MediaStatus
import com.ourshelf.app.data.cloud.SharedItem
import kotlin.time.Instant

/** Eşleşme: rafta en az iki kişi var ve herkes "ben de varım" demiş. */
fun SharedItem.isMatch(memberUids: Collection<String>): Boolean =
    memberUids.size >= 2 && votes.containsAll(memberUids)

/** Bu üye eser hakkında kararını vermiş mi (istiyor, pas geçti ya da zaten bitirdi)? */
fun SharedItem.isDecidedBy(uid: String): Boolean = uid in votes || uid in passes || uid in completedBy

/** Oyun yerelde hemen yansıtılması için: true = varım, false = pas, null = oyu geri al. */
fun SharedItem.withVote(uid: String, wantIt: Boolean?): SharedItem = copy(
    votes = if (wantIt == true) votes + uid else votes - uid,
    passes = if (wantIt == false) passes + uid else passes - uid,
)

data class ShelfSections(
    /** Herkesin istediği, benim henüz bitirmediğim eserler. */
    val matches: List<SharedItem>,
    /** Oylaması süren eserler; benim kararımı bekleyenler önce. */
    val open: List<SharedItem>,
    /** Benim bitirdiklerim. */
    val done: List<SharedItem>,
)

fun sectionsFor(items: List<SharedItem>, memberUids: List<String>, myUid: String): ShelfSections {
    val (done, active) = items.partition { myUid in it.completedBy }
    val (matches, open) = active.partition { it.isMatch(memberUids) }
    return ShelfSections(
        matches = matches,
        open = open.sortedBy { it.isDecidedBy(myUid) },
        done = done,
    )
}

/**
 * Ortak karar çarkının havuzu: yalnızca herkesin istediği ve benim bitirmediğim eserler.
 * Rafta henüz tek kişi varsa kendi istediklerim kullanılır (çark tek başına da denenebilsin).
 */
fun roulettePool(items: List<SharedItem>, memberUids: List<String>, myUid: String): List<SharedItem> =
    items.filter { item ->
        myUid !in item.completedBy &&
            if (memberUids.size >= 2) item.isMatch(memberUids) else myUid in item.votes
    }

/** Eşleşme modundaki bir kart: raftaki bir eser ([shelfItem] dolu) ya da keşif önerisi. */
data class MatchCard(
    val key: String,
    val result: MediaSearchResult,
    val shelfItem: SharedItem?,
)

/**
 * Deste: önce rafta olup henüz karar vermediğim eserler (eskiden yeniye), ardından rafta olmayan keşif önerileri.
 */
fun buildMatchDeck(
    items: List<SharedItem>,
    myUid: String,
    discovery: List<MediaSearchResult>,
    discoveryLimit: Int = 20,
): List<MatchCard> {
    val onShelf = items.mapTo(HashSet()) { it.externalId }
    val undecided = items
        .filter { !it.isDecidedBy(myUid) }
        .sortedBy { it.addedAt }
        .map { MatchCard("shelf:${it.id}", it.toSearchResult(), it) }
    val fresh = discovery
        .filter { it.externalId !in onShelf }
        .distinctBy { it.externalId }
        .take(discoveryLimit)
        .map { MatchCard("discover:${it.externalId}", it, null) }
    return undecided + fresh
}

fun MediaItem.toSearchResult() = MediaSearchResult(
    externalId = externalId,
    mediaType = mediaType,
    title = title,
    subtitle = subtitle,
    posterUrl = posterUrl,
    backdropUrl = backdropUrl,
    releaseYear = releaseYear,
    lengthValue = lengthValue,
    genres = genres,
    overview = overview,
    metadata = metadata,
)

/** Paylaşılan eseri, kişisel kütüphane bileşenlerinin (çark, poster) gösterebileceği biçime çevirir. */
fun SharedItem.toDisplayItem(): MediaItem {
    val at = addedAt ?: Instant.fromEpochMilliseconds(0)
    return MediaItem(
        id = "shared:$id",
        externalId = externalId,
        mediaType = mediaType,
        title = title,
        subtitle = subtitle,
        posterUrl = posterUrl,
        localPosterFile = null,
        backdropUrl = null,
        dominantColor = null,
        accentColor = null,
        releaseYear = releaseYear,
        lengthValue = lengthValue,
        genres = emptyList(),
        overview = null,
        metadata = MediaMetadata(),
        status = MediaStatus.BACKLOG,
        progressValue = null,
        userRating = null,
        userNote = null,
        isPinned = false,
        addedAt = at,
        startedAt = null,
        completedAt = null,
        updatedAt = at,
    )
}

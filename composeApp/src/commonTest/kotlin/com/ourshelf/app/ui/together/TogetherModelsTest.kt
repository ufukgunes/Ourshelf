package com.ourshelf.app.ui.together

import com.ourshelf.app.core.DeepLinks
import com.ourshelf.app.core.model.MediaSearchResult
import com.ourshelf.app.core.model.MediaType
import com.ourshelf.app.data.cloud.SharedItem
import com.ourshelf.app.data.cloud.SharedShelfRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class TogetherModelsTest {

    private fun item(
        id: String,
        votes: Set<String> = emptySet(),
        passes: Set<String> = emptySet(),
        completedBy: Set<String> = emptySet(),
        addedAtSeconds: Long = 0,
    ) = SharedItem(
        id = id, externalId = "ext:$id", mediaType = MediaType.MOVIE, title = id, subtitle = null, posterUrl = null,
        lengthValue = null, releaseYear = null, addedBy = "a", addedByName = "A", votes = votes, passes = passes,
        completedBy = completedBy.associateWith { null }, addedAt = Instant.fromEpochSeconds(addedAtSeconds),
    )

    private val couple = listOf("a", "b")

    @Test
    fun matchNeedsEveryMemberAndAtLeastTwoPeople() {
        assertTrue(item("x", votes = setOf("a", "b")).isMatch(couple))
        assertFalse(item("x", votes = setOf("a")).isMatch(couple))
        assertFalse(item("x", votes = setOf("a", "b")).isMatch(listOf("a", "b", "c")))
        // Tek kişilik rafta "eşleşme" olmaz.
        assertFalse(item("x", votes = setOf("a")).isMatch(listOf("a")))
    }

    @Test
    fun withVoteMovesBetweenInPassAndUndecided() {
        val base = item("x", votes = setOf("b"))
        assertEquals(setOf("b", "a"), base.withVote("a", true).votes)
        val passed = base.withVote("a", true).withVote("a", false)
        assertEquals(setOf("b"), passed.votes)
        assertEquals(setOf("a"), passed.passes)
        val cleared = passed.withVote("a", null)
        assertFalse(cleared.isDecidedBy("a"))
    }

    @Test
    fun sectionsSplitMatchesOpenAndDone() {
        val items = listOf(
            item("match", votes = setOf("a", "b")),
            item("iVoted", votes = setOf("a")),
            item("waitingForMe", votes = setOf("b")),
            item("finished", votes = setOf("a", "b"), completedBy = setOf("a")),
        )
        val sections = sectionsFor(items, couple, myUid = "a")

        assertEquals(listOf("match"), sections.matches.map { it.id })
        // Kararımı bekleyen eser önce gelir.
        assertEquals(listOf("waitingForMe", "iVoted"), sections.open.map { it.id })
        assertEquals(listOf("finished"), sections.done.map { it.id })
    }

    @Test
    fun roulettePoolIsEveryonesPicksExceptWhatIFinished() {
        val items = listOf(
            item("match", votes = setOf("a", "b")),
            item("mineOnly", votes = setOf("a")),
            item("matchButDone", votes = setOf("a", "b"), completedBy = setOf("a")),
        )
        assertEquals(listOf("match"), roulettePool(items, couple, "a").map { it.id })
        // Henüz kimse katılmadıysa kendi istediklerimle çevrilebilir.
        assertEquals(listOf("match", "mineOnly"), roulettePool(items, listOf("a"), "a").map { it.id })
    }

    @Test
    fun deckPutsUndecidedShelfItemsFirstThenUnseenDiscovery() {
        val items = listOf(
            item("newer", votes = setOf("b"), addedAtSeconds = 200),
            item("older", votes = setOf("b"), addedAtSeconds = 100),
            item("alreadyIn", votes = setOf("a")),
            item("passed", passes = setOf("a")),
        )
        val discovery = listOf(
            MediaSearchResult("ext:older", MediaType.MOVIE, "On shelf already"),
            MediaSearchResult("tmdb:movie:1", MediaType.MOVIE, "Fresh"),
            MediaSearchResult("tmdb:movie:1", MediaType.MOVIE, "Fresh duplicate"),
        )
        val deck = buildMatchDeck(items, myUid = "a", discovery = discovery)

        assertEquals(listOf("shelf:older", "shelf:newer", "discover:tmdb:movie:1"), deck.map { it.key })
        assertNull(deck.last().shelfItem)
    }

    @Test
    fun inviteLinksAndCodesAreParsed() {
        val token = "AbCdEfGhJkLmNpQrStUvWx23"
        assertEquals(token, DeepLinks.parseInvite("ourshelf://j/$token"))
        assertEquals(token, DeepLinks.parseInvite("https://ourshelf-dd7b8.web.app/j/$token?x=1"))
        assertNull(DeepLinks.parseInvite("https://example.com/other/$token"))

        assertEquals(token, SharedShelfRepository.parseInviteToken("  $token "))
        assertEquals(token, SharedShelfRepository.parseInviteToken("Ourshelf’te rafıma katıl: https://ourshelf-dd7b8.web.app/j/$token\nKod: $token"))
        assertNull(SharedShelfRepository.parseInviteToken("merhaba"))
    }
}

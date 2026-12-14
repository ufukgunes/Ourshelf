package com.ourshelf.app.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ourshelf.app.core.model.MediaCollection
import com.ourshelf.app.core.model.MediaItem
import com.ourshelf.app.core.model.MediaMetadata
import com.ourshelf.app.core.model.MediaStatus
import com.ourshelf.app.core.model.MediaType
import com.ourshelf.app.core.model.Shelf
import com.ourshelf.app.ui.detail.DetailActions
import com.ourshelf.app.ui.detail.DetailScreen
import com.ourshelf.app.ui.detail.DetailUiState
import com.ourshelf.app.ui.lounge.LoungeScreen
import com.ourshelf.app.ui.lounge.LoungeUiState
import com.ourshelf.app.ui.onboarding.OnboardingScreen
import com.ourshelf.app.core.model.MediaSearchResult
import com.ourshelf.app.data.cloud.SharedItem
import com.ourshelf.app.data.cloud.SharedMember
import com.ourshelf.app.data.cloud.SharedShelf
import com.ourshelf.app.ui.theme.OurshelfTheme
import com.ourshelf.app.ui.together.MatchCard
import com.ourshelf.app.ui.together.MatchScreen
import com.ourshelf.app.ui.together.MatchUiState
import com.ourshelf.app.ui.together.SharedShelfActions
import com.ourshelf.app.ui.together.SharedShelfScreen
import com.ourshelf.app.ui.together.SharedShelfUiState
import com.ourshelf.app.ui.together.TogetherSection
import com.ourshelf.app.ui.together.TogetherUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import android.content.ContentProvider
import org.junit.Before
import org.robolectric.Robolectric
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.time.Instant

/**
 * Ekranları Robolectric üzerinde gerçekten render eder ve temel etkileşimleri dener.
 * Amaç cihaz olmadan çalışma zamanı çökmelerini ve bağlantı hatalarını yakalamak.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-w411dp-h891dp")
class ScreenSmokeTest {

    @get:Rule
    val compose = createComposeRule()

    /**
     * Compose Multiplatform kaynakları Android Context'ini, uygulama açılışında manifest'ten başlatılan bir
     * ContentProvider ile alır. Robolectric bunu kendiliğinden başlatmadığı için testte elle oluşturulur.
     */
    @Before
    fun initComposeResources() {
        @Suppress("UNCHECKED_CAST")
        val provider = Class.forName("org.jetbrains.compose.resources.AndroidContextProvider") as Class<ContentProvider>
        Robolectric.buildContentProvider(provider).create()
    }

    private fun item(
        id: String,
        title: String,
        status: MediaStatus = MediaStatus.BACKLOG,
        type: MediaType = MediaType.MOVIE,
    ) = MediaItem(
        id = id, externalId = "mock:$id", mediaType = type, title = title, subtitle = "Someone • 2020",
        posterUrl = null, localPosterFile = null, backdropUrl = null, dominantColor = null, accentColor = null,
        releaseYear = 2020, lengthValue = 120, genres = listOf("Drama"), overview = "An overview.",
        metadata = MediaMetadata(platforms = listOf("PC")), status = status, progressValue = 30, userRating = 3.5f,
        userNote = "Nice", isPinned = false, addedAt = Instant.fromEpochMilliseconds(0), startedAt = null, completedAt = null,
        updatedAt = Instant.fromEpochMilliseconds(0),
    )

    private fun actions(
        onComplete: () -> Unit = {},
        onStatus: (MediaStatus) -> Unit = {},
    ) = DetailActions(
        onStatusChange = onStatus, onRatingChange = {}, onProgressChange = {}, onNoteChange = {},
        onPinnedChange = {}, onToggleCollection = { _, _ -> }, onComplete = onComplete, onFinisherClosed = {},
        onDelete = {},
    )

    @Test
    fun detail_renders_and_hold_to_complete_has_accessible_one_tap_action() {
        var completed = 0
        compose.setContent {
            OurshelfTheme {
                DetailScreen(
                    state = DetailUiState.Ready(item("1", "Arrival", MediaStatus.IN_PROGRESS), emptyList(), emptySet()),
                    sharedKey = "test",
                    onBack = {},
                    actions = actions(onComplete = { completed++ }),
                )
            }
        }
        // Başlık hem posterin yedek kapağında hem sayfa başlığında görünür.
        assertEquals(2, compose.onAllNodesWithText("Arrival").fetchSemanticsNodes().size)
        compose.onNodeWithText("30 / 120").assertExists()

        // TalkBack'in çift dokunuşu = semantik OnClick; basılı tutmadan tamamlar.
        val holdButton = SemanticsMatcher("OnClick label = hold") {
            it.config.getOrNull(SemanticsActions.OnClick)?.label == "Hold to mark as done"
        }
        compose.onNode(holdButton).performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(1, completed) }
    }

    @Test
    fun completed_detail_shows_stamp_and_hides_hold_button() {
        compose.setContent {
            OurshelfTheme {
                DetailScreen(
                    state = DetailUiState.Ready(item("1", "Coco", MediaStatus.COMPLETED), emptyList(), emptySet()),
                    sharedKey = "test",
                    onBack = {},
                    actions = actions(),
                )
            }
        }
        compose.onNodeWithText("FIN.").assertExists()
        compose.onNodeWithText("Hold to mark as done").assertDoesNotExist()
    }

    @Test
    fun status_chip_changes_status() {
        val statuses = mutableListOf<MediaStatus>()
        compose.setContent {
            OurshelfTheme {
                DetailScreen(
                    state = DetailUiState.Ready(item("1", "Dune", type = MediaType.BOOK), emptyList(), emptySet()),
                    sharedKey = "test",
                    onBack = {},
                    actions = actions(onStatus = { statuses += it }),
                )
            }
        }
        compose.onNodeWithText("Abandoned").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf(MediaStatus.ABANDONED), statuses) }
    }

    @Test
    fun lounge_renders_sections_shelves_and_opens_shelf() {
        val opened = mutableListOf<String>()
        val shelf = Shelf(MediaCollection("c1", "Rainy weekend", "🌧️", null, 0), listOf(item("2", "Amélie")))
        compose.setContent {
            OurshelfTheme {
                LoungeScreen(
                    state = LoungeUiState(
                        isLoading = false,
                        currentlyUnwinding = listOf(item("1", "Hades", MediaStatus.IN_PROGRESS, MediaType.GAME)),
                        upNext = listOf(item("3", "Arrival")),
                        shelves = listOf(shelf),
                    ),
                    onOpenItem = { _, _ -> },
                    onOpenSearch = {},
                    onOpenShelf = { opened += it },
                    onManageShelves = {},
                    onOpenSettings = {},
                    onCreateShelf = { _, _ -> },
                )
            }
        }
        compose.onNodeWithText("Currently Unwinding").assertIsDisplayed()
        compose.onNodeWithText("Hades").assertExists()
        compose.onNodeWithText("🌧️  Rainy weekend").performClick()
        compose.runOnIdle { assertEquals(listOf("c1"), opened) }
        compose.onNodeWithContentDescription("Amélie").assertExists()
    }

    // ---- Paylaşılan raflar ----------------------------------------------------------------------

    private fun sharedItem(id: String, title: String, votes: Set<String>, done: Set<String> = emptySet()) = SharedItem(
        id = id, externalId = "ext:$id", mediaType = MediaType.MOVIE, title = title, subtitle = null, posterUrl = null,
        lengthValue = 120, releaseYear = 2020, addedBy = "bob", addedByName = "Bob", votes = votes,
        completedBy = done.associateWith { null }, addedAt = Instant.fromEpochMilliseconds(0),
    )

    private val couple = SharedShelf(
        id = "s1", name = "Movie night", emoji = "🍿", ownerUid = "me",
        members = listOf(SharedMember("me", "Ufuk"), SharedMember("bob", "Bob")), updatedAt = null,
    )

    @Test
    fun shared_shelf_groups_items_and_votes() {
        val votes = mutableListOf<Pair<String, Boolean?>>()
        var matchOpened = false
        compose.setContent {
            OurshelfTheme {
                SharedShelfScreen(
                    state = SharedShelfUiState(
                        isLoading = false,
                        shelf = couple,
                        myUid = "me",
                        items = listOf(
                            sharedItem("a", "Arrival", votes = setOf("me", "bob")),
                            sharedItem("b", "Coco", votes = setOf("bob")),
                            sharedItem("c", "Hades", votes = setOf("me", "bob"), done = setOf("me")),
                        ),
                    ),
                    actions = SharedShelfActions(
                        onVote = { item, v -> votes += item.id to v },
                        onMatch = { matchOpened = true },
                    ),
                )
            }
        }
        compose.onNodeWithText("🍿  Movie night").assertIsDisplayed()
        compose.onNodeWithText("Ufuk (you)").assertExists()
        compose.onNodeWithText("Everyone’s in").assertExists()
        compose.onNodeWithText("Up for a vote").assertExists()
        compose.onNodeWithText("Finished").assertExists()

        // Coco'yu yalnızca Bob istiyor: "1/2" çipine dokunmak benim oyumu ekler.
        compose.onNodeWithText("1/2 in").performClick()
        // Arrival'da ben de varım: çipe dokunmak oyu geri alır.
        compose.onNodeWithText("2/2 in").performClick()
        compose.runOnIdle { assertEquals(listOf("b" to true, "a" to null), votes) }

        // Karar vermediğim bir eser var: düğme sayıyı gösterir ve eşleşme modunu açar.
        compose.onNodeWithText("1 to vote").performClick()
        compose.runOnIdle { assertTrue(matchOpened) }
    }

    @Test
    fun match_mode_buttons_swipe_the_top_card_and_show_celebration() {
        val swipes = mutableListOf<Pair<String, Boolean>>()
        val card = MatchCard("shelf:b", MediaSearchResult("ext:b", MediaType.MOVIE, "Coco"), sharedItem("b", "Coco", setOf("bob")))
        compose.setContent {
            OurshelfTheme {
                MatchScreen(
                    state = MatchUiState(isLoading = false, shelfName = "Movie night", deck = listOf(card)),
                    onBack = {},
                    onSwipe = { c, like -> swipes += c.key to like },
                    onDismissMatch = {},
                    onRetry = {},
                )
            }
        }
        compose.onNodeWithText("Bob added this").assertIsDisplayed()
        compose.onNodeWithText("I’m in").performClick()
        compose.waitUntil(3_000) { swipes.isNotEmpty() }
        assertEquals(listOf("shelf:b" to true), swipes)
    }

    @Test
    fun match_mode_shows_summary_when_deck_is_empty() {
        compose.setContent {
            OurshelfTheme {
                MatchScreen(
                    state = MatchUiState(isLoading = false, deck = emptyList(), matchCount = 2, matchedTitle = null),
                    onBack = {}, onSwipe = { _, _ -> }, onDismissMatch = {}, onRetry = {},
                )
            }
        }
        compose.onNodeWithText("All caught up").assertIsDisplayed()
        compose.onNodeWithText("Matches this round: 2").assertIsDisplayed()
    }

    @Test
    fun together_section_shows_intro_then_shelves() {
        val opened = mutableListOf<String>()
        var createClicks = 0
        val state = androidx.compose.runtime.mutableStateOf(TogetherUiState(available = true))
        compose.setContent {
            OurshelfTheme {
                TogetherSection(
                    state = state.value,
                    onOpenShelf = { opened += it },
                    onCreate = { createClicks++ },
                    onJoin = {},
                    onRetry = {},
                )
            }
        }
        compose.onNodeWithText("Free during early access.").assertIsDisplayed()
        compose.onNodeWithText("New shared shelf").performClick()
        compose.runOnIdle { assertEquals(1, createClicks) }

        state.value = TogetherUiState(available = true, shelves = listOf(couple))
        compose.onNodeWithText("Movie night").performClick()
        compose.runOnIdle { assertEquals(listOf("s1"), opened) }
        compose.onNodeWithText("2 members · Ufuk, Bob").assertExists()
    }

    @Test
    @Config(qualifiers = "en-w320dp-h470dp")
    fun onboarding_text_fits_on_small_screens() {
        compose.setContent {
            OurshelfTheme { OnboardingScreen(onFinish = {}) } }
        compose.onNodeWithText("All your downtime, on one shelf").assertIsDisplayed()
        compose.onNodeWithText("Next").assertIsDisplayed()
    }

    @Test
    fun onboarding_can_be_completed() {
        var finished = false
        compose.setContent {
            OurshelfTheme { OnboardingScreen(onFinish = { finished = true }) } }
        compose.onNodeWithText("All your downtime, on one shelf").assertIsDisplayed()
        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("Let’s unwind").performClick()
        compose.runOnIdle { assertTrue(finished) }
    }
}

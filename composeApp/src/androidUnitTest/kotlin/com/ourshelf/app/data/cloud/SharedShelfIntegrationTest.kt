package com.ourshelf.app.data.cloud

import com.ourshelf.app.core.model.MediaSearchResult
import com.ourshelf.app.core.model.MediaType
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/**
 * Gerçek güvenlik kurallarıyla, Firebase Emulator'a karşı uçtan uca testler.
 * Emulator çalışmıyorsa atlanır. Çalıştırmak için (firebase/ klasöründe):
 *   npx firebase emulators:exec --only firestore,auth --project demo-ourshelf \
 *     "cd .. && ./gradlew :composeApp:testDebugUnitTest --tests *SharedShelfIntegrationTest*"
 */
class SharedShelfIntegrationTest {

    private val config = CloudConfig.emulator()
    private val http = HttpClient(OkHttp) { expectSuccess = false }

    private fun repo(): Pair<SharedShelfRepository, AuthClient> {
        val auth = AuthClient(http, config, InMemorySessionStore())
        return SharedShelfRepository(config, auth, FirestoreClient(http, config, auth)) to auth
    }

    @Before
    fun requireEmulator() {
        assumeTrue("Firestore emulator not running", System.getenv("FIRESTORE_EMULATOR_HOST") != null)
    }

    /** Emulator'da "owner" token'ı kuralları atlar: abonelik sunucu tarafından yazılmış gibi işaretlenir. */
    private suspend fun grantPlus(uid: String) {
        http.patch("${config.firestoreBase}/v1/${config.documentsRoot}/users/$uid?updateMask.fieldPaths=plus") {
            header("Authorization", "Bearer owner")
            contentType(ContentType.Application.Json)
            setBody("""{"fields":{"plus":{"booleanValue":true}}}""")
        }
    }

    private val dune = MediaSearchResult(
        externalId = "tmdb:movie:693134", mediaType = MediaType.MOVIE, title = "Dune: Part Two",
        subtitle = "Denis Villeneuve • 2024", lengthValue = 166, releaseYear = 2024,
    )

    @Test
    fun fullSharedShelfFlow() = runBlocking {
        val (alice, aliceAuth) = repo()
        val (bob, bobAuth) = repo()

        alice.saveProfileName("Alice")
        bob.saveProfileName("Bob")
        assertEquals("Alice", alice.profileName())

        // Erken erişim: abonelik olmadan da raf kurulabilir (abonelik dönemi kural testlerinde doğrulanır).
        assertFalse(alice.isPlus())
        val shelfId = alice.createShelf("Film gecesi", "🍿", "Alice")
        grantPlus(aliceAuth.currentUid()!!)
        assertTrue(alice.isPlus())

        // Bob davetle ücretsiz katılır; ikinci kez katılmak hata vermez.
        val token = alice.createInvite(shelfId)
        assertEquals(shelfId, bob.join(token, "Bob"))
        assertEquals(shelfId, bob.join(token, "Bob"))
        assertEquals(listOf("Alice", "Bob"), bob.shelf(shelfId)!!.members.map { it.name })
        assertEquals(listOf(shelfId), bob.myShelves().map { it.id })

        // Bob eser ekler (otomatik oy), Alice de oy verir ve bitirir.
        bob.addItem(shelfId, dune, "Bob")
        bob.addItem(shelfId, dune, "Bob") // ikinci ekleme sessizce geçer
        val item = alice.items(shelfId).single()
        assertEquals(setOf(bobAuth.currentUid()), item.votes)
        alice.setVote(shelfId, item.id, true)
        alice.markCompleted(shelfId, item, "Alice")
        val updated = bob.items(shelfId).single()
        assertEquals(2, updated.votes.size)
        assertTrue(aliceAuth.currentUid() in updated.completedBy)

        // Bob "bana göre değil" der, sonra oyunu tamamen geri alır.
        bob.setVote(shelfId, item.id, false)
        val passed = alice.items(shelfId).single()
        assertEquals(setOf(aliceAuth.currentUid()), passed.votes)
        assertEquals(setOf(bobAuth.currentUid()), passed.passes)
        bob.setVote(shelfId, item.id, null)
        assertTrue(alice.items(shelfId).single().passes.isEmpty())

        // Aktivite akışı.
        val types = alice.activity(shelfId).map { it.type }.toSet()
        assertTrue(types.containsAll(setOf(ActivityType.CREATED, ActivityType.JOINED, ActivityType.ADDED, ActivityType.COMPLETED)))

        // Davet olmadan üçüncü kişi rafı göremez.
        val (eve, _) = repo()
        eve.saveProfileName("Eve")
        assertTrue(eve.myShelves().isEmpty())
        assertTrue(runCatching { eve.items(shelfId) }.exceptionOrNull() is CloudException.PermissionDenied)

        // Bob ayrılır; artık rafı göremez.
        bob.leave(shelfId, "Bob")
        assertTrue(bob.myShelves().isEmpty())
        assertFalse(bobAuth.currentUid() in alice.shelf(shelfId)!!.members.map { it.uid })
    }

    @Test
    fun deletingAccountRemovesOwnedShelvesAndLeavesOthers() = runBlocking {
        val (alice, aliceAuth) = repo()
        val (bob, bobAuth) = repo()
        alice.saveProfileName("Alice")
        bob.saveProfileName("Bob")

        val alicesShelf = alice.createShelf("Alice'in rafı", "📚", "Alice")
        val bobsShelf = bob.createShelf("Bob'un rafı", "🎮", "Bob")
        alice.addItem(alicesShelf, dune, "Alice")
        assertEquals(bobsShelf, alice.join(bob.createInvite(bobsShelf), "Alice"))
        assertEquals(2, alice.myShelves().size)
        val aliceUid = aliceAuth.currentUid()!!
        // Alice, Bob'un rafındaki bir esere oy verir ve bitirdiğini işaretler.
        bob.addItem(bobsShelf, dune, "Bob")
        val bobsItem = alice.items(bobsShelf).single()
        alice.setVote(bobsShelf, bobsItem.id, true)
        alice.markCompleted(bobsShelf, bobsItem, "Alice")
        assertTrue(aliceUid in bob.items(bobsShelf).single().completedBy)

        alice.deleteAccount()

        // Cihazdaki oturum temizlendi; Alice'in rafı gitti, Bob'un rafında artık yalnızca Bob var.
        assertNull(aliceAuth.currentUid())
        assertFalse(alice.hasAccount())
        val remaining = bob.shelf(bobsShelf)!!
        assertEquals(listOf(bobAuth.currentUid()), remaining.members.map { it.uid })
        assertFalse(aliceUid in remaining.members.map { it.uid })
        assertEquals(listOf(bobsShelf), bob.myShelves().map { it.id })
        // Başkasının rafında Alice'in oyu ve bitirme işareti de kalmaz.
        val scrubbed = bob.items(bobsShelf).single()
        assertEquals(setOf(bobAuth.currentUid()), scrubbed.votes)
        assertTrue(scrubbed.passes.isEmpty())
        assertTrue(scrubbed.completedBy.isEmpty())
    }

    @Test
    fun ownerCanDeleteShelfWithItsContent() = runBlocking {
        val (alice, _) = repo()
        alice.saveProfileName("Alice")
        val shelfId = alice.createShelf("Geçici", "🗑️", "Alice")
        alice.addItem(shelfId, dune, "Alice")

        alice.deleteShelf(shelfId)

        assertTrue(alice.myShelves().isEmpty())
    }

    @Test
    fun invalidInviteIsRejected() = runBlocking {
        val (bob, _) = repo()
        bob.saveProfileName("Bob")
        assertTrue(runCatching { bob.join("doesNotExist1234567890", "Bob") }.exceptionOrNull() is CloudException.NotFound)
    }
}

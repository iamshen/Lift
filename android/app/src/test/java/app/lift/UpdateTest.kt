package app.lift

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.net.URL

class UpdateTest {
    private val release = Release(4, "1.2.0", 3,
        "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", "test")

    @Test fun offerOnlyNewStableVersions() {
        assertTrue(release.shouldOffer(3, 2, false))
        assertFalse(release.shouldOffer(3, 4, false))
        assertTrue(release.shouldOffer(3, 4, true))
        assertFalse(release.shouldOffer(4, 0, true))
        assertFalse(release.shouldOffer(5, 0, true))
        assertThrows(IllegalArgumentException::class.java) { release.copy(name = "1.2.0-beta") }
        assertThrows(IllegalArgumentException::class.java) { release.copy(size = Long.MAX_VALUE) }
    }

    @Test fun dailyBoundary() {
        assertTrue(checkDue(1, 0))
        assertFalse(checkDue(86400000, 1))
        assertTrue(checkDue(86400001, 1))
        assertTrue(checkDue(1, 2))
    }

    @Test fun restrictRedirects() {
        assertTrue(trusted(URL(release.downloadUrl("https://github.com/iamshen/Lift/releases/"))))
        assertTrue(trusted(URL("https://release-assets.githubusercontent.com/test")))
        for (url in listOf("http://github.com", "https://github.com.example.org", "https://github.com:9999",
            "https://example.org@github.com")) assertFalse(trusted(URL(url)))
    }

    @Test fun fallbackAndCancellation() = runBlocking {
        val attempts = mutableListOf<String>()
        suspend fun read(primary: String?, fail: Boolean) = fromSources(primary, "github") {
            attempts.add(it)
            if (fail && it == primary) error("unavailable")
            it
        }
        assertEquals("cnb", read("cnb", false))
        assertEquals("github", read("cnb", true))
        assertEquals("github", read(null, false))
        assertEquals(listOf("cnb", "cnb", "github", "github"), attempts)
        assertThrows(java.util.concurrent.CancellationException::class.java) {
            runBlocking {
                fromSources("cnb", "github") {
                    assertEquals("cnb", it)
                    throw java.util.concurrent.CancellationException()
                }
            }
        }
        assertTrue(trusted(URL("https://asset.cnb.cool/test"), true))
        assertFalse(trusted(URL("https://asset.cnb.cool.example.org/test"), true))
        assertFalse(trusted(URL("https://github.com/"), true))
        val base = "https://cnb.cool/iamshen/Lift/-/releases/"
        assertEquals(base + "download/v1.2.0/Lift-v1.2.0.apk", release.downloadUrl(base))
    }

    @Test fun verifyBytes() {
        val file = File.createTempFile("lift", ".apk")
        try {
            fun copy(data: String) = runBlocking {
                copyVerified(data.byteInputStream(), file, release) { assertTrue(it in 1..100) }
            }
            copy("abc")
            assertEquals("abc", file.readText())
            for (data in listOf("ab", "abd", "abcd")) {
                assertThrows(IllegalArgumentException::class.java) { copy(data) }
            }
            runBlocking {
                fromSources("bad", "abc") { data ->
                    copyVerified(data.byteInputStream(), file, release) {}
                }
            }
            assertEquals("abc", file.readText())
        } finally {
            file.delete()
        }
    }
}

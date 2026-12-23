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
        assertTrue(trusted(URL(release.url)))
        assertTrue(trusted(URL("https://release-assets.githubusercontent.com/test")))
        for (url in listOf("http://github.com", "https://github.com.example.org", "https://github.com:9999",
            "https://example.org@github.com")) assertFalse(trusted(URL(url)))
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
        } finally {
            file.delete()
        }
    }
}

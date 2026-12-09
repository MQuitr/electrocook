package ru.mquitr.electrocookv2.data.network

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException

class ServerSecurityTest {
    @Test
    fun localHttpAndHttpsAreAllowed() {
        val cases = mapOf(
            " http://10.0.2.2:8080/ " to "http://10.0.2.2:8080",
            "http://192.168.1.15:8080" to "http://192.168.1.15:8080",
            "http://172.16.0.1" to "http://172.16.0.1",
            "http://172.31.255.254" to "http://172.31.255.254",
            "http://localhost:8080" to "http://127.0.0.1:8080",
            "http://[::1]:8080" to "http://[::1]:8080",
            "HTTPS://EXAMPLE.COM/" to "https://example.com"
        )
        cases.forEach { (input, expected) ->
            assertEquals(expected, ServerAddress.normalize(input))
        }
    }

    @Test
    fun malformedAndPublicHttpAddressesAreRejected() {
        listOf(
            "", "http://", "ftp://192.168.1.15", "http://example.com",
            "http://8.8.8.8", "http://172.15.0.1", "http://172.32.0.1",
            "http://192.169.1.1", "http://192.168.1.01", "http://192.168.1.256",
            "http://127.1", "http://2130706433", "http://localhost.evil.example",
            "http://192.168.1.15:0", "http://192.168.1.15:65536",
            "http://192.168.1.15:", "https://user:pass@example.com",
            "https://example.com/api", "https://example.com?x=1",
            "https://example.com#fragment", "http://192.168.1.15@evil.example",
            "http://192.168.1.15\\evil.example"
        ).forEach { input ->
            assertThrows(input, IllegalArgumentException::class.java) {
                ServerAddress.normalize(input)
            }
        }
    }

    @Test
    fun connectionDisablesRedirectsAndSetsTimeouts() {
        val connection = ServerHttp.open("http://10.0.2.2:8080", "/api/health", 5000, 5000, "application/json")
        try {
            assertEquals("http://10.0.2.2:8080/api/health", connection.url.toString())
            assertEquals(5000, connection.connectTimeout)
            assertEquals(5000, connection.readTimeout)
            assertFalse(connection.instanceFollowRedirects)
            assertFalse(connection.useCaches)
        } finally {
            connection.disconnect()
        }
    }

    @Test
    fun jsonLimitUsesActualBytes() {
        runBlocking {
            val bytes = "тест".toByteArray(Charsets.UTF_8)
            assertEquals("тест", ServerHttp.readLimited(ByteArrayInputStream(bytes), bytes.size))
        }
        assertThrows(IOException::class.java) {
            runBlocking {
                ServerHttp.readLimited(ByteArrayInputStream(ByteArray(8193)), 8192)
            }
        }
    }
}

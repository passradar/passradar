package io.github.passradar.data

import io.github.passradar.BuildConfig
import io.github.passradar.net.BadResponseException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assume.assumeFalse
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class PolitietApiTest {

    private fun language(tag: String) =
        PolitietApi.bookingUrl(Locale.forLanguageTag(tag)).removePrefix("https://www.politiet.no/tjenester/pass-og-id-kort/timebestilling")

    @Test
    fun `booking page opens in the app's language`() {
        assertEquals("?lang=nb", language("nb-NO"))
        assertEquals("?lang=nn", language("nn-NO"))
        assertEquals("?lang=en", language("en-GB"))
    }

    @Test
    fun `booking page is in bokmal for languages it doesn't have`() {
        assertEquals("?lang=nb", language("no"))
        assertEquals("?lang=nb", language("de-DE"))
    }

    @Test
    fun `nothing is fetched while free appointments are closed`() {
        assumeFalse(BuildConfig.APPOINTMENTS_OPEN)
        val api = PolitietApi()
        val calls: List<suspend () -> Any> = listOf(
            { api.services() },
            { api.offices("service") },
            { api.dates("office", "service", 10) },
            { api.times("office", LocalDate.of(2026, 12, 22), "service", 10) },
        )
        for (call in calls) {
            val error = assertThrows(BadResponseException::class.java) { runBlocking { call() } }
            assertEquals("The police's appointment data is closed", error.message)
        }
    }
}

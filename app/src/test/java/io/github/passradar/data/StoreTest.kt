package io.github.passradar.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What is left on the phone when someone updates from 1.2.1, which still had waiting times. */
class StoreTest {

    private class MemoryDataStore(initial: Preferences) : DataStore<Preferences> {
        private val state = MutableStateFlow(initial)
        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            transform(state.value).also { state.value = it }
    }

    /** Written by 1.2.1, shortened to one office. */
    private val from121 = MemoryDataStore(
        preferencesOf(
            stringPreferencesKey("settings") to
                """{"persons":2,"alertMode":"Within","alertWithinDays":28,"homeLat":59.91,"homeLon":10.75,"themeMode":"Dark"}""",
            stringPreferencesKey("watches") to
                """[{"officeId":"a1","officeName":"Florø politistasjon","knownDates":["2027-01-04"],"baselineDone":true,"emptyStreak":1,"lastChecked":1796754600000,"lastError":"HTTP 308","addedAt":1793298600000}]""",
            stringPreferencesKey("services") to
                """{"fetchedAt":1796754600000,"services":[{"id":"s1","nameNb":"Pass","nameEn":"Passport","duration":10,"additionalDuration":5}]}""",
            stringPreferencesKey("offices") to
                """{"serviceId":"s1","fetchedAt":1796754600000,"offices":[{"id":"a1","name":"Florø politistasjon"}]}""",
            stringPreferencesKey("availability") to
                """{"key":"s1:15","fullRefreshAt":1796754600000,"entries":{"a1":{"earliest":"2027-01-04","count":3,"fetchedAt":1796754600000}}}""",
        ),
    )
    private val store = Store(from121, Json { ignoreUnknownKeys = true })

    @Test
    fun `what the booking system sent is deleted`() = runBlocking {
        assertEquals(1, store.availability.first().entries.size)

        store.deleteFetched()

        assertEquals(setOf("settings", "watches"), from121.data.first().asMap().keys.map { it.name }.toSet())
        assertEquals(AvailabilityCache(), store.availability.first())
    }

    @Test
    fun `followed offices and settings are kept`() = runBlocking {
        val settings = store.settings.first()

        store.deleteFetched()

        assertEquals(listOf(Watch(officeId = "a1", officeName = "Florø politistasjon", addedAt = 1793298600000)), store.watches.first())
        assertEquals(settings, store.settings.first())
        assertEquals(ThemeMode.Dark, settings.themeMode)
    }

    @Test
    fun `deleting twice or with nothing stored is fine`() = runBlocking {
        store.deleteFetched()
        val after = from121.data.first()
        store.deleteFetched()
        assertEquals(after, from121.data.first())

        val empty = MemoryDataStore(preferencesOf())
        Store(empty, Json).deleteFetched()
        assertTrue(empty.data.first().asMap().isEmpty())
    }

    @Test
    fun `the stop notice is remembered`() = runBlocking {
        assertFalse(store.settings.first().stopNoticeShown)
        store.updateSettings { it.copy(stopNoticeShown = true) }
        assertTrue(store.settings.first().stopNoticeShown)
    }
}

package io.github.passradar.data

import io.github.passradar.BuildConfig
import io.github.passradar.net.BadResponseException
import io.github.passradar.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale

/**
 * The open API behind the police's old appointment booking page. These are the
 * same requests that page made when you picked a service, an office and a day.
 * Every call throws IOException on network or server trouble.
 *
 * The police closed it in December 2026: it only redirects now, and the API behind
 * the new page answers 401 without an ID-porten login. While
 * [BuildConfig.APPOINTMENTS_OPEN] is false, no call here reaches the network.
 */
class PolitietApi {

    suspend fun services(): List<ServiceType> =
        get("services;validate=true", QmaticParser::services)

    suspend fun offices(serviceId: String): List<Office> =
        get("branches/available;servicePublicId=$serviceId", QmaticParser::offices)

    suspend fun dates(officeId: String, serviceId: String, slotLength: Int): List<LocalDate> =
        get("branches/$officeId/dates;servicePublicId=$serviceId;customSlotLength=$slotLength", QmaticParser::dates)

    suspend fun times(officeId: String, date: LocalDate, serviceId: String, slotLength: Int): List<String> =
        get("branches/$officeId/dates/$date/times;servicePublicId=$serviceId;customSlotLength=$slotLength", QmaticParser::times)

    private suspend fun <T> get(path: String, parse: (String) -> T): T = withContext(Dispatchers.IO) {
        if (!BuildConfig.APPOINTMENTS_OPEN) throw BadResponseException("The police's appointment data is closed")
        val body = Http.getJson(BASE_URL + path)
        try {
            parse(body)
        } catch (e: IllegalArgumentException) {
            throw BadResponseException("Could not read response", e)
        }
    }

    companion object {
        private const val BASE_URL = "https://pass-og-id.politiet.no/qmaticwebbooking/rest/schedule/"
        const val BOOKING_URL = "https://www.politiet.no/tjenester/pass-og-id-kort/timebestilling"

        /** The booking page in the app's language. It can't be opened with an office or service chosen. */
        fun bookingUrl(locale: Locale): String {
            val language = if (locale.language in listOf("en", "nn")) locale.language else "nb"
            return "$BOOKING_URL?lang=$language"
        }
    }
}

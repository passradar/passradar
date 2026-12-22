package io.github.passradar.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.PendingIntentCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.os.ConfigurationCompat
import io.github.passradar.BuildConfig
import io.github.passradar.MainActivity
import io.github.passradar.R
import io.github.passradar.data.PolitietApi
import io.github.passradar.domain.NewSlots
import io.github.passradar.domain.WaitTime
import io.github.passradar.ui.Format
import io.github.passradar.ui.withAppLanguage
import java.time.LocalDate
import java.util.Locale

class Notifier(context: Context) {
    private val context = context.applicationContext
    private val manager = NotificationManagerCompat.from(this.context)

    fun createChannel() {
        val res = context.withAppLanguage().resources
        // Carry over what the user chose for the channel this one replaces: blocked, quieter, another sound.
        val old = manager.getNotificationChannelCompat(OLD_CHANNEL_NEW_SLOTS)
        val open = BuildConfig.APPOINTMENTS_OPEN
        // While free appointments are closed there are no alerts, so a new install gets no channel. After an
        // update it is kept for the one notice that they have stopped, under a name that doesn't promise any.
        if (!open && old == null && manager.getNotificationChannelCompat(CHANNEL_NEW_SLOTS) == null) return
        val channel = NotificationChannelCompat.Builder(CHANNEL_NEW_SLOTS, old?.importance ?: NotificationManagerCompat.IMPORTANCE_HIGH)
            .setName(res.getString(if (open) R.string.channel_slots_name else R.string.channel_notices_name))
            .setDescription(res.getString(if (open) R.string.channel_slots_description else R.string.channel_notices_description))
            .setVibrationEnabled(true)
            .apply { if (old != null) setSound(old.sound, old.audioAttributes) }
            .build()
        manager.createNotificationChannel(channel)
        if (old != null) manager.deleteNotificationChannel(OLD_CHANNEL_NEW_SLOTS)
    }

    fun canNotify(): Boolean {
        val permitted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return permitted && manager.areNotificationsEnabled()
    }

    /** One notification per office; several at once are bundled under a summary. */
    @SuppressLint("MissingPermission") // checked in canNotify()
    fun showNewSlots(found: List<Pair<NewSlots, List<String>>>, today: LocalDate) {
        if (found.isEmpty() || !canNotify()) return
        val res = context.withAppLanguage().resources
        val locale = localeOf(res)
        val grouped = found.size > 1 && Build.VERSION.SDK_INT >= 24

        for ((slots, times) in found.sortedBy { it.first.earliest }) {
            val wait = waitPhrase(res, WaitTime.days(today, slots.earliest))
            val lines = buildList {
                val date = Format.dayDate(slots.earliest, locale)
                add(if (times.isEmpty()) date else res.getString(R.string.notif_date_times, date, times.take(MAX_TIMES).joinToString(", ")))
                slots.previousEarliest?.let { add(res.getString(R.string.notif_previous, waitPhrase(res, WaitTime.days(today, it)))) }
                if (slots.newDates.size > 1) {
                    add(res.getQuantityString(R.plurals.notif_new_dates, slots.newDates.size, slots.newDates.size))
                }
            }
            val requestCode = slots.officeId.hashCode()
            val builder = alertBuilder()
                .setContentTitle(res.getString(R.string.notif_title, wait, slots.officeName))
                .setContentText(lines.first())
                .setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
                .setContentIntent(openOffice(slots.officeId, requestCode))
                .addAction(0, res.getString(R.string.notif_action_book), openBookingSite(locale))
            // Earliest appointment first inside the bundle; ISO dates sort the same way as text.
            if (grouped) builder.setGroup(GROUP).setSortKey(slots.earliest.toString())
            manager.notify(requestCode, builder.build())
        }

        if (grouped) {
            val title = res.getQuantityString(R.plurals.notif_summary_title, found.size, found.size)
            val inbox = NotificationCompat.InboxStyle().setBigContentTitle(title)
            for ((slots, _) in found.sortedBy { it.first.earliest }) {
                inbox.addLine(res.getString(R.string.notif_summary_line, slots.officeName, waitPhrase(res, WaitTime.days(today, slots.earliest))))
            }
            val summary = alertBuilder()
                .setContentTitle(title)
                .setStyle(inbox)
                .setGroup(GROUP)
                .setGroupSummary(true)
                .setContentIntent(openFollowed())
                .build()
            manager.notify(SUMMARY_ID, summary)
        }
    }

    /**
     * Says that the alerts have stopped, and why. It makes no sound: the last background check
     * can run in the middle of the night, and this can wait until the phone is next picked up.
     */
    @SuppressLint("MissingPermission") // checked in canNotify()
    fun showStopNotice() {
        if (!canNotify()) return
        val res = context.withAppLanguage().resources
        val body = res.getString(R.string.stopped_body)
        val notice = baseBuilder()
            .setContentTitle(res.getString(R.string.stopped_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSilent(true)
            .setContentIntent(openFollowed())
            .addAction(0, res.getString(R.string.open_booking_site), openBookingSite(localeOf(res)))
            .build()
        manager.notify(STOP_NOTICE_ID, notice)
    }

    private fun baseBuilder() = NotificationCompat.Builder(context, CHANNEL_NEW_SLOTS)
        .setSmallIcon(R.drawable.ic_stat_notify)
        .setColor(ContextCompat.getColor(context, R.color.brand))
        .setAutoCancel(true)

    private fun alertBuilder() = baseBuilder()
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        // Android 7.1 and older have no channels: without these the alert is silent and doesn't pop up.
        .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)

    private fun localeOf(res: Resources): Locale = ConfigurationCompat.getLocales(res.configuration)[0] ?: Locale.getDefault()

    private fun openBookingSite(locale: Locale): PendingIntent? = PendingIntentCompat.getActivity(
        context, 0, Intent(Intent.ACTION_VIEW, PolitietApi.bookingUrl(locale).toUri()), PendingIntent.FLAG_UPDATE_CURRENT, false,
    )

    private fun openFollowed(): PendingIntent? = PendingIntentCompat.getActivity(
        context, SUMMARY_ID, MainActivity.watchesIntent(context), PendingIntent.FLAG_UPDATE_CURRENT, false,
    )

    private fun openOffice(officeId: String, requestCode: Int): PendingIntent? = PendingIntentCompat.getActivity(
        context, requestCode, MainActivity.officeIntent(context, officeId), PendingIntent.FLAG_UPDATE_CURRENT, false,
    )

    private fun waitPhrase(res: Resources, days: Long): String = when (days) {
        0L -> res.getString(R.string.today)
        1L -> res.getString(R.string.tomorrow)
        else -> res.getQuantityString(R.plurals.in_days, days.toInt(), days.toInt())
    }

    private companion object {
        // An app can't change a channel's sound or vibration once it exists, so turning
        // vibration on (1.2.1) took a new channel in place of the first one.
        const val CHANNEL_NEW_SLOTS = "new_slots_v2"
        const val OLD_CHANNEL_NEW_SLOTS = "new_slots"
        const val GROUP = "new_slots"
        const val SUMMARY_ID = 1
        const val STOP_NOTICE_ID = 2
        const val MAX_TIMES = 8
    }
}

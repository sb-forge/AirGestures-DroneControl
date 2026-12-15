package dev.kb896.airgestures

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/** Low-battery warnings and cleanup for notifications retired after v7. */
object Alerts {
    private const val BATTERY = "battery"
    private const val IDLE = "idle"
    private const val LOW_ID = 20
    private const val CHARGED_ID = 21
    private const val REMINDER_ID = 22
    private const val IDLE_ID = 23
    /** Band 2's battery notifications: band 1's ids plus this. */
    private const val BAND_IDS = 10

    private fun manager(context: Context): NotificationManager {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(BATTERY, "Band battery", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Warns when the band reaches 20% or 10%." },
        )
        return manager
    }

    private fun openApp(context: Context) = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
        PendingIntent.FLAG_IMMUTABLE,
    )

    private fun post(context: Context, channel: String, id: Int, title: String, text: String, build: Notification.Builder.() -> Unit = {}) {
        val notification = Notification.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_battery_medium)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
            .apply(build)
            .build()
        runCatching { manager(context).notify(id, notification) }
    }

    // ---- battery ----

    private fun prefs(context: Context) = context.getSharedPreferences("air-gestures", Context.MODE_PRIVATE)

    /** A battery reading from band [slot]: remember it, and post what it calls for (each band its own). */
    fun battery(context: Context, band: String?, level: Int, charging: Boolean, slot: Int = 0) {
        val prefs = prefs(context)
        fun key(name: String) = Bands.key(slot, name)
        val flags = BatteryAlerts.Flags(
            prefs.getBoolean(key("battery.low20"), false),
            prefs.getBoolean(key("battery.low10"), false),
            prefs.getBoolean(key("battery.charged"), false),
        )
        val (alert, next) = BatteryAlerts.check(level, charging, flags)
        prefs.edit()
            .putInt(key("battery.level"), level)
            .putBoolean(key("battery.charging"), charging)
            .putLong(key("battery.at"), System.currentTimeMillis())
            .putBoolean(key("battery.low20"), next.low20)
            .putBoolean(key("battery.low10"), next.low10)
            .putBoolean(key("battery.charged"), next.charged)
            .apply()
        val name = band ?: "Meta Band"
        val low = LOW_ID + slot * BAND_IDS
        // On the charger, a low warning no longer applies.
        if (charging) runCatching { manager(context).cancel(low) }
        when (alert?.kind) {
            BatteryAlerts.Kind.LOW -> post(context, BATTERY, low, "$name is at ${alert.level} %", "Charge it soon.")
            BatteryAlerts.Kind.CHARGED -> Unit
            null -> Unit
        }
    }

    /** Cancel the old repeating alarm and remove any alerts still visible after upgrading. */
    fun clearRetired(context: Context) {
        val notifications = context.getSystemService(NotificationManager::class.java)
        notifications.cancel(IDLE_ID)
        notifications.deleteNotificationChannel(IDLE)
        for (slot in 0 until Bands.MAX) {
            notifications.cancel(CHARGED_ID + slot * BAND_IDS)
            notifications.cancel(REMINDER_ID + slot * BAND_IDS)
        }
        val oldReceiver = Intent().setClassName(context, "dev.kb896.airgestures.ReminderReceiver")
        PendingIntent.getBroadcast(context, 0, oldReceiver, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE)
            ?.let { pending ->
                context.getSystemService(AlarmManager::class.java).cancel(pending)
                pending.cancel()
            }
    }
}

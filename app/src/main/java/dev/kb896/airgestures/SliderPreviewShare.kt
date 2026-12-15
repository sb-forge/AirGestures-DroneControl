package dev.kb896.airgestures

import android.content.*
import android.os.*
import org.json.JSONArray

/** Private, leased stream of net detents for the on-screen Rosetta simulator. */
internal class SliderPreviewShare(private val context: Context, private val sample: () -> String?) {
    private val main = Handler(Looper.getMainLooper())
    private var until = 0L
    private var session = 0L
    private var empty = true
    private val tick = object : Runnable {
        override fun run() {
            if (SystemClock.uptimeMillis() >= until) return
            val frame = runCatching { JSONArray(sample() ?: "") }.getOrNull()
            val step = frame?.optString(0)?.let(Mappings::sent) as? Mappings.Automation.Step
            val press = frame?.optDouble(2, 0.0)?.let { (it * 1e9).toLong() } ?: 0L
            val active = step != null && press >= session
            if (active || !empty) {
                val intent = Intent(STATE).setPackage(ROSETTA).putExtra("session", session)
                    .putExtra("sent_at_ns", SystemClock.elapsedRealtimeNanos())
                if (active && step != null && frame != null) {
                    intent.putExtra("gesture", step.name)
                        .putExtra("position", frame.optLong(3).coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt())
                    if (!frame.isNull(1)) intent.putExtra("palm", frame.optString(1))
                }
                context.sendBroadcast(intent, PERMISSION)
            }
            empty = !active
            main.postDelayed(this, 50)
        }
    }
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val id = intent.getLongExtra("session", 0)
            if (id <= 0) return
            when (intent.action) {
                REQUEST -> {
                    val now = SystemClock.uptimeMillis()
                    val restart = id != session || now >= until
                    if (id < session) return
                    session = id
                    until = now + 2500
                    if (restart) { empty = false; main.removeCallbacks(tick); main.post(tick) }
                    if (intent.getBooleanExtra("request_ack", false)) {
                        context.sendBroadcast(Intent(STATE).setPackage(ROSETTA).putExtra("session", session)
                            .putExtra("sent_at_ns", SystemClock.elapsedRealtimeNanos()).putExtra("relay_ack", true), PERMISSION)
                    }
                }
                STOP -> if (id == session) clear()
            }
        }
    }
    fun discrete(action: String, palm: String?): String? {
        val made = Mappings.sent(action) ?: return null
        val gesture = Mappings.extras(made, null)["gesture"] as? String ?: return null
        val field = rosettaGestureField(gesture) ?: return null
        if (session <= 0L || SystemClock.uptimeMillis() >= until)
            return if (gesture == "index_double") "Rosetta relay: Index double tap skipped · no active session" else null
        context.sendBroadcast(Intent(STATE).setPackage(ROSETTA).putExtra("session", session)
            .putExtra("sent_at_ns", SystemClock.elapsedRealtimeNanos())
            .putExtra(field, gesture).putExtra("palm", palm), PERMISSION)
        return if (gesture == "index_double") "Rosetta relay: Index double tap sent" else null
    }
    fun start() {
        val filter = IntentFilter(REQUEST).apply { addAction(STOP) }
        if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver, filter, PERMISSION, null, Context.RECEIVER_EXPORTED)
        else context.registerReceiver(receiver, filter, PERMISSION, null)
    }
    private fun clear() { until = 0; empty = true; main.removeCallbacks(tick) }
    fun stop() { clear(); context.unregisterReceiver(receiver) }

    private companion object {
        const val ROSETTA = "sq.rogue.rosettadrone"
        const val PERMISSION = "$ROSETTA.permission.WRIST_PREVIEW"
        const val REQUEST = "$ROSETTA.SLIDER_REQUEST"
        const val STOP = "$ROSETTA.SLIDER_STOP"
        const val STATE = "$ROSETTA.SLIDER_STATE"
    }
}

internal fun rosettaGestureField(gesture: String): String? {
    val builtIn = Gesture.of(gesture) ?: return null
    return if (builtIn.part == Part.THUMB) "swipe" else "discrete"
}

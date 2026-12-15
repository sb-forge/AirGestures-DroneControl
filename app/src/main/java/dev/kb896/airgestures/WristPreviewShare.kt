package dev.kb896.airgestures

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

/** Opt-in, short-lived, on-device orientation feed for the Rosetta simulator. */
internal class WristPreviewShare(private val context: Context, private val sample: () -> Pair<Int, String>?) {
    private val main = Handler(Looper.getMainLooper())
    private var until = 0L
    private var last: Pair<Int, String>? = null
    private val tick = object : Runnable {
        override fun run() {
            if (SystemClock.uptimeMillis() >= until) { last = null; return }
            sample()?.let { frame ->
                if (frame != last) {
                    last = frame
                    context.sendBroadcast(Intent(POSE).setPackage(ROSETTA).putExtra("slot", frame.first)
                        .putExtra("sample", frame.second), PERMISSION)
                }
            }
            main.postDelayed(this, 50)
        }
    }
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                REQUEST -> {
                    val now = SystemClock.uptimeMillis()
                    val wasIdle = now >= until
                    until = now + 2500
                    if (wasIdle) { main.removeCallbacks(tick); main.post(tick) }
                }
                STOP -> clear()
            }
        }
    }
    fun start() {
        val filter = IntentFilter(REQUEST).apply { addAction(STOP) }
        if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver, filter, PERMISSION, null, Context.RECEIVER_EXPORTED)
        else context.registerReceiver(receiver, filter, PERMISSION, null)
    }
    private fun clear() { until = 0; last = null; main.removeCallbacks(tick) }
    fun stop() { clear(); context.unregisterReceiver(receiver) }

    private companion object {
        const val ROSETTA = "sq.rogue.rosettadrone"
        const val PERMISSION = "$ROSETTA.permission.WRIST_PREVIEW"
        const val REQUEST = "$ROSETTA.WRIST_REQUEST"
        const val STOP = "$ROSETTA.WRIST_STOP"
        const val POSE = "$ROSETTA.WRIST_POSE"
    }
}

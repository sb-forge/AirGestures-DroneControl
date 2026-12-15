package dev.kb896.airgestures

import android.Manifest
import android.annotation.TargetApi
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager

/** Optional call-state watcher with separate listeners for Android 11 and 12+. */
class CallWatch(private val context: Context, private val changed: () -> Unit) {
    private var unregister: (() -> Unit)? = null

    @Suppress("DEPRECATION")
    fun start() {
        if (unregister != null || context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(TelephonyManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 31) {
            unregister = listenModern(manager)
        } else {
            val listener = object : PhoneStateListener() {
                override fun onCallStateChanged(state: Int, phoneNumber: String?) = update(state)
            }
            manager.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
            unregister = { manager.listen(listener, PhoneStateListener.LISTEN_NONE) }
        }
    }

    @TargetApi(31)
    private fun listenModern(manager: TelephonyManager): () -> Unit {
        val listener = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
            override fun onCallStateChanged(state: Int) = update(state)
        }
        manager.registerTelephonyCallback(context.mainExecutor, listener)
        return { manager.unregisterTelephonyCallback(listener) }
    }

    fun stop() {
        unregister?.invoke()
        unregister = null
        inCall = false
    }

    private fun update(state: Int) {
        val now = state != TelephonyManager.CALL_STATE_IDLE
        if (now == inCall) return
        inCall = now
        changed()
    }

    companion object {
        @Volatile
        var inCall = false
            private set
    }
}

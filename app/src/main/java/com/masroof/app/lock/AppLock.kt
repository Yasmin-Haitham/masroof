package com.masroof.app.lock

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.masroof.app.data.Prefs

/** Keeps the app's screens closed until the phone's owner unlocks them. Starts locked with each new process. */
object AppLock {
    /** So answering a message and coming back doesn't ask again. */
    const val GRACE_MS = 30_000L

    private var unlocked by mutableStateOf(false)
    private var leftAt: Long? = null

    /** Without a screen lock there's nothing to unlock with, and removing one already needs the PIN. */
    fun available(context: Context): Boolean = context.getSystemService(KeyguardManager::class.java).isDeviceSecure

    fun isLocked(context: Context, prefs: Prefs): Boolean = prefs.appLock && !unlocked && available(context)

    fun unlock() { unlocked = true }

    fun onLeave() { leftAt = SystemClock.elapsedRealtime() }

    fun onReturn() {
        lockIfAwayTooLong()
        leftAt = null
    }

    fun lockIfAwayTooLong() {
        leftAt?.let { if (SystemClock.elapsedRealtime() - it >= GRACE_MS) unlocked = false }
    }

    /** Keeps the app's contents out of the recent apps screen. */
    fun hideFromRecents(activity: Activity, hide: Boolean) {
        if (Build.VERSION.SDK_INT >= 33) activity.setRecentsScreenshotEnabled(!hide)
        else { // older phones can only do this by blocking screenshots too
            val secure = WindowManager.LayoutParams.FLAG_SECURE
            activity.window.setFlags(if (hide) secure else 0, secure)
        }
    }
}

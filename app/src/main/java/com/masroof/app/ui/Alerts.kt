package com.masroof.app.ui

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.masroof.app.MainActivity
import com.masroof.app.R
import com.masroof.app.category.Category

object Alerts {
    private const val CH_ALERT = "budget_alerts"
    private const val CH_INFO = "spending_updates"
    private const val ID_ALERT = 1001
    private const val ID_INFO = 1002
    private const val ID_CATEGORY = 1100 // plus the category's position

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_ALERT, "Budget alerts", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Warnings when you're close to or over your budget" }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_INFO, "Spending updates", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "A short note after each tracked purchase" }
        )
    }

    private fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun openApp(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    fun alert(context: Context, title: String, text: String) = post(context, CH_ALERT, ID_ALERT, title, text, true)

    /** Uses its own notification per category, so it doesn't replace a budget alert. */
    fun categoryAlert(context: Context, category: Category, title: String, text: String) =
        post(context, CH_ALERT, ID_CATEGORY + category.ordinal, title, text, true)

    fun info(context: Context, title: String, text: String) = post(context, CH_INFO, ID_INFO, title, text, false)

    private fun post(context: Context, channel: String, id: Int, title: String, text: String, high: Boolean) {
        createChannels(context)
        if (!canNotify(context)) return
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(if (high) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, n)
        } catch (_: SecurityException) {
            // Permission was revoked between the check and the call.
        }
    }
}

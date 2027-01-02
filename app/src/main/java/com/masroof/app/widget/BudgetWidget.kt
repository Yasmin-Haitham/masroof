package com.masroof.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.masroof.app.MainActivity
import com.masroof.app.R
import com.masroof.app.category.Category
import com.masroof.app.data.Repo
import com.masroof.app.data.Repo.Companion.money

/** Home screen card: what's left today, with shortcuts for adding cash spending. */
class BudgetWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        Thread({
            try {
                draw(context, Repo.get(context), manager, ids)
            } finally {
                pending?.finish()
            }
        }, DRAW_THREAD).start()
    }

    companion object {
        internal const val DRAW_THREAD = "widget-draw"

        /** Redraws every placed widget. Reads the database. */
        fun refresh(context: Context, repo: Repo) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, BudgetWidget::class.java))
            if (ids.isNotEmpty()) draw(context, repo, manager, ids)
        }

        /** One at a time, so an older drawing can't replace a newer one. */
        @Synchronized
        private fun draw(context: Context, repo: Repo, manager: AppWidgetManager, ids: IntArray) =
            manager.updateAppWidget(ids, render(context, repo))

        internal fun render(context: Context, repo: Repo): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_budget)
            if (repo.prefs.setupDone) {
                val s = repo.status()
                v.setTextViewText(R.id.widget_period, context.getString(R.string.widget_until_payday, money(s.remaining)))
                v.setTextViewText(R.id.widget_amount, money(s.leftToday))
                v.setTextViewText(
                    R.id.widget_used,
                    if (s.leftToday < 0) context.getString(R.string.widget_over)
                    else context.getString(R.string.widget_used, Math.round(s.todayUsedFraction * 100))
                )
                // Same levels as levelColor() in the app.
                val (background, text) = when {
                    s.todayUsedFraction >= 1.0 -> R.drawable.widget_chip_bad to R.color.widget_bad
                    s.todayUsedFraction >= 0.8 -> R.drawable.widget_chip_warn to R.color.widget_warn
                    else -> R.drawable.widget_chip_good to R.color.widget_good
                }
                v.setInt(R.id.widget_used, "setBackgroundResource", background)
                v.setTextColor(R.id.widget_used, context.getColor(text))
            } else {
                v.setTextViewText(R.id.widget_period, context.getString(R.string.widget_setup))
            }

            val openApp = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            v.setOnClickPendingIntent(R.id.widget_card, openApp)
            v.setOnClickPendingIntent(R.id.widget_open, openApp)
            v.setOnClickPendingIntent(R.id.widget_add, quickAdd(context, null))
            v.setOnClickPendingIntent(R.id.widget_groceries, quickAdd(context, Category.GROCERIES))
            v.setOnClickPendingIntent(R.id.widget_dining, quickAdd(context, Category.DINING))
            v.setOnClickPendingIntent(R.id.widget_transport, quickAdd(context, Category.TRANSPORT))
            return v
        }

        private fun quickAdd(context: Context, category: Category?): PendingIntent =
            PendingIntent.getActivity(
                context, 1 + (category?.ordinal ?: -1), // a different code per button keeps their extras apart
                QuickAddActivity.intent(context, category),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
    }
}

package com.masroof.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import com.masroof.app.MainActivity
import com.masroof.app.R
import com.masroof.app.budget.BudgetStatus
import com.masroof.app.category.Category
import com.masroof.app.data.Repo
import com.masroof.app.data.Repo.Companion.money
import kotlin.math.abs

/** What's left today, with shortcuts for adding cash. Placed widgets are tied to this name, so don't rename it. */
class BudgetWidget : MasroofWidget(R.layout.widget_budget)
class QuickAddWidget : MasroofWidget(R.layout.widget_quick_add)
class SlimWidget : MasroofWidget(R.layout.widget_slim)
class RingWidget : MasroofWidget(R.layout.widget_ring)

/** The widgets differ only in layout: each shows whichever of the shared views it has. */
abstract class MasroofWidget(@LayoutRes val layout: Int) : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        inBackground { draw(context, Repo.get(context), manager, ids, layout) }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == TOGGLE_AMOUNTS) inBackground {
            val repo = Repo.get(context)
            repo.prefs.hideAmounts = !repo.prefs.hideAmounts
            refresh(context, repo)
        } else super.onReceive(context, intent)
    }

    private fun inBackground(work: () -> Unit) {
        val pending = goAsync()
        Thread({ try { work() } finally { pending?.finish() } }, DRAW_THREAD).start()
    }

    companion object {
        internal const val DRAW_THREAD = "widget-draw"
        private const val TOGGLE_AMOUNTS = "com.masroof.app.TOGGLE_AMOUNTS"
        private const val HIDDEN = "••••"
        private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        private val all = listOf(BudgetWidget(), QuickAddWidget(), SlimWidget(), RingWidget())

        /** Redraws every placed widget. Reads the database. */
        fun refresh(context: Context, repo: Repo) {
            val manager = AppWidgetManager.getInstance(context)
            all.forEach {
                val ids = manager.getAppWidgetIds(ComponentName(context, it.javaClass))
                if (ids.isNotEmpty()) draw(context, repo, manager, ids, it.layout)
            }
        }

        /** One at a time, so an older drawing can't replace a newer one. */
        @Synchronized
        private fun draw(context: Context, repo: Repo, manager: AppWidgetManager, ids: IntArray, layout: Int) =
            manager.updateAppWidget(ids, render(context, repo, layout))

        internal fun render(context: Context, repo: Repo, @LayoutRes layout: Int): RemoteViews {
            val v = RemoteViews(context.packageName, layout)
            if (repo.prefs.setupDone) showBudget(context, v, repo.status(), repo.prefs.hideAmounts, layout)
            else v.setTextViewText(R.id.widget_amount, context.getString(if (layout == R.layout.widget_budget) R.string.widget_setup else R.string.widget_setup_short))

            // Anywhere but the buttons below. The quick add widget is one big button once there's a budget.
            val addsCash = layout == R.layout.widget_quick_add && repo.prefs.setupDone
            v.setOnClickPendingIntent(android.R.id.background, if (addsCash) quickAdd(context, null) else openApp(context))
            v.setOnClickPendingIntent(R.id.widget_add, quickAdd(context, null))
            v.setOnClickPendingIntent(R.id.widget_groceries, quickAdd(context, Category.GROCERIES))
            v.setOnClickPendingIntent(R.id.widget_dining, quickAdd(context, Category.DINING))
            v.setOnClickPendingIntent(R.id.widget_transport, quickAdd(context, Category.TRANSPORT))
            v.setOnClickPendingIntent(
                R.id.widget_eye,
                PendingIntent.getBroadcast(context, 0, Intent(context, BudgetWidget::class.java).setAction(TOGGLE_AMOUNTS), FLAGS)
            )
            return v
        }

        private fun showBudget(context: Context, v: RemoteViews, s: BudgetStatus, hide: Boolean, layout: Int) {
            val over = s.leftToday < 0
            // Hidden amounts also hide whether today is overspent, except in the coloured label and ring.
            val number = if (hide) HIDDEN else money(abs(s.leftToday)).removeSuffix(" EGP")
            val side = context.getString(if (over && !hide) R.string.widget_amount_over else R.string.widget_amount_left)
            v.setTextViewText(
                R.id.widget_amount,
                when (layout) {
                    R.layout.widget_quick_add -> "$number $side"
                    R.layout.widget_ring -> number
                    else -> if (hide) HIDDEN else money(s.leftToday)
                }
            )
            v.setTextViewText(R.id.widget_unit, "EGP $side")
            v.setTextViewText(R.id.widget_period, context.getString(R.string.widget_until_payday, if (hide) HIDDEN else money(s.remaining)))
            v.setTextViewText(R.id.widget_days, context.resources.getQuantityString(R.plurals.widget_days, s.daysLeft, s.daysLeft))
            v.setTextViewText(
                R.id.widget_used,
                if (over) context.getString(R.string.widget_over)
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
            if (layout == R.layout.widget_ring) v.setImageViewBitmap(R.id.widget_ring, ring(s.todayUsedFraction, context.getColor(text), context.getColor(R.color.widget_ring_track)))

            v.setViewVisibility(R.id.widget_eye, View.VISIBLE)
            v.setImageViewResource(R.id.widget_eye, if (hide) R.drawable.ic_eye_off else R.drawable.ic_eye)
            v.setContentDescription(R.id.widget_eye, context.getString(if (hide) R.string.widget_show_amounts else R.string.widget_hide_amounts))
        }

        /** Widgets can't draw arcs themselves, so this is sent as a picture. */
        private fun ring(used: Double, color: Int, track: Int): Bitmap {
            val size = 320f
            val stroke = 30f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = Paint.Cap.ROUND
                this.color = track
            }
            return Bitmap.createBitmap(size.toInt(), size.toInt(), Bitmap.Config.ARGB_8888).also {
                val canvas = Canvas(it)
                val edge = stroke / 2
                canvas.drawArc(edge, edge, size - edge, size - edge, 0f, 360f, false, paint)
                paint.color = color
                if (used > 0) canvas.drawArc(edge, edge, size - edge, size - edge, -90f, 360f * used.coerceAtMost(1.0).toFloat(), false, paint)
            }
        }

        private fun openApp(context: Context): PendingIntent =
            PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP), FLAGS
            )

        private fun quickAdd(context: Context, category: Category?): PendingIntent =
            PendingIntent.getActivity(
                context, 1 + (category?.ordinal ?: -1), // a different code per button keeps their extras apart
                QuickAddActivity.intent(context, category), FLAGS
            )
    }
}

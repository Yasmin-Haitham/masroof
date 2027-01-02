package com.masroof.app.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.masroof.app.MainActivity
import com.masroof.app.category.Category
import com.masroof.app.data.Repo
import com.masroof.app.lock.AppLock
import com.masroof.app.ui.AddScreen
import com.masroof.app.ui.Added
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Adds cash spending. Opens over the app, or over the home screen from the widget. */
class QuickAddActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = Repo.get(this)
        if (!repo.prefs.setupDone) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }
        // Adding stays quick while the app is locked, but doesn't show what's left.
        AppLock.lockIfAwayTooLong()
        val locked = AppLock.isLocked(this, repo.prefs)
        val category = intent.getStringExtra(EXTRA_CATEGORY)?.let(Category::fromName)
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT))
        setContent {
            var leftToday by remember { mutableStateOf<Double?>(null) }
            var saving by remember { mutableStateOf(false) }
            var added by remember { mutableStateOf<Added?>(null) }
            LaunchedEffect(Unit) { if (!locked) leftToday = withContext(Dispatchers.IO) { repo.status().leftToday } }
            AddScreen(
                category, leftToday, added, onClose = ::finish,
                onAdd = { amount, note, chosen ->
                    if (!saving) { // a quick second swipe mustn't add it twice
                        saving = true
                        lifecycleScope.launch {
                            added = withContext(Dispatchers.IO) {
                                val used = repo.addManual(amount, note?.trim()?.ifEmpty { null }, chosen)
                                Added(amount, used, if (locked) null else repo.status().leftToday)
                            }
                        }
                    }
                }
            )
        }
    }

    companion object {
        private const val EXTRA_CATEGORY = "category"

        /** For the widget. [category] null means pick one from the note. */
        fun intent(context: Context, category: Category?): Intent =
            Intent(context, QuickAddActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra(EXTRA_CATEGORY, category?.name)
    }
}

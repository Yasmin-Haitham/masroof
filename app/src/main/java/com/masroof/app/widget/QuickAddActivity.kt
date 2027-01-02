package com.masroof.app.widget

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.masroof.app.MainActivity
import com.masroof.app.category.Category
import com.masroof.app.data.Repo
import com.masroof.app.ui.AddDialog
import com.masroof.app.ui.MasroofTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The "Add cash spending" box on its own, shown over the home screen from the widget. */
class QuickAddActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = Repo.get(this)
        if (!repo.prefs.setupDone) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }
        val category = intent.getStringExtra(EXTRA_CATEGORY)?.let(Category::fromName)
        setContent {
            MasroofTheme {
                var open by remember { mutableStateOf(true) }
                if (open) AddDialog(category, onDismiss = ::finish) { amount, note, chosen ->
                    if (!open) return@AddDialog // a quick second tap mustn't add it twice
                    open = false
                    lifecycleScope.launch {
                        withContext(Dispatchers.IO) { repo.addManual(amount, note?.trim()?.ifEmpty { null }, chosen) }
                        finish()
                    }
                }
            }
        }
    }

    companion object {
        private const val EXTRA_CATEGORY = "category"

        /** [category] null means pick one from the note. */
        fun intent(context: Context, category: Category?): Intent =
            Intent(context, QuickAddActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra(EXTRA_CATEGORY, category?.name)
    }
}

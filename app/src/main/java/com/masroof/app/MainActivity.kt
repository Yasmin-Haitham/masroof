package com.masroof.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.masroof.app.lock.AppLock
import com.masroof.app.lock.LockScreen
import com.masroof.app.ui.Alerts
import com.masroof.app.ui.MainViewModel
import com.masroof.app.ui.MasroofApp
import com.masroof.app.ui.MasroofTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // White status icons on the dark header, dark navigation buttons on the white sheet.
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT))
        Alerts.createChannels(this)
        AppLock.hideFromRecents(this, vm.repo.prefs.appLock)
        setContent {
            MasroofTheme {
                if (AppLock.isLocked(this, vm.repo.prefs)) LockScreen() else MasroofApp(vm)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        AppLock.onReturn()
    }

    override fun onStop() {
        super.onStop()
        AppLock.onLeave()
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
    }
}

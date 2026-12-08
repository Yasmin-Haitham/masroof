package com.masroof.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.masroof.app.ui.Alerts
import com.masroof.app.ui.MainViewModel
import com.masroof.app.ui.MasroofApp
import com.masroof.app.ui.MasroofTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Alerts.createChannels(this)
        setContent {
            MasroofTheme {
                MasroofApp(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
    }
}

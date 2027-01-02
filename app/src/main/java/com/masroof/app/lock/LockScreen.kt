package com.masroof.app.lock

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.masroof.app.ui.glow

/** Shown instead of the app while it's locked. */
@Composable
fun LockScreen() {
    val ask = rememberOwnerCheck("Unlock Masroof", AppLock::unlock)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(Unit) { lifecycle.withResumed { ask() } }
    Surface(Modifier.fillMaxSize().glow(), color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Icon(Icons.Filled.Lock, null, Modifier.size(48.dp))
            Text("Masroof is locked", style = MaterialTheme.typography.titleLarge)
            Button(ask, Modifier.padding(top = 8.dp)) { Text("Unlock") }
        }
    }
}

/** Returns a function that asks for fingerprint, face or the phone's PIN, and calls [onOwner] only if it matches. */
@Composable
fun rememberOwnerCheck(title: String, onOwner: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val askForPin = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) onOwner()
    }
    return {
        if (Build.VERSION.SDK_INT >= 30) prompt(context, title, onOwner)
        else @Suppress("DEPRECATION") context.getSystemService(KeyguardManager::class.java)
            .createConfirmDeviceCredentialIntent(title, null)?.let(askForPin::launch)
    }
}

@RequiresApi(30)
private fun prompt(context: Context, title: String, onOwner: () -> Unit) =
    BiometricPrompt.Builder(context)
        .setTitle(title)
        .setAllowedAuthenticators(Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL)
        .build()
        .authenticate(CancellationSignal(), context.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onOwner()
        })

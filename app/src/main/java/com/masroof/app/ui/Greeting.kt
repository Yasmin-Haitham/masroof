package com.masroof.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import java.time.LocalTime

fun greeting(now: LocalTime): String = when (now.hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

@Composable
fun NameField(name: String, onChange: (String) -> Unit) = OutlinedTextField(
    name, { onChange(it.take(30)) }, Modifier.fillMaxWidth(), label = { Text("Your name") }, singleLine = true,
    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
)

/** For people who set the app up before it asked for a name. */
@Composable
fun AskName(onDone: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { onDone("") },
        title = { Text("What's your name?") },
        text = { NameField(name) { name = it } },
        confirmButton = { TextButton(onClick = { onDone(name) }, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = { onDone("") }) { Text("Skip") } }
    )
}

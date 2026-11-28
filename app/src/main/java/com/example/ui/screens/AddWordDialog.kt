package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun AddWordDialog(
    onDismiss: () -> Unit,
    onAddWord: (german: String, pronunciation: String, meaning: String) -> Unit
) {
    var german by remember { mutableStateOf("") }
    var pronunciation by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add New Word",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Expand your deck with new vocabulary from your lessons.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = german,
                    onValueChange = {
                        german = it
                        isError = false
                    },
                    label = { Text("German Word (e.g., der Tisch)") },
                    placeholder = { Text("der Stuhl, das Buch, gehen...") },
                    singleLine = true,
                    isError = isError && german.isBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_german_word")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = pronunciation,
                    onValueChange = {
                        pronunciation = it
                        isError = false
                    },
                    label = { Text("Arabic Pronunciation with Tashkeel") },
                    placeholder = { Text("دِيرْ شْتُولْ...") },
                    singleLine = true,
                    isError = isError && pronunciation.isBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_arabic_pronunciation")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = meaning,
                    onValueChange = {
                        meaning = it
                        isError = false
                    },
                    label = { Text("Arabic Meaning") },
                    placeholder = { Text("كرسي...") },
                    singleLine = true,
                    isError = isError && meaning.isBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_arabic_meaning")
                )

                if (isError) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Please fill in all three fields.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (german.isNotBlank() && pronunciation.isNotBlank() && meaning.isNotBlank()) {
                        onAddWord(german, pronunciation, meaning)
                    } else {
                        isError = true
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("btn_confirm_add_word")
            ) {
                Text("Add Word")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_cancel_add_word")
            ) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

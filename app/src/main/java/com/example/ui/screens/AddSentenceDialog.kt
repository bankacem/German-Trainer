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
fun AddSentenceDialog(
    onDismiss: () -> Unit,
    onAddSentence: (sentence: String, targetWord: String, arabicTranslation: String, note: String) -> Unit
) {
    var sentence by remember { mutableStateOf("") }
    var targetWord by remember { mutableStateOf("") }
    var arabicTranslation by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Catlangu Sentence",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Add any custom German sentence from your lessons to practice with the Hear → Type → Say method.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = sentence,
                    onValueChange = {
                        sentence = it
                        errorMessage = null
                    },
                    label = { Text("German Sentence") },
                    placeholder = { Text("e.g. Ich lerne heute Deutsch.") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_sentence_text")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = targetWord,
                    onValueChange = {
                        targetWord = it
                        errorMessage = null
                    },
                    label = { Text("Target Word to Blank & Type") },
                    placeholder = { Text("e.g. lerne") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_target_word")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = arabicTranslation,
                    onValueChange = {
                        arabicTranslation = it
                        errorMessage = null
                    },
                    label = { Text("Darija / Arabic Translation") },
                    placeholder = { Text("e.g. كَنْتْعَلَّمْ الألمانية اليوم") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_arabic_translation")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Grammar / Vocabulary Note (Optional)") },
                    placeholder = { Text("e.g. lernen = كيتعلم / heute = اليوم") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_sentence_note")
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedSentence = sentence.trim()
                    val trimmedTarget = targetWord.trim()
                    val trimmedArabic = arabicTranslation.trim()

                    if (trimmedSentence.isEmpty() || trimmedTarget.isEmpty() || trimmedArabic.isEmpty()) {
                        errorMessage = "Please fill in sentence, target word, and translation."
                        return@Button
                    }

                    if (!trimmedSentence.contains(trimmedTarget, ignoreCase = true)) {
                        errorMessage = "The target word '$trimmedTarget' must be inside the German sentence."
                        return@Button
                    }

                    onAddSentence(trimmedSentence, trimmedTarget, trimmedArabic, note.trim())
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("btn_confirm_add_sentence")
            ) {
                Text("Add Sentence")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_cancel_add_sentence")
            ) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

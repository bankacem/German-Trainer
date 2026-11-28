package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.PrivateDailySentenceDocument
import com.example.ui.theme.CatlanguBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary

@Composable
fun PrivateDailySentenceEditorDialog(
    initialSentence: PrivateDailySentenceDocument?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirmSave: (germanText: String, arabicTranslation: String, focusWord: String) -> Unit
) {
    val isEditing = initialSentence != null
    var germanText by remember(initialSentence?.id) {
        mutableStateOf(initialSentence?.germanText.orEmpty())
    }
    var arabicTranslation by remember(initialSentence?.id) {
        mutableStateOf(initialSentence?.arabicTranslation.orEmpty())
    }
    var focusWord by remember(initialSentence?.id) {
        mutableStateOf(initialSentence?.focusWord.orEmpty())
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = Color.White,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.EditNote,
                contentDescription = null,
                tint = CatlanguBlue,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = if (isEditing) "تعديل الجملة اليومية" else "إضافة جملة جديدة لقائمتي",
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = SlateTextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "تُحفظ هذه الجملة في حسابك السحابي الخاص ولا تظهر لأي مستخدم آخر.",
                    fontSize = 12.sp,
                    color = SlateTextSecondary
                )

                OutlinedTextField(
                    value = germanText,
                    onValueChange = {
                        if (it.length <= 220) {
                            germanText = it
                            validationError = null
                        }
                    },
                    label = { Text("German sentence • الجملة بالألمانية") },
                    placeholder = { Text("z.B. Ich lerne jeden Tag Deutsch.") },
                    singleLine = false,
                    maxLines = 3,
                    enabled = !isSaving,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CatlanguBlue,
                        unfocusedBorderColor = SlateBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_private_german")
                )

                OutlinedTextField(
                    value = arabicTranslation,
                    onValueChange = {
                        if (it.length <= 260) {
                            arabicTranslation = it
                            validationError = null
                        }
                    },
                    label = { Text("Arabic translation • الترجمة بالعربية") },
                    placeholder = { Text("مثال: أتعلم الألمانية كل يوم.") },
                    singleLine = false,
                    maxLines = 3,
                    enabled = !isSaving,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CatlanguBlue,
                        unfocusedBorderColor = SlateBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_private_arabic")
                )

                OutlinedTextField(
                    value = focusWord,
                    onValueChange = {
                        if (it.length <= 100) {
                            focusWord = it
                        }
                    },
                    label = { Text("Key phrase (optional) • عبارة التركيز (اختياري)") },
                    placeholder = { Text("z.B. jeden Tag") },
                    singleLine = true,
                    enabled = !isSaving,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CatlanguBlue,
                        unfocusedBorderColor = SlateBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_private_focus")
                )

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ErrorRed
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedGerman = germanText.trim()
                    val trimmedArabic = arabicTranslation.trim()
                    when {
                        trimmedGerman.isEmpty() -> {
                            validationError = "يرجى إدخال الجملة بالألمانية."
                        }
                        trimmedArabic.isEmpty() -> {
                            validationError = "يرجى إدخال الترجمة بالعربية."
                        }
                        else -> {
                            onConfirmSave(trimmedGerman, trimmedArabic, focusWord.trim())
                        }
                    }
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = CatlanguBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("btn_save_private_sentence")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (isEditing) "حفظ التعديل" else "إضافة للقائمة")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("إلغاء", color = SlateTextSecondary)
            }
        }
    )
}

@Composable
fun DeletePrivateSentenceConfirmDialog(
    sentence: PrivateDailySentenceDocument,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = null,
                tint = ErrorRed,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "حذف هذه الجملة؟",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SlateTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = sentence.germanText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = SlateTextPrimary
                )
                Text(
                    text = sentence.arabicTranslation,
                    fontSize = 13.sp,
                    color = SlateTextSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("btn_confirm_delete_private_sentence")
            ) {
                if (isSaving) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("جاري الحذف...")
                    }
                } else {
                    Text("حذف")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("إلغاء", color = SlateTextSecondary)
            }
        }
    )
}

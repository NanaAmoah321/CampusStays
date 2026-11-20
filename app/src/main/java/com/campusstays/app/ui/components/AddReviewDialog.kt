package com.campusstays.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.campusstays.app.ui.theme.Ink

/**
 * MODIFICATION/ADDITION: AddReviewDialog Component.
 * Modal dialog for writing and submitting a student review & feedback:
 * - Interactive 5-star rating bar.
 * - Student name input text field.
 * - Written review comment multi-line text field.
 * - "Submit Review" button that saves review to Room DB and updates average rating.
 */
@Composable
fun AddReviewDialog(
    defaultStudentName: String,
    onDismiss: () -> Unit,
    onSubmit: (studentName: String, rating: Double, comment: String) -> Unit,
) {
    var studentName by remember { mutableStateOf(defaultStudentName) }
    var rating by remember { mutableDoubleStateOf(5.0) }
    var comment by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.RateReview,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Write a Review",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "Share your experience to help fellow students find quality campus accommodation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Interactive 5-Star Rating Bar
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Your Rating",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 1..5) {
                            val isSelected = i <= rating
                            Icon(
                                imageVector = if (isSelected) Icons.Filled.Star else Icons.Outlined.Star,
                                contentDescription = "Star $i",
                                tint = if (isSelected) Color(0xFFFFB300) else Color.Gray.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable { rating = i.toDouble() }
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    val ratingText = when (rating.toInt()) {
                        5 -> "5.0 - Excellent"
                        4 -> "4.0 - Very Good"
                        3 -> "3.0 - Good"
                        2 -> "2.0 - Fair"
                        else -> "1.0 - Poor"
                    }
                    Text(
                        ratingText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Student Name Input Text Field
                OutlinedTextField(
                    value = studentName,
                    onValueChange = { studentName = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Written Review Comment Multi-line Text Field
                OutlinedTextField(
                    value = comment,
                    onValueChange = {
                        comment = it
                        if (it.isNotBlank()) showError = false
                    },
                    label = { Text("Your Review & Feedback") },
                    placeholder = { Text("Describe the room condition, amenities, location, caretaker, etc.") },
                    minLines = 3,
                    maxLines = 5,
                    isError = showError,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (showError) {
                    Text(
                        "Please enter your review feedback comment.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (comment.isBlank()) {
                        showError = true
                    } else {
                        onSubmit(studentName, rating, comment)
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White)
            ) {
                Text("Submit Review", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}
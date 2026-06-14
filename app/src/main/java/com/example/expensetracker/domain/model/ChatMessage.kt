package com.example.expensetracker.domain.model

import java.time.Instant

/**
 * Domain model representing a single chat message inside the offline chat history thread.
 */
data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val timestamp: Instant = Instant.now()
)

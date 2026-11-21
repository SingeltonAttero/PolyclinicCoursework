package ru.tusur.polyclinic.web

data class DeleteConfirmation(
    val title: String,
    val subject: String,
    val action: String,
    val cancelUrl: String,
    val detail: String? = null,
    val context: String? = null,
)

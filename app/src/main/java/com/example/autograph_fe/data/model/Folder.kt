package com.example.autograph_fe.data.model

object FolderColors {
    const val INDIGO = "indigo"
    const val AMBER = "amber"
    const val GREEN = "green"
    const val RED = "red"
    const val GRAY = "gray"
    const val ROSE = "rose"

    val all = listOf(INDIGO, AMBER, GREEN, RED, GRAY, ROSE)
}

object FolderIcons {
    const val FOLDER = "folder"
    const val STAR = "star"
    const val BOOK = "book"
    const val HEART = "heart"
    const val BRIEFCASE = "briefcase"
    const val LIGHTBULB = "lightbulb"

    val all = listOf(FOLDER, STAR, BOOK, HEART, BRIEFCASE, LIGHTBULB)
}

data class Folder(
    val id: String,
    val name: String,
    val color: String,
    val icon: String,
    val sortOrder: Int = 0,
    val noteCount: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

data class UserProfile(
    val name: String,
    val email: String,
    val photoUri: String? = null,
) {
    val initials: String
        get() {
            val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            return when {
                parts.isEmpty() -> "AG"
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
            }
        }
}

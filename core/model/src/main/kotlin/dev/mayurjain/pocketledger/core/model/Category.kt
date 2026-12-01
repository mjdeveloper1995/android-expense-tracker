package dev.mayurjain.pocketledger.core.model

/**
 * A spending or income bucket such as "Food" or "Salary".
 *
 * @property iconKey stable key the UI maps to an icon (see `CategoryIcons`).
 * @property colorArgb ARGB colour, for example `0xFF7C3AED`.
 */
data class Category(
    val id: Long,
    val name: String,
    val type: EntryType,
    val iconKey: String,
    val colorArgb: Long,
)

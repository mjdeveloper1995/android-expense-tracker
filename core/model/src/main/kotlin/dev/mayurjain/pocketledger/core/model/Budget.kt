package dev.mayurjain.pocketledger.core.model

/** A monthly spending limit for one expense category. */
data class Budget(
    val categoryId: Long,
    val monthlyLimitMinor: Long,
)

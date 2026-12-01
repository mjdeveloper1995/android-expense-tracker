package dev.mayurjain.pocketledger.feature.transactions

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import dev.mayurjain.pocketledger.feature.transactions.editor.EntryEditorRoute
import dev.mayurjain.pocketledger.feature.transactions.list.TransactionsRoute
import kotlinx.serialization.Serializable

@Serializable
data object TransactionsRoute

/** `entryId == null` creates a new entry. */
@Serializable
data class EntryEditorRoute(val entryId: Long? = null) {
    companion object {
        /** Key under which navigation stores [entryId] in the SavedStateHandle. */
        const val ARG_ENTRY_ID = "entryId"
    }
}

fun NavController.navigateToEntryEditor(entryId: Long? = null) = navigate(EntryEditorRoute(entryId))

fun NavGraphBuilder.transactionsScreen(onAddEntry: () -> Unit, onOpenEntry: (Long) -> Unit) {
    composable<TransactionsRoute> {
        TransactionsRoute(onAddEntry = onAddEntry, onOpenEntry = onOpenEntry)
    }
}

fun NavGraphBuilder.entryEditorScreen(onClose: () -> Unit) {
    composable<EntryEditorRoute> {
        EntryEditorRoute(onClose = onClose)
    }
}

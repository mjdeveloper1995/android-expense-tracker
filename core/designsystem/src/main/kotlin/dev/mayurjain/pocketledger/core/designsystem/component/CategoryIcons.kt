package dev.mayurjain.pocketledger.core.designsystem.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.ui.graphics.vector.ImageVector

/** Maps the stable `iconKey` stored in the database to a Material icon. */
object CategoryIcons {
    fun forKey(key: String): ImageVector = when (key) {
        "food" -> Icons.Rounded.Restaurant
        "groceries" -> Icons.Rounded.LocalGroceryStore
        "transport" -> Icons.Rounded.DirectionsCar
        "shopping" -> Icons.Rounded.ShoppingBag
        "bills" -> Icons.Rounded.Receipt
        "home" -> Icons.Rounded.Home
        "entertainment" -> Icons.Rounded.Movie
        "health" -> Icons.Rounded.Favorite
        "travel" -> Icons.Rounded.Flight
        "education" -> Icons.Rounded.School
        "salary" -> Icons.Rounded.Payments
        "freelance" -> Icons.Rounded.LaptopMac
        "investments" -> Icons.Rounded.TrendingUp
        "gift" -> Icons.Rounded.CardGiftcard
        "bank" -> Icons.Rounded.AccountBalance
        else -> Icons.Rounded.Category
    }
}

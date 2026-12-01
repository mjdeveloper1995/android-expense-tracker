package dev.mayurjain.pocketledger

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import dev.mayurjain.pocketledger.core.data.demo.DemoData
import dev.mayurjain.pocketledger.core.designsystem.theme.PocketLedgerTheme
import dev.mayurjain.pocketledger.core.domain.summary.EntryGrouping
import dev.mayurjain.pocketledger.core.database.DefaultCategories
import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.core.model.UserPreferences
import dev.mayurjain.pocketledger.core.testing.TestToday
import dev.mayurjain.pocketledger.feature.budgets.BudgetsScreen
import dev.mayurjain.pocketledger.feature.budgets.BudgetsUiState
import dev.mayurjain.pocketledger.feature.dashboard.DashboardScreen
import dev.mayurjain.pocketledger.feature.dashboard.DashboardUiState
import dev.mayurjain.pocketledger.feature.settings.SettingsScreen
import dev.mayurjain.pocketledger.feature.transactions.editor.EntryEditorScreen
import dev.mayurjain.pocketledger.feature.transactions.editor.EntryEditorUiState
import dev.mayurjain.pocketledger.feature.transactions.list.TransactionsScreen
import dev.mayurjain.pocketledger.feature.transactions.list.TransactionsUiState
import dev.mayurjain.pocketledger.navigation.AppShell
import dev.mayurjain.pocketledger.navigation.TopLevelDestination
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.YearMonth

/**
 * Renders every screen with the demo data into `docs/screenshots/`.
 *
 *     ./gradlew :app:recordRoborazziDebug
 *
 * In a normal test run they just render, which still catches crashes in every screen.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
class ScreenshotTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val currency = AppCurrency.INR
    private val entries = DemoData.entriesWithCategories(TestToday)
    private val month = YearMonth.from(TestToday)

    private fun capture(name: String, dark: Boolean = false, tab: TopLevelDestination? = null, content: @Composable () -> Unit) {
        compose.setContent {
            PocketLedgerTheme(darkTheme = dark) {
                AppShell(current = tab, showBottomBar = tab != null, onSelect = {}) { content() }
            }
        }
        compose.onRoot().captureRoboImage("../docs/screenshots/$name.png")
    }

    private val dashboard = DashboardUiState.ready(month, month, currency, entries)

    @Composable
    private fun Dashboard() = DashboardScreen(dashboard, {}, {}, {}, {}, {}, {}, animate = false)

    @Test fun dashboard() = capture("01_dashboard", tab = TopLevelDestination.HOME) { Dashboard() }

    @Test fun dashboardDark() = capture("05_dashboard_dark", dark = true, tab = TopLevelDestination.HOME) { Dashboard() }

    @Test fun transactions() = capture("02_transactions", tab = TopLevelDestination.TRANSACTIONS) {
        TransactionsScreen(
            state = TransactionsUiState(
                isLoading = false,
                sections = EntryGrouping.sections(entries),
                currency = currency,
                today = TestToday,
            ),
            onQueryChange = {}, onFilterChange = {}, onAddEntry = {}, onOpenEntry = {}, onDelete = {},
        )
    }

    @Test fun addTransaction() = capture("03_add_transaction") {
        EntryEditorScreen(
            state = EntryEditorUiState(
                isLoading = false,
                type = EntryType.EXPENSE,
                amountText = "1,250",
                allCategories = DemoData.categories,
                categoryId = DefaultCategories.FOOD,
                date = TestToday,
                maxDate = TestToday,
                note = "Dinner with the team",
                currency = currency,
            ),
            onClose = {}, onTypeChange = {}, onAmountChange = {}, onCategorySelect = {},
            onDateChange = {}, onNoteChange = {}, onSave = {}, onDelete = {},
            autoFocusAmount = false,
        )
    }

    private val budgets = BudgetsUiState.ready(TestToday, currency, DemoData.budgets, DemoData.categories, entries)

    @Test fun budgets() = capture("04_budgets", tab = TopLevelDestination.BUDGETS) {
        BudgetsScreen(budgets, onSaveBudget = { _, _ -> true }, onRemoveBudget = {}, animate = false)
    }

    @Test fun budgetsDark() = capture("06_budgets_dark", dark = true, tab = TopLevelDestination.BUDGETS) {
        BudgetsScreen(budgets, onSaveBudget = { _, _ -> true }, onRemoveBudget = {}, animate = false)
    }

    @Test fun settingsDark() = capture("07_settings_dark", dark = true, tab = TopLevelDestination.SETTINGS) {
        SettingsScreen(UserPreferences(), {}, {}, {}, {}, {})
    }
}

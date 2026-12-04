package dev.mayurjain.pocketledger.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.mayurjain.pocketledger.core.data.demo.RoomDemoDataSource
import dev.mayurjain.pocketledger.core.data.repository.DataStorePreferencesRepository
import dev.mayurjain.pocketledger.core.data.repository.RoomBackupRepository
import dev.mayurjain.pocketledger.core.data.repository.RoomBudgetRepository
import dev.mayurjain.pocketledger.core.data.repository.RoomLedgerRepository
import dev.mayurjain.pocketledger.core.domain.backup.BackupCodec
import dev.mayurjain.pocketledger.core.domain.backup.BackupRepository
import dev.mayurjain.pocketledger.core.domain.backup.DefaultBackupCodec
import dev.mayurjain.pocketledger.core.domain.repository.BudgetRepository
import dev.mayurjain.pocketledger.core.domain.repository.DemoDataSource
import dev.mayurjain.pocketledger.core.domain.repository.LedgerRepository
import dev.mayurjain.pocketledger.core.domain.repository.PreferencesRepository
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds abstract fun ledger(impl: RoomLedgerRepository): LedgerRepository
    @Binds abstract fun budgets(impl: RoomBudgetRepository): BudgetRepository
    @Binds abstract fun preferences(impl: DataStorePreferencesRepository): PreferencesRepository
    @Binds abstract fun demo(impl: RoomDemoDataSource): DemoDataSource
    @Binds abstract fun backup(impl: RoomBackupRepository): BackupRepository

    companion object {
        @Provides
        @Singleton
        fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }

        /** Injected so "today" can be pinned in tests. */
        @Provides
        fun provideClock(): Clock = Clock.systemDefaultZone()

        @Provides
        fun provideBackupCodec(): BackupCodec = DefaultBackupCodec
    }
}

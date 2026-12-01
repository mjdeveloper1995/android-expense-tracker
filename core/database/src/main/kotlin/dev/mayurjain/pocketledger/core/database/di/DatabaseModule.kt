package dev.mayurjain.pocketledger.core.database.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.mayurjain.pocketledger.core.database.PocketLedgerDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PocketLedgerDatabase =
        Room.databaseBuilder(context, PocketLedgerDatabase::class.java, PocketLedgerDatabase.NAME).build()

    @Provides fun provideCategoryDao(db: PocketLedgerDatabase) = db.categoryDao()
    @Provides fun provideEntryDao(db: PocketLedgerDatabase) = db.entryDao()
    @Provides fun provideBudgetDao(db: PocketLedgerDatabase) = db.budgetDao()
}

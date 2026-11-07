package com.careerassistant.app

import android.content.Context
import androidx.room.Room
import com.careerassistant.core.database.CareerDatabase
import com.careerassistant.core.database.di.DatabaseModule
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/** Every UI test starts from an empty, in-memory database. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CareerDatabase =
        Room.inMemoryDatabaseBuilder(context, CareerDatabase::class.java).build()
}

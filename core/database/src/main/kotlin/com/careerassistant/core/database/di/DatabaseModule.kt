package com.careerassistant.core.database.di

import android.content.Context
import androidx.room.Room
import com.careerassistant.core.database.CareerDatabase
import com.careerassistant.core.database.DatabaseMigrations
import com.careerassistant.core.database.dao.BackupDao
import com.careerassistant.core.database.dao.CoverLetterDao
import com.careerassistant.core.database.dao.InterviewDao
import com.careerassistant.core.database.dao.JobApplicationDao
import com.careerassistant.core.database.dao.JobDescriptionDao
import com.careerassistant.core.database.dao.JobMatchDao
import com.careerassistant.core.database.dao.ResumeDao
import com.careerassistant.core.database.dao.UserProfileDao
import com.careerassistant.core.database.transaction.RoomTransactionRunner
import com.careerassistant.core.database.transaction.TransactionRunner
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provides the on-disk database. UI tests replace this module with an in-memory one. */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CareerDatabase =
        Room.databaseBuilder(context, CareerDatabase::class.java, CareerDatabase.NAME)
            .addMigrations(*DatabaseMigrations.ALL)
            .build()
}

/** DAOs and transactions of whichever [CareerDatabase] is bound. */
@Module
@InstallIn(SingletonComponent::class)
object DaoModule {

    @Provides fun provideUserProfileDao(db: CareerDatabase): UserProfileDao = db.userProfileDao()
    @Provides fun provideResumeDao(db: CareerDatabase): ResumeDao = db.resumeDao()
    @Provides fun provideJobDescriptionDao(db: CareerDatabase): JobDescriptionDao = db.jobDescriptionDao()
    @Provides fun provideJobMatchDao(db: CareerDatabase): JobMatchDao = db.jobMatchDao()
    @Provides fun provideInterviewDao(db: CareerDatabase): InterviewDao = db.interviewDao()
    @Provides fun provideCoverLetterDao(db: CareerDatabase): CoverLetterDao = db.coverLetterDao()
    @Provides fun provideJobApplicationDao(db: CareerDatabase): JobApplicationDao = db.jobApplicationDao()

    @Provides fun provideBackupDao(db: CareerDatabase): BackupDao = db.backupDao()
    @Provides fun provideTransactionRunner(db: CareerDatabase): TransactionRunner = RoomTransactionRunner(db)
}

package com.careerassistant.core.data.di

import com.careerassistant.core.data.backup.OfflineBackupRepository
import com.careerassistant.core.data.pdf.MlKitCvTextRecognizer
import com.careerassistant.core.data.pdf.PdfBoxCvDocumentReader
import com.careerassistant.core.data.repository.DataStoreUserPreferencesRepository
import com.careerassistant.core.data.repository.OfflineApplicationRepository
import com.careerassistant.core.data.repository.OfflineCoverLetterRepository
import com.careerassistant.core.data.repository.OfflineInterviewRepository
import com.careerassistant.core.data.repository.OfflineJobMatchRepository
import com.careerassistant.core.data.repository.OfflineProfileRepository
import com.careerassistant.core.data.repository.OfflineResumeRepository
import com.careerassistant.core.data.repository.OfflineUserDataRepository
import com.careerassistant.core.domain.repository.ApplicationRepository
import com.careerassistant.core.domain.repository.BackupRepository
import com.careerassistant.core.domain.repository.CoverLetterRepository
import com.careerassistant.core.domain.repository.CvDocumentReader
import com.careerassistant.core.domain.repository.CvTextRecognizer
import com.careerassistant.core.domain.repository.InterviewRepository
import com.careerassistant.core.domain.repository.JobMatchRepository
import com.careerassistant.core.domain.repository.ProfileRepository
import com.careerassistant.core.domain.repository.ResumeRepository
import com.careerassistant.core.domain.repository.UserDataRepository
import com.careerassistant.core.domain.repository.UserPreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {

    @Binds
    abstract fun bindProfileRepository(impl: OfflineProfileRepository): ProfileRepository

    @Binds
    abstract fun bindApplicationRepository(impl: OfflineApplicationRepository): ApplicationRepository

    @Binds
    abstract fun bindResumeRepository(impl: OfflineResumeRepository): ResumeRepository

    @Binds
    abstract fun bindCvTextRecognizer(impl: MlKitCvTextRecognizer): CvTextRecognizer

    @Binds
    abstract fun bindCvDocumentReader(impl: PdfBoxCvDocumentReader): CvDocumentReader

    @Binds
    abstract fun bindUserDataRepository(impl: OfflineUserDataRepository): UserDataRepository

    @Binds
    abstract fun bindBackupRepository(impl: OfflineBackupRepository): BackupRepository

    @Binds
    abstract fun bindJobMatchRepository(impl: OfflineJobMatchRepository): JobMatchRepository

    @Binds
    abstract fun bindCoverLetterRepository(impl: OfflineCoverLetterRepository): CoverLetterRepository

    @Binds
    abstract fun bindInterviewRepository(impl: OfflineInterviewRepository): InterviewRepository

    @Binds
    abstract fun bindUserPreferencesRepository(
        impl: DataStoreUserPreferencesRepository,
    ): UserPreferencesRepository
}

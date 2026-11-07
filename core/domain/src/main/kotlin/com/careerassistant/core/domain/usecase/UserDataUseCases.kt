package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.repository.BackupRepository
import com.careerassistant.core.domain.repository.UserDataRepository
import javax.inject.Inject

class SeedSampleDataUseCase @Inject constructor(
    private val repository: UserDataRepository,
) {
    suspend operator fun invoke() = repository.seedSampleDataIfFirstLaunch()
}

class DeleteAllUserDataUseCase @Inject constructor(
    private val repository: UserDataRepository,
) {
    suspend operator fun invoke() = repository.deleteAllUserData()
}

class ExportBackupUseCase @Inject constructor(private val repository: BackupRepository) {
    suspend operator fun invoke(uri: String) = repository.export(uri)
}

class RestoreBackupUseCase @Inject constructor(private val repository: BackupRepository) {
    suspend operator fun invoke(uri: String) = repository.restore(uri)
}

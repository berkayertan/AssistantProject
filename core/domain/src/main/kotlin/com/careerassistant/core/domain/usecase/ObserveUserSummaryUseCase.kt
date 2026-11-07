package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.UserSummary
import com.careerassistant.core.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ObserveUserSummaryUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
) {
    operator fun invoke(): Flow<UserSummary> =
        profileRepository.observeProfile().map(UserProfile::toSummary).distinctUntilChanged()
}

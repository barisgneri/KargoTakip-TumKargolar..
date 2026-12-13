package com.barisproduction.kargo.domain.usecase

import com.barisproduction.kargo.domain.repository.AppConfigRepository

class ShouldShowSwipeHintUseCase(
    private val repository: AppConfigRepository
) {
    operator fun invoke(): Boolean = repository.shouldShowSwipeHint()
}

package com.barisproduction.kargo.domain.usecase

import com.barisproduction.kargo.domain.repository.AppConfigRepository

class MarkSwipeHintDiscoveredUseCase(
    private val repository: AppConfigRepository
) {
    operator fun invoke() = repository.markSwipeHintDiscovered()
}

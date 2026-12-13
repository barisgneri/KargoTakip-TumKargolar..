package com.barisproduction.kargo.domain.usecase

import com.barisproduction.kargo.domain.repository.AppConfigRepository

class RecordSwipeHintShownUseCase(
    private val repository: AppConfigRepository
) {
    operator fun invoke() = repository.recordSwipeHintShown()
}

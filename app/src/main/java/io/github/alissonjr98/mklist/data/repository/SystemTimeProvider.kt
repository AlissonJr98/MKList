package io.github.alissonjr98.mklist.data.repository

import io.github.alissonjr98.mklist.domain.repository.TimeProvider
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun nowEpochMs(): Long = System.currentTimeMillis()
}

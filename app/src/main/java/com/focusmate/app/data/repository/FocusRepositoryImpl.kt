package com.focusmate.app.data.repository

import com.focusmate.app.data.local.FocusSessionDao
import com.focusmate.app.data.local.FocusSessionEntity
import com.focusmate.app.domain.model.FocusSession
import com.focusmate.app.domain.repository.FocusRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FocusRepositoryImpl(
    private val dao: FocusSessionDao
) : FocusRepository {
    override fun observeSessionsSince(startMillis: Long): Flow<List<FocusSession>> {
        return dao.observeSessionsSince(startMillis).map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun recordSession(durationMinutes: Int, modeLabel: String) {
        dao.insertSession(
            FocusSessionEntity(
                durationMinutes = durationMinutes,
                modeLabel = modeLabel,
                completedAtMillis = System.currentTimeMillis()
            )
        )
    }
}

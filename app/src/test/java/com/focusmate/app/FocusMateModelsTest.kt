package com.focusmate.app

import com.focusmate.app.domain.model.MockTestResult
import com.focusmate.app.domain.model.SyllabusSubject
import org.junit.Assert.assertEquals
import org.junit.Test

class FocusMateModelsTest {

    @Test
    fun `syllabus progress handles zero and partial completion`() {
        val empty = SyllabusSubject(name = "OS", completedTopics = 0, totalTopics = 0)
        assertEquals(0f, empty.progress, 0.001f)

        val half = SyllabusSubject(name = "OS", completedTopics = 6, totalTopics = 12)
        assertEquals(0.5f, half.progress, 0.001f)
    }

    @Test
    fun `mock test percentage calculates and clamps correctly`() {
        val normal = MockTestResult(title = "GATE Mock 1", score = 68.5, maxScore = 100.0)
        assertEquals(68, normal.percentage)

        val zeroMax = MockTestResult(title = "Empty", score = 10.0, maxScore = 0.0)
        assertEquals(0, zeroMax.percentage)
    }
}

package com.skillpulse.app.ui.screens.studyplan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.skillpulse.app.data.model.EnrolledSkillProgress
import com.skillpulse.app.data.model.Skill
import com.skillpulse.app.data.model.StudyItemType
import com.skillpulse.app.data.model.StudySession
import com.skillpulse.app.data.repository.SkillRepository
import com.skillpulse.app.data.repository.StudyPlanRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

data class StudySelectableItem(
    val id: String,
    val title: String,
    val type: StudyItemType,
    val durationMinutes: Int,
    val isNextRecommended: Boolean
)

data class StudyPlanUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val sessionsByDate: Map<LocalDate, List<StudySession>> = emptyMap(),
    val allSkills: List<Skill> = emptyList(),
    val enrolledProgress: Map<String, EnrolledSkillProgress> = emptyMap(),
    val infoMessage: String? = null
)

class StudyPlanViewModel(
    private val studyPlanRepository: StudyPlanRepository,
    private val skillRepository: SkillRepository
) : ViewModel() {

    private val currentMonth = MutableStateFlow(YearMonth.now())
    private val infoMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<StudyPlanUiState> = combine(
        currentMonth,
        studyPlanRepository.sessions,
        skillRepository.skills,
        skillRepository.enrolledProgress,
        infoMessage
    ) { month, sessions, skills, progress, message ->
        val filtered = sessions
            .filter { YearMonth.from(it.date) == month }
            .groupBy { it.date }
            .toSortedMap()

        StudyPlanUiState(
            currentMonth = month,
            sessionsByDate = filtered,
            allSkills = skills,
            enrolledProgress = progress,
            infoMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudyPlanUiState()
    )

    fun previousMonth() {
        currentMonth.update { it.minusMonths(1) }
    }

    fun nextMonth() {
        currentMonth.update { it.plusMonths(1) }
    }

    fun selectableItemsForSkill(skill: Skill): List<StudySelectableItem> {
        val completedLessons = uiState.value.enrolledProgress[skill.id]?.completedLessonIds.orEmpty()
        val nextLessonId = skill.lessons.firstOrNull { it.id !in completedLessons }?.id

        val lessonItems = skill.lessons.map { lesson ->
            StudySelectableItem(
                id = lesson.id,
                title = lesson.title,
                type = StudyItemType.Lesson,
                durationMinutes = lesson.durationMinutes,
                isNextRecommended = lesson.id == nextLessonId
            )
        }
        val exerciseItems = skill.exercises
            .filter { ex -> ex.requiredLessonIds.all { it in completedLessons } }
            .map { ex ->
                StudySelectableItem(
                    id = ex.id,
                    title = ex.title,
                    type = StudyItemType.Exercise,
                    durationMinutes = ex.durationMinutes,
                    isNextRecommended = false
                )
            }
        return lessonItems + exerciseItems
    }

    fun addSession(
        skill: Skill,
        item: StudySelectableItem,
        date: LocalDate,
        time: LocalTime
    ) {
        viewModelScope.launch {
            studyPlanRepository.addSession(
                skillId = skill.id,
                itemId = item.id,
                itemTitle = item.title,
                itemType = item.type,
                durationMinutes = item.durationMinutes,
                date = date,
                time = time
            )
            currentMonth.value = YearMonth.from(date)
            infoMessage.value = "Scheduled ${skill.title} on $date at ${time.toString().take(5)}."
        }
    }

    fun updateSession(
        sessionId: String,
        skill: Skill,
        item: StudySelectableItem,
        date: LocalDate,
        time: LocalTime
    ) {
        viewModelScope.launch {
            studyPlanRepository.updateSession(
                sessionId = sessionId,
                skillId = skill.id,
                itemId = item.id,
                itemTitle = item.title,
                itemType = item.type,
                durationMinutes = item.durationMinutes,
                date = date,
                time = time
            )
            currentMonth.value = YearMonth.from(date)
            infoMessage.value = "Study session updated."
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            studyPlanRepository.deleteSession(sessionId)
            infoMessage.value = "Study session removed."
        }
    }

    fun clearMessage() {
        infoMessage.value = null
    }

    companion object {
        fun factory(
            studyPlanRepository: StudyPlanRepository,
            skillRepository: SkillRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                StudyPlanViewModel(studyPlanRepository, skillRepository) as T
        }
    }
}

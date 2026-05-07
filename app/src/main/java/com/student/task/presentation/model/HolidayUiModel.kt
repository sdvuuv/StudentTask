package com.student.task.presentation.model

import com.student.task.domain.model.Holiday

data class HolidayUiModel(
    val holiday: Holiday,
    val isExpanded: Boolean = false,
    val isFavorite: Boolean = false
)

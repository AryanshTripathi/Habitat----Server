package com.habitat.server.dto;

import com.habitat.server.model.Habit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;

public record HabitRequest(
    @Size(max = 255) String name,
    @Size(max = 255) String description,
    @Size(max = 255) String notes,
    @Size(max = 255) String icon,
    Habit.Color color,
    @Size(max = 255) String unitLabel,
    Habit.FrequencyType frequencyType,
    boolean reminderEnabled,
    boolean isActive,
    @Size(max = 50) List<@Size(max = 100) String> tags,
    @Size(max = 50) @Valid List<HabitScheduleRequest> habitSchedule
) {}

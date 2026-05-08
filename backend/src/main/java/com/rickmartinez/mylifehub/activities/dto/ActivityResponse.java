package com.rickmartinez.mylifehub.activities.dto;

import com.rickmartinez.mylifehub.activities.ActivityCategory;
import com.rickmartinez.mylifehub.activities.ActivityPriority;
import com.rickmartinez.mylifehub.activities.ActivityStatus;
import com.rickmartinez.mylifehub.activities.EnergyLevel;
import com.rickmartinez.mylifehub.activities.RecurrencePattern;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record ActivityResponse(
        Long id,
        String title,
        String description,
        ActivityCategory category,
        ActivityPriority priority,
        ActivityStatus status,
        LocalDate scheduledDate,
        LocalTime scheduledTime,
        RecurrencePattern recurrencePattern,
        LocalDate recurrenceEndDate,
        Integer estimatedMinutes,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        Long actualMinutes,
        EnergyLevel energyLevel,
        Long projectId,
        boolean isTemplate,
        int stepCount,
        int completedStepCount,
        String icon,
        Long userId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
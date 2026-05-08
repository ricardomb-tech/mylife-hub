package com.rickmartinez.mylifehub.activities.dto;

import com.rickmartinez.mylifehub.activities.ActivityCategory;
import com.rickmartinez.mylifehub.activities.ActivityPriority;
import com.rickmartinez.mylifehub.activities.ActivityStatus;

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
        boolean recurring,
        Long userId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}

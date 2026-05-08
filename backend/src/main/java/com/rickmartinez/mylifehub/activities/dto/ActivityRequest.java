package com.rickmartinez.mylifehub.activities.dto;

import com.rickmartinez.mylifehub.activities.ActivityCategory;
import com.rickmartinez.mylifehub.activities.ActivityPriority;
import com.rickmartinez.mylifehub.activities.ActivityStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public record ActivityRequest(
        @NotBlank String title,
        String description,
        @NotNull ActivityCategory category,
        @NotNull ActivityPriority priority,
        ActivityStatus status,
        LocalDate scheduledDate,
        LocalTime scheduledTime,
        boolean recurring
) {}

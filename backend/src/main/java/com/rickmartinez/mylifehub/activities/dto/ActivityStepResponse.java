package com.rickmartinez.mylifehub.activities.dto;

import java.time.LocalDateTime;

public record ActivityStepResponse(
        Long id,
        String description,
        boolean completed,
        int position,
        LocalDateTime completedAt,
        LocalDateTime createdAt
) {}
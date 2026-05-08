package com.rickmartinez.mylifehub.activities.dto;

import com.rickmartinez.mylifehub.activities.ActivityStatus;

import java.time.LocalDateTime;

public record ActivityLogResponse(
        Long id,
        ActivityStatus fromStatus,
        ActivityStatus toStatus,
        String note,
        LocalDateTime createdAt
) {}
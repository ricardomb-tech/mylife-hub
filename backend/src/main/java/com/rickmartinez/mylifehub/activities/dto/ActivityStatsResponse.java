package com.rickmartinez.mylifehub.activities.dto;

public record ActivityStatsResponse(
        long totalPending,
        long totalInProgress,
        long totalDone,
        long completedThisWeek,
        long createdThisWeek
) {}

package com.rickmartinez.mylifehub.activities.dto;

public record ActivityStatsResponse(
        long totalPending,
        long totalInProgress,
        long totalDone,
        long completedThisWeek,
        long createdThisWeek,
        Long avgCompletionMinutes,
        double weeklyCompletionRate,
        int currentStreak,
        int longestStreak
) {}
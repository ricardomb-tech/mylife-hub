package com.rickmartinez.mylifehub.activities;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface ActivityRepository extends JpaRepository<Activity, Long> {

    // --- Main list queries (exclude templates) ---
    Page<Activity> findByUserIdAndIsTemplateFalse(Long userId, Pageable pageable);

    Page<Activity> findByUserIdAndStatusAndIsTemplateFalse(Long userId, ActivityStatus status, Pageable pageable);

    Page<Activity> findByUserIdAndCategoryAndIsTemplateFalse(Long userId, ActivityCategory category, Pageable pageable);

    List<Activity> findByUserIdAndScheduledDateAndIsTemplateFalse(Long userId, LocalDate date);

    // --- Templates ---
    List<Activity> findByUserIdAndIsTemplateTrueOrderByCreatedAtDesc(Long userId);

    // --- Counts (exclude templates) ---
    long countByUserIdAndStatusAndIsTemplateFalse(Long userId, ActivityStatus status);

    @Query("SELECT COUNT(a) FROM Activity a WHERE a.user.id = :userId AND a.isTemplate = false " +
           "AND a.status = 'DONE' AND a.updatedAt >= :startOfWeek")
    long countCompletedThisWeek(@Param("userId") Long userId,
                                @Param("startOfWeek") LocalDateTime startOfWeek);

    @Query("SELECT COUNT(a) FROM Activity a WHERE a.user.id = :userId AND a.isTemplate = false " +
           "AND a.createdAt >= :startOfWeek")
    long countCreatedThisWeek(@Param("userId") Long userId,
                              @Param("startOfWeek") LocalDateTime startOfWeek);

    // --- Time tracking ---
    @Query("SELECT a FROM Activity a WHERE a.user.id = :userId AND a.isTemplate = false " +
           "AND a.status = 'DONE' AND a.startedAt IS NOT NULL AND a.completedAt IS NOT NULL")
    List<Activity> findCompletedWithTimeTracking(@Param("userId") Long userId);

    // --- Streaks: distinct dates of completed activities (native for DATE cast) ---
    @Query(value = "SELECT DISTINCT DATE(completed_at) FROM activities " +
                   "WHERE user_id = :userId AND status = 'DONE' AND completed_at IS NOT NULL " +
                   "AND is_template = false ORDER BY 1 DESC",
           nativeQuery = true)
    List<java.sql.Date> findDistinctCompletionDates(@Param("userId") Long userId);

    // --- Heatmap: completions grouped by day ---
    @Query(value = "SELECT DATE(completed_at) as date, COUNT(*) as count FROM activities " +
                   "WHERE user_id = :userId AND status = 'DONE' AND is_template = false " +
                   "AND completed_at >= :since " +
                   "GROUP BY DATE(completed_at) ORDER BY 1",
           nativeQuery = true)
    List<Object[]> findHeatmapData(@Param("userId") Long userId,
                                   @Param("since") LocalDateTime since);

    // --- Daily notifications: all non-template activities for a given date, with user eagerly loaded ---
    @Query("SELECT a FROM Activity a JOIN FETCH a.user WHERE a.scheduledDate = :date AND a.isTemplate = false ORDER BY a.user.id, a.scheduledTime")
    List<Activity> findAllByScheduledDateWithUser(@Param("date") LocalDate date);
}
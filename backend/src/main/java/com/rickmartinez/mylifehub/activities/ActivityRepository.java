package com.rickmartinez.mylifehub.activities;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ActivityRepository extends JpaRepository<Activity, Long> {

    Page<Activity> findByUserId(Long userId, Pageable pageable);

    Page<Activity> findByUserIdAndStatus(Long userId, ActivityStatus status, Pageable pageable);

    Page<Activity> findByUserIdAndCategory(Long userId, ActivityCategory category, Pageable pageable);

    List<Activity> findByUserIdAndScheduledDate(Long userId, LocalDate date);

    long countByUserIdAndStatus(Long userId, ActivityStatus status);

    @Query("SELECT COUNT(a) FROM Activity a WHERE a.user.id = :userId " +
           "AND a.status = 'DONE' AND a.updatedAt >= :startOfWeek")
    long countCompletedThisWeek(@Param("userId") Long userId,
                                @Param("startOfWeek") java.time.LocalDateTime startOfWeek);

    @Query("SELECT COUNT(a) FROM Activity a WHERE a.user.id = :userId " +
           "AND a.createdAt >= :startOfWeek")
    long countCreatedThisWeek(@Param("userId") Long userId,
                              @Param("startOfWeek") java.time.LocalDateTime startOfWeek);
}

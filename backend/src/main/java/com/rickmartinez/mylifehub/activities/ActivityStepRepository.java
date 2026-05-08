package com.rickmartinez.mylifehub.activities;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ActivityStepRepository extends JpaRepository<ActivityStep, Long> {

    List<ActivityStep> findByActivityIdOrderByPosition(Long activityId);

    Optional<ActivityStep> findByIdAndActivityId(Long id, Long activityId);

    int countByActivityId(Long activityId);
}
package com.rickmartinez.mylifehub.activities;

import com.rickmartinez.mylifehub.activities.dto.ActivityRequest;
import com.rickmartinez.mylifehub.activities.dto.ActivityResponse;
import com.rickmartinez.mylifehub.activities.dto.ActivityStepResponse;
import com.rickmartinez.mylifehub.user.User;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-05-08T15:33:42-0500",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.10 (JetBrains s.r.o.)"
)
@Component
public class ActivityMapperImpl implements ActivityMapper {

    @Override
    public Activity toEntity(ActivityRequest request) {
        if ( request == null ) {
            return null;
        }

        Activity activity = new Activity();

        activity.setTitle( request.title() );
        activity.setDescription( request.description() );
        activity.setCategory( request.category() );
        activity.setPriority( request.priority() );
        activity.setScheduledDate( request.scheduledDate() );
        activity.setScheduledTime( request.scheduledTime() );
        activity.setRecurrenceEndDate( request.recurrenceEndDate() );
        activity.setEstimatedMinutes( request.estimatedMinutes() );
        activity.setEnergyLevel( request.energyLevel() );
        activity.setProjectId( request.projectId() );
        activity.setIcon( request.icon() );

        activity.setStatus( request.status() != null ? request.status() : com.rickmartinez.mylifehub.activities.ActivityStatus.PENDING );
        activity.setRecurrencePattern( request.recurrencePattern() != null ? request.recurrencePattern() : com.rickmartinez.mylifehub.activities.RecurrencePattern.NONE );

        return activity;
    }

    @Override
    public ActivityResponse toResponse(Activity activity) {
        if ( activity == null ) {
            return null;
        }

        Long userId = null;
        Long id = null;
        String title = null;
        String description = null;
        ActivityCategory category = null;
        ActivityPriority priority = null;
        ActivityStatus status = null;
        LocalDate scheduledDate = null;
        LocalTime scheduledTime = null;
        RecurrencePattern recurrencePattern = null;
        LocalDate recurrenceEndDate = null;
        Integer estimatedMinutes = null;
        LocalDateTime startedAt = null;
        LocalDateTime completedAt = null;
        EnergyLevel energyLevel = null;
        Long projectId = null;
        int stepCount = 0;
        int completedStepCount = 0;
        String icon = null;
        LocalDateTime createdAt = null;
        LocalDateTime updatedAt = null;

        userId = activityUserId( activity );
        id = activity.getId();
        title = activity.getTitle();
        description = activity.getDescription();
        category = activity.getCategory();
        priority = activity.getPriority();
        status = activity.getStatus();
        scheduledDate = activity.getScheduledDate();
        scheduledTime = activity.getScheduledTime();
        recurrencePattern = activity.getRecurrencePattern();
        recurrenceEndDate = activity.getRecurrenceEndDate();
        estimatedMinutes = activity.getEstimatedMinutes();
        startedAt = activity.getStartedAt();
        completedAt = activity.getCompletedAt();
        energyLevel = activity.getEnergyLevel();
        projectId = activity.getProjectId();
        stepCount = activity.getStepCount();
        completedStepCount = activity.getCompletedStepCount();
        icon = activity.getIcon();
        createdAt = activity.getCreatedAt();
        updatedAt = activity.getUpdatedAt();

        Long actualMinutes = computeActualMinutes(activity);
        boolean isTemplate = false;

        ActivityResponse activityResponse = new ActivityResponse( id, title, description, category, priority, status, scheduledDate, scheduledTime, recurrencePattern, recurrenceEndDate, estimatedMinutes, startedAt, completedAt, actualMinutes, energyLevel, projectId, isTemplate, stepCount, completedStepCount, icon, userId, createdAt, updatedAt );

        return activityResponse;
    }

    @Override
    public void updateEntityFromRequest(ActivityRequest request, Activity activity) {
        if ( request == null ) {
            return;
        }

        activity.setTitle( request.title() );
        activity.setDescription( request.description() );
        activity.setCategory( request.category() );
        activity.setPriority( request.priority() );
        activity.setScheduledDate( request.scheduledDate() );
        activity.setScheduledTime( request.scheduledTime() );
        activity.setRecurrenceEndDate( request.recurrenceEndDate() );
        activity.setEstimatedMinutes( request.estimatedMinutes() );
        activity.setEnergyLevel( request.energyLevel() );
        activity.setProjectId( request.projectId() );
        activity.setIcon( request.icon() );

        activity.setStatus( request.status() != null ? request.status() : activity.getStatus() );
        activity.setRecurrencePattern( request.recurrencePattern() != null ? request.recurrencePattern() : activity.getRecurrencePattern() );
    }

    @Override
    public ActivityStepResponse toStepResponse(ActivityStep step) {
        if ( step == null ) {
            return null;
        }

        Long id = null;
        String description = null;
        boolean completed = false;
        int position = 0;
        LocalDateTime completedAt = null;
        LocalDateTime createdAt = null;

        id = step.getId();
        description = step.getDescription();
        completed = step.isCompleted();
        position = step.getPosition();
        completedAt = step.getCompletedAt();
        createdAt = step.getCreatedAt();

        ActivityStepResponse activityStepResponse = new ActivityStepResponse( id, description, completed, position, completedAt, createdAt );

        return activityStepResponse;
    }

    private Long activityUserId(Activity activity) {
        if ( activity == null ) {
            return null;
        }
        User user = activity.getUser();
        if ( user == null ) {
            return null;
        }
        Long id = user.getId();
        if ( id == null ) {
            return null;
        }
        return id;
    }
}

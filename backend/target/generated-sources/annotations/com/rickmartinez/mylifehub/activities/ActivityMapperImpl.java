package com.rickmartinez.mylifehub.activities;

import com.rickmartinez.mylifehub.activities.dto.ActivityRequest;
import com.rickmartinez.mylifehub.activities.dto.ActivityResponse;
import com.rickmartinez.mylifehub.user.User;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-05-07T23:36:33-0500",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.10 (Eclipse Adoptium)"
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
        activity.setRecurring( request.recurring() );

        activity.setStatus( request.status() != null ? request.status() : com.rickmartinez.mylifehub.activities.ActivityStatus.PENDING );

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
        boolean recurring = false;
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
        recurring = activity.isRecurring();
        createdAt = activity.getCreatedAt();
        updatedAt = activity.getUpdatedAt();

        ActivityResponse activityResponse = new ActivityResponse( id, title, description, category, priority, status, scheduledDate, scheduledTime, recurring, userId, createdAt, updatedAt );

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
        activity.setRecurring( request.recurring() );

        activity.setStatus( request.status() != null ? request.status() : activity.getStatus() );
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

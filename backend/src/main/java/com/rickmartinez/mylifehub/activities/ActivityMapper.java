package com.rickmartinez.mylifehub.activities;

import com.rickmartinez.mylifehub.activities.dto.ActivityRequest;
import com.rickmartinez.mylifehub.activities.dto.ActivityResponse;
import com.rickmartinez.mylifehub.activities.dto.ActivityStepResponse;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface ActivityMapper {

    @BeanMapping(builder = @Builder(disableBuilder = true))
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "startedAt", ignore = true)
    @Mapping(target = "completedAt", ignore = true)
    @Mapping(target = "steps", ignore = true)
    @Mapping(target = "stepCount", ignore = true)
    @Mapping(target = "completedStepCount", ignore = true)
    @Mapping(target = "status", expression = "java(request.status() != null ? request.status() : com.rickmartinez.mylifehub.activities.ActivityStatus.PENDING)")
    @Mapping(target = "recurrencePattern", expression = "java(request.recurrencePattern() != null ? request.recurrencePattern() : com.rickmartinez.mylifehub.activities.RecurrencePattern.NONE)")
    Activity toEntity(ActivityRequest request);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "actualMinutes", expression = "java(computeActualMinutes(activity))")
    ActivityResponse toResponse(Activity activity);

    @BeanMapping(builder = @Builder(disableBuilder = true))
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "startedAt", ignore = true)
    @Mapping(target = "completedAt", ignore = true)
    @Mapping(target = "steps", ignore = true)
    @Mapping(target = "stepCount", ignore = true)
    @Mapping(target = "completedStepCount", ignore = true)
    @Mapping(target = "status", expression = "java(request.status() != null ? request.status() : activity.getStatus())")
    @Mapping(target = "recurrencePattern", expression = "java(request.recurrencePattern() != null ? request.recurrencePattern() : activity.getRecurrencePattern())")
    void updateEntityFromRequest(ActivityRequest request, @MappingTarget Activity activity);

    @Mapping(target = "id", source = "id")
    ActivityStepResponse toStepResponse(ActivityStep step);

    default Long computeActualMinutes(Activity activity) {
        if (activity.getStartedAt() == null || activity.getCompletedAt() == null) return null;
        return java.time.Duration.between(activity.getStartedAt(), activity.getCompletedAt()).toMinutes();
    }
}
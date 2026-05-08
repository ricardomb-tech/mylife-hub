package com.rickmartinez.mylifehub.activities;

import com.rickmartinez.mylifehub.activities.dto.ActivityRequest;
import com.rickmartinez.mylifehub.activities.dto.ActivityResponse;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface ActivityMapper {

    @BeanMapping(builder = @Builder(disableBuilder = true))
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "status", expression = "java(request.status() != null ? request.status() : com.rickmartinez.mylifehub.activities.ActivityStatus.PENDING)")
    Activity toEntity(ActivityRequest request);

    @Mapping(target = "userId", source = "user.id")
    ActivityResponse toResponse(Activity activity);

    @BeanMapping(builder = @Builder(disableBuilder = true))
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "status", expression = "java(request.status() != null ? request.status() : activity.getStatus())")
    void updateEntityFromRequest(ActivityRequest request, @MappingTarget Activity activity);
}

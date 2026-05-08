package com.rickmartinez.mylifehub.activities;

import com.rickmartinez.mylifehub.activities.dto.ActivityRequest;
import com.rickmartinez.mylifehub.activities.dto.ActivityResponse;
import com.rickmartinez.mylifehub.activities.dto.ActivityStatsResponse;
import com.rickmartinez.mylifehub.common.dto.ApiResponse;
import com.rickmartinez.mylifehub.user.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/activities")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Activities", description = "Activity management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class ActivityController {

    private final ActivityService activityService;

    @GetMapping
    @Operation(summary = "Get all activities with optional filters")
    public ResponseEntity<ApiResponse<Page<ActivityResponse>>> findAll(
            @AuthenticationPrincipal User currentUser,
            @RequestParam(required = false) ActivityStatus status,
            @RequestParam(required = false) ActivityCategory category,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<ActivityResponse> activities = activityService.findAll(
                currentUser.getId(), status, category, pageable);
        return ResponseEntity.ok(ApiResponse.success(activities));
    }

    @PostMapping
    @Operation(summary = "Create a new activity")
    public ResponseEntity<ApiResponse<ActivityResponse>> create(
            @AuthenticationPrincipal User currentUser,
            @RequestBody @Valid ActivityRequest request) {
        ActivityResponse created = activityService.create(currentUser.getId(), request);
        return ResponseEntity.ok(ApiResponse.success(created, "Activity created successfully"));
    }

    @GetMapping("/today")
    @Operation(summary = "Get today's activities")
    public ResponseEntity<ApiResponse<List<ActivityResponse>>> findToday(
            @AuthenticationPrincipal User currentUser) {
        List<ActivityResponse> activities = activityService.findToday(currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success(activities));
    }

    @GetMapping("/stats")
    @Operation(summary = "Get activity statistics")
    public ResponseEntity<ApiResponse<ActivityStatsResponse>> getStats(
            @AuthenticationPrincipal User currentUser) {
        ActivityStatsResponse stats = activityService.getStats(currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success(stats));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get activity by ID")
    public ResponseEntity<ApiResponse<ActivityResponse>> findById(
            @AuthenticationPrincipal User currentUser,
            @PathVariable Long id) {
        ActivityResponse activity = activityService.findById(currentUser.getId(), id);
        return ResponseEntity.ok(ApiResponse.success(activity));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an activity")
    public ResponseEntity<ApiResponse<ActivityResponse>> update(
            @AuthenticationPrincipal User currentUser,
            @PathVariable Long id,
            @RequestBody @Valid ActivityRequest request) {
        ActivityResponse updated = activityService.update(currentUser.getId(), id, request);
        return ResponseEntity.ok(ApiResponse.success(updated, "Activity updated successfully"));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an activity")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal User currentUser,
            @PathVariable Long id) {
        activityService.delete(currentUser.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update activity status")
    public ResponseEntity<ApiResponse<ActivityResponse>> updateStatus(
            @AuthenticationPrincipal User currentUser,
            @PathVariable Long id,
            @RequestBody ActivityStatus status) {
        ActivityResponse updated = activityService.updateStatus(currentUser.getId(), id, status);
        return ResponseEntity.ok(ApiResponse.success(updated, "Status updated successfully"));
    }
}

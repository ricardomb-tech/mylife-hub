package com.rickmartinez.mylifehub.activities;

import com.rickmartinez.mylifehub.activities.dto.*;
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
    @Operation(summary = "Get all activities (excludes templates)")
    public ResponseEntity<ApiResponse<Page<ActivityResponse>>> findAll(
            @AuthenticationPrincipal User currentUser,
            @RequestParam(required = false) ActivityStatus status,
            @RequestParam(required = false) ActivityCategory category,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
                activityService.findAll(currentUser.getId(), status, category, pageable)));
    }

    @PostMapping
    @Operation(summary = "Create a new activity")
    public ResponseEntity<ApiResponse<ActivityResponse>> create(
            @AuthenticationPrincipal User currentUser,
            @RequestBody @Valid ActivityRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                activityService.create(currentUser.getId(), request), "Activity created successfully"));
    }

    @GetMapping("/today")
    @Operation(summary = "Get today's activities")
    public ResponseEntity<ApiResponse<List<ActivityResponse>>> findToday(
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.success(activityService.findToday(currentUser.getId())));
    }

    @GetMapping("/stats")
    @Operation(summary = "Get activity statistics with streaks")
    public ResponseEntity<ApiResponse<ActivityStatsResponse>> getStats(
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.success(activityService.getStats(currentUser.getId())));
    }

    @GetMapping("/heatmap")
    @Operation(summary = "Get completion heatmap for last N days (default 90)")
    public ResponseEntity<ApiResponse<List<HeatmapEntry>>> getHeatmap(
            @AuthenticationPrincipal User currentUser,
            @RequestParam(defaultValue = "90") int days) {
        return ResponseEntity.ok(ApiResponse.success(
                activityService.getHeatmap(currentUser.getId(), Math.min(days, 365))));
    }

    @GetMapping("/templates")
    @Operation(summary = "Get all activity templates")
    public ResponseEntity<ApiResponse<List<ActivityResponse>>> findTemplates(
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.success(activityService.findTemplates(currentUser.getId())));
    }

    @PostMapping("/templates/{id}/use")
    @Operation(summary = "Create an activity from a template")
    public ResponseEntity<ApiResponse<ActivityResponse>> createFromTemplate(
            @AuthenticationPrincipal User currentUser,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(
                activityService.createFromTemplate(currentUser.getId(), id), "Activity created from template"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get activity by ID")
    public ResponseEntity<ApiResponse<ActivityResponse>> findById(
            @AuthenticationPrincipal User currentUser,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(activityService.findById(currentUser.getId(), id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an activity")
    public ResponseEntity<ApiResponse<ActivityResponse>> update(
            @AuthenticationPrincipal User currentUser,
            @PathVariable Long id,
            @RequestBody @Valid ActivityRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                activityService.update(currentUser.getId(), id, request), "Activity updated successfully"));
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
    @Operation(summary = "Update activity status (with optional note and energy level)")
    public ResponseEntity<ApiResponse<ActivityResponse>> updateStatus(
            @AuthenticationPrincipal User currentUser,
            @PathVariable Long id,
            @RequestBody StatusUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                activityService.updateStatus(currentUser.getId(), id,
                        request.status(), request.note(), request.energyLevel()),
                "Status updated successfully"));
    }

    @GetMapping("/{id}/log")
    @Operation(summary = "Get activity audit log")
    public ResponseEntity<ApiResponse<List<ActivityLogResponse>>> getLog(
            @AuthenticationPrincipal User currentUser,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(
                activityService.getLog(currentUser.getId(), id)));
    }

    @GetMapping("/{id}/steps")
    @Operation(summary = "Get steps for an activity")
    public ResponseEntity<ApiResponse<List<ActivityStepResponse>>> getSteps(
            @AuthenticationPrincipal User currentUser,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(activityService.getSteps(currentUser.getId(), id)));
    }

    @PostMapping("/{id}/steps")
    @Operation(summary = "Add a step to an activity")
    public ResponseEntity<ApiResponse<ActivityStepResponse>> addStep(
            @AuthenticationPrincipal User currentUser,
            @PathVariable Long id,
            @RequestBody @Valid ActivityStepRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                activityService.addStep(currentUser.getId(), id, request), "Step added"));
    }

    @PatchMapping("/{id}/steps/{stepId}/toggle")
    @Operation(summary = "Toggle step completion")
    public ResponseEntity<ApiResponse<ActivityStepResponse>> toggleStep(
            @AuthenticationPrincipal User currentUser,
            @PathVariable Long id,
            @PathVariable Long stepId) {
        return ResponseEntity.ok(ApiResponse.success(
                activityService.toggleStep(currentUser.getId(), id, stepId)));
    }

    @DeleteMapping("/{id}/steps/{stepId}")
    @Operation(summary = "Delete a step")
    public ResponseEntity<Void> deleteStep(
            @AuthenticationPrincipal User currentUser,
            @PathVariable Long id,
            @PathVariable Long stepId) {
        activityService.deleteStep(currentUser.getId(), id, stepId);
        return ResponseEntity.noContent().build();
    }

    private record StatusUpdateRequest(ActivityStatus status, String note, EnergyLevel energyLevel) {}
}
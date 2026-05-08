package com.rickmartinez.mylifehub.activities;

import com.rickmartinez.mylifehub.activities.dto.ActivityRequest;
import com.rickmartinez.mylifehub.activities.dto.ActivityResponse;
import com.rickmartinez.mylifehub.activities.dto.ActivityStatsResponse;
import com.rickmartinez.mylifehub.common.exception.ResourceNotFoundException;
import com.rickmartinez.mylifehub.user.User;
import com.rickmartinez.mylifehub.user.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final UserService userService;
    private final ActivityMapper activityMapper;

    @Transactional(readOnly = true)
    public Page<ActivityResponse> findAll(Long userId, ActivityStatus status,
                                          ActivityCategory category, Pageable pageable) {
        if (status != null) {
            return activityRepository.findByUserIdAndStatus(userId, status, pageable)
                    .map(activityMapper::toResponse);
        }
        if (category != null) {
            return activityRepository.findByUserIdAndCategory(userId, category, pageable)
                    .map(activityMapper::toResponse);
        }
        return activityRepository.findByUserId(userId, pageable)
                .map(activityMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public ActivityResponse findById(Long userId, Long id) {
        Activity activity = findActivityForUser(userId, id);
        return activityMapper.toResponse(activity);
    }

    @Transactional
    public ActivityResponse create(Long userId, ActivityRequest request) {
        User user = userService.findById(userId);

        Activity activity = activityMapper.toEntity(request);
        activity.setUser(user);
        activityRepository.save(activity);

        log.info("Created activity '{}' for user {}", activity.getTitle(), userId);
        return activityMapper.toResponse(activity);
    }

    @Transactional
    public ActivityResponse update(Long userId, Long id, ActivityRequest request) {
        Activity activity = findActivityForUser(userId, id);
        activityMapper.updateEntityFromRequest(request, activity);
        activityRepository.save(activity);

        log.info("Updated activity {} for user {}", id, userId);
        return activityMapper.toResponse(activity);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Activity activity = findActivityForUser(userId, id);
        activityRepository.delete(activity);
        log.info("Deleted activity {} for user {}", id, userId);
    }

    @Transactional
    public ActivityResponse updateStatus(Long userId, Long id, ActivityStatus status) {
        Activity activity = findActivityForUser(userId, id);
        activity.setStatus(status);
        activityRepository.save(activity);

        log.info("Updated status of activity {} to {} for user {}", id, status, userId);
        return activityMapper.toResponse(activity);
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> findToday(Long userId) {
        return activityRepository.findByUserIdAndScheduledDate(userId, LocalDate.now())
                .stream()
                .map(activityMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ActivityStatsResponse getStats(Long userId) {
        long pending = activityRepository.countByUserIdAndStatus(userId, ActivityStatus.PENDING);
        long inProgress = activityRepository.countByUserIdAndStatus(userId, ActivityStatus.IN_PROGRESS);
        long done = activityRepository.countByUserIdAndStatus(userId, ActivityStatus.DONE);

        LocalDateTime startOfWeek = LocalDate.now()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .atStartOfDay();

        long completedThisWeek = activityRepository.countCompletedThisWeek(userId, startOfWeek);
        long createdThisWeek = activityRepository.countCreatedThisWeek(userId, startOfWeek);

        return new ActivityStatsResponse(pending, inProgress, done, completedThisWeek, createdThisWeek);
    }

    private Activity findActivityForUser(Long userId, Long activityId) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new ResourceNotFoundException(activityId));
        if (!activity.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException(activityId);
        }
        return activity;
    }
}

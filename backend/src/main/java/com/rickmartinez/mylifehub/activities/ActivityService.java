package com.rickmartinez.mylifehub.activities;

import com.rickmartinez.mylifehub.activities.dto.*;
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
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final ActivityLogRepository activityLogRepository;
    private final ActivityStepRepository activityStepRepository;
    private final UserService userService;
    private final ActivityMapper activityMapper;

    // ── CRUD ────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<ActivityResponse> findAll(Long userId, ActivityStatus status,
                                          ActivityCategory category, Pageable pageable) {
        if (status != null) {
            return activityRepository.findByUserIdAndStatusAndIsTemplateFalse(userId, status, pageable)
                    .map(activityMapper::toResponse);
        }
        if (category != null) {
            return activityRepository.findByUserIdAndCategoryAndIsTemplateFalse(userId, category, pageable)
                    .map(activityMapper::toResponse);
        }
        return activityRepository.findByUserIdAndIsTemplateFalse(userId, pageable)
                .map(activityMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public ActivityResponse findById(Long userId, Long id) {
        return activityMapper.toResponse(findActivityForUser(userId, id));
    }

    @Transactional
    public ActivityResponse create(Long userId, ActivityRequest request) {
        User user = userService.findById(userId);
        Activity activity = activityMapper.toEntity(request);
        activity.setUser(user);
        activityRepository.save(activity);

        createLog(activity, userId, null, activity.getStatus(), null);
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
        activityRepository.delete(findActivityForUser(userId, id));
        log.info("Deleted activity {} for user {}", id, userId);
    }

    // ── STATUS UPDATE (with time tracking + log + next recurrence) ──────────

    @Transactional
    public ActivityResponse updateStatus(Long userId, Long id, ActivityStatus newStatus,
                                         String note, EnergyLevel energyLevel) {
        Activity activity = findActivityForUser(userId, id);
        ActivityStatus previousStatus = activity.getStatus();

        if (newStatus == ActivityStatus.IN_PROGRESS && activity.getStartedAt() == null) {
            activity.setStartedAt(LocalDateTime.now());
        }
        if (newStatus == ActivityStatus.DONE) {
            activity.setCompletedAt(LocalDateTime.now());
            if (activity.getStartedAt() == null) activity.setStartedAt(activity.getCompletedAt());
            if (energyLevel != null) activity.setEnergyLevel(energyLevel);
        }

        activity.setStatus(newStatus);
        activityRepository.save(activity);
        createLog(activity, userId, previousStatus, newStatus, note);

        if (newStatus == ActivityStatus.DONE && previousStatus != ActivityStatus.DONE) {
            generateNextOccurrence(activity);
        }

        log.info("Updated status of activity {} to {} for user {}", id, newStatus, userId);
        return activityMapper.toResponse(activity);
    }

    // ── TODAY ──────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<ActivityResponse> findToday(Long userId) {
        return activityRepository.findByUserIdAndScheduledDateAndIsTemplateFalse(userId, LocalDate.now())
                .stream().map(activityMapper::toResponse).toList();
    }

    // ── STATS ──────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public ActivityStatsResponse getStats(Long userId) {
        long pending   = activityRepository.countByUserIdAndStatusAndIsTemplateFalse(userId, ActivityStatus.PENDING);
        long inProgress = activityRepository.countByUserIdAndStatusAndIsTemplateFalse(userId, ActivityStatus.IN_PROGRESS);
        long done       = activityRepository.countByUserIdAndStatusAndIsTemplateFalse(userId, ActivityStatus.DONE);

        LocalDateTime startOfWeek = LocalDate.now()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay();
        long completedThisWeek = activityRepository.countCompletedThisWeek(userId, startOfWeek);
        long createdThisWeek   = activityRepository.countCreatedThisWeek(userId, startOfWeek);

        List<Activity> tracked = activityRepository.findCompletedWithTimeTracking(userId);
        Long avgMinutes = tracked.isEmpty() ? null :
                (long) tracked.stream()
                        .mapToLong(a -> Duration.between(a.getStartedAt(), a.getCompletedAt()).toMinutes())
                        .average().orElse(0);

        double weeklyRate = createdThisWeek == 0 ? 0.0 :
                Math.min(100.0, (double) completedThisWeek / createdThisWeek * 100);

        List<LocalDate> dates = activityRepository.findDistinctCompletionDates(userId)
                .stream().map(java.sql.Date::toLocalDate).toList();
        int currentStreak = computeCurrentStreak(dates);
        int longestStreak = computeLongestStreak(dates);

        return new ActivityStatsResponse(pending, inProgress, done,
                completedThisWeek, createdThisWeek,
                avgMinutes, weeklyRate, currentStreak, longestStreak);
    }

    // ── HEATMAP ────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<HeatmapEntry> getHeatmap(Long userId, int days) {
        LocalDateTime since = LocalDate.now().minusDays(days - 1L).atStartOfDay();
        return activityRepository.findHeatmapData(userId, since)
                .stream()
                .map(row -> new HeatmapEntry(
                        ((java.sql.Date) row[0]).toLocalDate(),
                        ((Number) row[1]).longValue()))
                .toList();
    }

    // ── ACTIVITY LOG ───────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<ActivityLogResponse> getLog(Long userId, Long activityId) {
        findActivityForUser(userId, activityId);
        return activityLogRepository.findByActivityIdOrderByCreatedAtDesc(activityId)
                .stream()
                .map(l -> new ActivityLogResponse(l.getId(), l.getFromStatus(), l.getToStatus(), l.getNote(), l.getCreatedAt()))
                .toList();
    }

    // ── TEMPLATES ──────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<ActivityResponse> findTemplates(Long userId) {
        return activityRepository.findByUserIdAndIsTemplateTrueOrderByCreatedAtDesc(userId)
                .stream().map(activityMapper::toResponse).toList();
    }

    @Transactional
    public ActivityResponse createFromTemplate(Long userId, Long templateId) {
        Activity template = findActivityForUser(userId, templateId);
        if (!template.isTemplate()) throw new ResourceNotFoundException(templateId);

        User user = userService.findById(userId);
        Activity activity = Activity.builder()
                .title(template.getTitle())
                .description(template.getDescription())
                .category(template.getCategory())
                .priority(template.getPriority())
                .status(ActivityStatus.PENDING)
                .recurrencePattern(template.getRecurrencePattern())
                .estimatedMinutes(template.getEstimatedMinutes())
                .icon(template.getIcon())
                .projectId(template.getProjectId())
                .isTemplate(false)
                .user(user)
                .build();

        activityRepository.save(activity);
        createLog(activity, userId, null, ActivityStatus.PENDING, "Creada desde plantilla: " + template.getTitle());
        log.info("Created activity from template {} for user {}", templateId, userId);
        return activityMapper.toResponse(activity);
    }

    // ── STEPS ──────────────────────────────────────────────────────────────

    @Transactional
    public ActivityStepResponse addStep(Long userId, Long activityId, ActivityStepRequest request) {
        Activity activity = findActivityForUser(userId, activityId);
        int position = request.position() > 0 ? request.position() :
                activityStepRepository.countByActivityId(activityId);

        ActivityStep step = ActivityStep.builder()
                .activity(activity)
                .description(request.description())
                .position(position)
                .build();

        activityStepRepository.save(step);
        return activityMapper.toStepResponse(step);
    }

    @Transactional
    public ActivityStepResponse toggleStep(Long userId, Long activityId, Long stepId) {
        findActivityForUser(userId, activityId);
        ActivityStep step = activityStepRepository.findByIdAndActivityId(stepId, activityId)
                .orElseThrow(() -> new ResourceNotFoundException(stepId));

        step.setCompleted(!step.isCompleted());
        step.setCompletedAt(step.isCompleted() ? LocalDateTime.now() : null);
        activityStepRepository.save(step);
        return activityMapper.toStepResponse(step);
    }

    @Transactional
    public void deleteStep(Long userId, Long activityId, Long stepId) {
        findActivityForUser(userId, activityId);
        ActivityStep step = activityStepRepository.findByIdAndActivityId(stepId, activityId)
                .orElseThrow(() -> new ResourceNotFoundException(stepId));
        activityStepRepository.delete(step);
    }

    @Transactional(readOnly = true)
    public List<ActivityStepResponse> getSteps(Long userId, Long activityId) {
        findActivityForUser(userId, activityId);
        return activityStepRepository.findByActivityIdOrderByPosition(activityId)
                .stream().map(activityMapper::toStepResponse).toList();
    }

    // ── PRIVATE HELPERS ────────────────────────────────────────────────────

    private void createLog(Activity activity, Long userId,
                           ActivityStatus from, ActivityStatus to, String note) {
        ActivityLog log = ActivityLog.builder()
                .activity(activity).userId(userId)
                .fromStatus(from).toStatus(to).note(note)
                .build();
        activityLogRepository.save(log);
    }

    private void generateNextOccurrence(Activity completed) {
        if (completed.getRecurrencePattern() == RecurrencePattern.NONE) return;
        if (completed.getScheduledDate() == null) return;

        LocalDate nextDate = calculateNextDate(completed.getScheduledDate(), completed.getRecurrencePattern());
        if (completed.getRecurrenceEndDate() != null && nextDate.isAfter(completed.getRecurrenceEndDate())) return;

        Activity next = Activity.builder()
                .title(completed.getTitle()).description(completed.getDescription())
                .category(completed.getCategory()).priority(completed.getPriority())
                .status(ActivityStatus.PENDING)
                .scheduledDate(nextDate).scheduledTime(completed.getScheduledTime())
                .recurrencePattern(completed.getRecurrencePattern())
                .recurrenceEndDate(completed.getRecurrenceEndDate())
                .estimatedMinutes(completed.getEstimatedMinutes())
                .icon(completed.getIcon()).user(completed.getUser())
                .build();
        activityRepository.save(next);
        log.info("Generated next occurrence of '{}' for {}", completed.getTitle(), nextDate);
    }

    private LocalDate calculateNextDate(LocalDate current, RecurrencePattern pattern) {
        return switch (pattern) {
            case DAILY   -> current.plusDays(1);
            case WEEKLY  -> current.plusWeeks(1);
            case MONTHLY -> current.plusMonths(1);
            case WEEKDAYS -> {
                LocalDate next = current.plusDays(1);
                while (next.getDayOfWeek() == DayOfWeek.SATURDAY || next.getDayOfWeek() == DayOfWeek.SUNDAY)
                    next = next.plusDays(1);
                yield next;
            }
            case NONE -> current;
        };
    }

    private int computeCurrentStreak(List<LocalDate> sortedDesc) {
        if (sortedDesc.isEmpty()) return 0;
        LocalDate expected = LocalDate.now();
        if (!sortedDesc.get(0).equals(expected)) {
            expected = expected.minusDays(1);
            if (!sortedDesc.get(0).equals(expected)) return 0;
        }
        int streak = 0;
        for (LocalDate date : sortedDesc) {
            if (date.equals(expected)) { streak++; expected = expected.minusDays(1); }
            else break;
        }
        return streak;
    }

    private int computeLongestStreak(List<LocalDate> sortedDesc) {
        if (sortedDesc.isEmpty()) return 0;
        List<LocalDate> asc = new ArrayList<>(sortedDesc);
        Collections.sort(asc);
        int longest = 1, current = 1;
        for (int i = 1; i < asc.size(); i++) {
            if (asc.get(i).equals(asc.get(i - 1).plusDays(1))) longest = Math.max(longest, ++current);
            else current = 1;
        }
        return longest;
    }

    private Activity findActivityForUser(Long userId, Long activityId) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new ResourceNotFoundException(activityId));
        if (!activity.getUser().getId().equals(userId)) throw new ResourceNotFoundException(activityId);
        return activity;
    }
}
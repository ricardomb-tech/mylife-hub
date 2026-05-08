package com.rickmartinez.mylifehub.notification;

import com.rickmartinez.mylifehub.activities.Activity;
import com.rickmartinez.mylifehub.activities.ActivityRepository;
import com.rickmartinez.mylifehub.user.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class DailyActivityNotificationScheduler {

    private final ActivityRepository activityRepository;
    private final EmailService emailService;

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM yyyy", new Locale("es", "MX"));
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm");

    @Scheduled(cron = "${notification.daily.cron}", zone = "America/Mexico_City")
    public void sendDailyActivityEmails() {
        LocalDate today = LocalDate.now();
        List<Activity> activities = activityRepository.findAllByScheduledDateWithUser(today);

        if (activities.isEmpty()) {
            log.info("Sin actividades programadas para hoy {}", today);
            return;
        }

        Map<User, List<Activity>> byUser = activities.stream()
                .collect(Collectors.groupingBy(Activity::getUser));

        byUser.forEach((user, userActivities) -> {
            String subject = "Tus actividades para hoy — " + today.format(DATE_FORMATTER);
            String body = buildHtml(user, userActivities, today);
            emailService.sendHtml(user.getEmail(), subject, body);
        });

        log.info("Notificaciones diarias enviadas a {} usuario(s) para {}", byUser.size(), today);
    }

    private String buildHtml(User user, List<Activity> activities, LocalDate date) {
        String name = user.getName() != null ? user.getName() : user.getEmail();
        StringBuilder rows = new StringBuilder();

        for (Activity a : activities) {
            String time = a.getScheduledTime() != null ? a.getScheduledTime().format(TIME_FORMATTER) : "—";
            String priority = priorityBadge(a.getPriority().name());
            String category = a.getCategory().name();
            rows.append("""
                    <tr>
                      <td style="padding:10px 12px;border-bottom:1px solid #f0f0f0;">%s</td>
                      <td style="padding:10px 12px;border-bottom:1px solid #f0f0f0;color:#666;">%s</td>
                      <td style="padding:10px 12px;border-bottom:1px solid #f0f0f0;">%s</td>
                      <td style="padding:10px 12px;border-bottom:1px solid #f0f0f0;">%s</td>
                    </tr>
                    """.formatted(a.getTitle(), category, time, priority));
        }

        return """
                <!DOCTYPE html>
                <html lang="es">
                <head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"></head>
                <body style="margin:0;padding:0;background:#f5f7fa;font-family:Arial,sans-serif;">
                  <table width="100%%" cellpadding="0" cellspacing="0" style="background:#f5f7fa;padding:32px 0;">
                    <tr><td align="center">
                      <table width="600" cellpadding="0" cellspacing="0" style="background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 2px 8px rgba(0,0,0,.08);">
                        <tr>
                          <td style="background:#4f46e5;padding:28px 32px;">
                            <h1 style="margin:0;color:#fff;font-size:22px;">MyLife Hub</h1>
                            <p style="margin:6px 0 0;color:#c7d2fe;font-size:14px;">Resumen diario de actividades</p>
                          </td>
                        </tr>
                        <tr>
                          <td style="padding:28px 32px;">
                            <p style="margin:0 0 4px;color:#374151;">Hola, <strong>%s</strong></p>
                            <p style="margin:0 0 24px;color:#6b7280;font-size:14px;">Tienes <strong>%d actividad(es)</strong> programada(s) para hoy, %s.</p>
                            <table width="100%%" cellpadding="0" cellspacing="0" style="border-collapse:collapse;border-radius:8px;overflow:hidden;border:1px solid #e5e7eb;">
                              <thead>
                                <tr style="background:#f9fafb;">
                                  <th style="padding:10px 12px;text-align:left;font-size:12px;color:#6b7280;text-transform:uppercase;letter-spacing:.05em;">Actividad</th>
                                  <th style="padding:10px 12px;text-align:left;font-size:12px;color:#6b7280;text-transform:uppercase;letter-spacing:.05em;">Categoría</th>
                                  <th style="padding:10px 12px;text-align:left;font-size:12px;color:#6b7280;text-transform:uppercase;letter-spacing:.05em;">Hora</th>
                                  <th style="padding:10px 12px;text-align:left;font-size:12px;color:#6b7280;text-transform:uppercase;letter-spacing:.05em;">Prioridad</th>
                                </tr>
                              </thead>
                              <tbody>
                                %s
                              </tbody>
                            </table>
                          </td>
                        </tr>
                        <tr>
                          <td style="padding:16px 32px 28px;text-align:center;">
                            <p style="margin:0;color:#9ca3af;font-size:12px;">MyLife Hub — tu sistema de gestión personal</p>
                          </td>
                        </tr>
                      </table>
                    </td></tr>
                  </table>
                </body>
                </html>
                """.formatted(name, activities.size(), date.format(DATE_FORMATTER), rows);
    }

    private String priorityBadge(String priority) {
        return switch (priority) {
            case "HIGH", "URGENT" -> "<span style='background:#fee2e2;color:#b91c1c;padding:2px 8px;border-radius:9999px;font-size:12px;'>" + priority + "</span>";
            case "MEDIUM" -> "<span style='background:#fef3c7;color:#92400e;padding:2px 8px;border-radius:9999px;font-size:12px;'>MEDIA</span>";
            default -> "<span style='background:#f0fdf4;color:#15803d;padding:2px 8px;border-radius:9999px;font-size:12px;'>BAJA</span>";
        };
    }
}
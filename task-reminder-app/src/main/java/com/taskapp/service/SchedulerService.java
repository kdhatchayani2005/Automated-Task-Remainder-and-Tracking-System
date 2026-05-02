package com.taskapp.service;

import com.taskapp.model.Task;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * SchedulerService - runs background jobs on a fixed schedule.
 *
 * @EnableScheduling must be present on the main class for @Scheduled to work.
 * This service checks every 60 seconds for tasks whose reminders are due.
 *
 * In a real app, this would send emails or push notifications.
 * Here, we log the reminders to console (frontend polls the API separately).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SchedulerService {

    private final TaskService taskService;

    // Formatter for pretty log output
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Runs every 60,000 milliseconds (60 seconds).
     *
     * fixedRate = run every N ms from when the app started
     * (use fixedDelay if you want N ms AFTER the previous run finishes)
     *
     * initialDelay = wait 10 seconds before the first run (avoids running
     * immediately during startup before the DB connection is fully ready)
     */
    @Scheduled(fixedRate = 60000, initialDelay = 10000)
    public void checkAndLogDueReminders() {
        LocalDateTime now = LocalDateTime.now();
        log.info("⏰ [Scheduler] Checking due reminders at {}", now.format(FORMATTER));

        // Get all PENDING tasks whose reminder_time has passed
        List<Task> dueReminders = taskService.getDueReminders();

        if (dueReminders.isEmpty()) {
            log.info("✅ [Scheduler] No due reminders found.");
        } else {
            log.warn("🔔 [Scheduler] Found {} task(s) with due reminders:", dueReminders.size());
            for (Task task : dueReminders) {
                log.warn("   📌 Task [{}]: '{}' - Reminder was due at {}",
                        task.getId(),
                        task.getTitle(),
                        task.getReminderTime() != null
                                ? task.getReminderTime().format(FORMATTER)
                                : "N/A"
                );
                // ─────────────────────────────────────────────────────────
                // EXTENSION POINT: Add real notification logic here
                // Examples:
                //   emailService.sendReminderEmail(task);
                //   smsService.sendReminderSms(task);
                //   pushNotificationService.send(task);
                // ─────────────────────────────────────────────────────────
            }
        }
    }
}

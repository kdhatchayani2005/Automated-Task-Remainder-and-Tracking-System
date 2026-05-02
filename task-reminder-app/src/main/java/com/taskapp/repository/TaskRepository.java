package com.taskapp.repository;

import com.taskapp.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * TaskRepository - Spring Data JPA automatically implements all CRUD methods.
 *
 * By extending JpaRepository<Task, Long> we get for free:
 *   - findAll(), findById(), save(), deleteById(), count(), etc.
 *
 * We only need to define custom query methods below.
 */
@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    /**
     * Find tasks by their status (PENDING or COMPLETED).
     * Spring Data JPA generates the SQL from the method name automatically.
     * SQL equivalent: SELECT * FROM tasks WHERE status = ?
     */
    List<Task> findByStatus(Task.Status status);

    /**
     * Find tasks whose reminder_time has passed but are still PENDING.
     * These are the tasks that need to trigger a browser notification.
     *
     * @param now     - current timestamp (reminders before this are "due")
     * @param status  - we only remind for PENDING tasks
     * @return list of tasks that need reminders sent
     */
    @Query("SELECT t FROM Task t WHERE t.reminderTime <= :now AND t.status = :status")
    List<Task> findDueReminders(
            @Param("now") LocalDateTime now,
            @Param("status") Task.Status status
    );

    /**
     * Find tasks whose deadline is in the future and are still PENDING.
     * Useful for showing "upcoming" tasks on the dashboard.
     */
    @Query("SELECT t FROM Task t WHERE t.deadline >= :now AND t.status = :status ORDER BY t.deadline ASC")
    List<Task> findUpcomingTasks(
            @Param("now") LocalDateTime now,
            @Param("status") Task.Status status
    );
}

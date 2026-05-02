package com.taskapp.service;

import com.taskapp.model.Task;
import com.taskapp.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * TaskService - contains all business logic for task operations.
 *
 * @Service marks this as a Spring-managed service bean.
 * @RequiredArgsConstructor (Lombok) auto-generates a constructor for all
 *   final fields - this is the recommended way to inject dependencies.
 * @Slf4j (Lombok) gives us a 'log' object for logging.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TaskService {

    // Spring injects this automatically via constructor injection
    private final TaskRepository taskRepository;

    // ─────────────────────────────────────────────
    //  READ OPERATIONS
    // ─────────────────────────────────────────────

    /**
     * Returns all tasks in the database (no filter).
     */
    public List<Task> getAllTasks() {
        log.info("Fetching all tasks");
        return taskRepository.findAll();
    }

    /**
     * Returns a single task by ID, or throws an exception if not found.
     * RuntimeException will be caught by the controller and return 404.
     */
    public Task getTaskById(Long id) {
        log.info("Fetching task with id: {}", id);
        return taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found with id: " + id));
    }

    /**
     * Returns tasks filtered by status (PENDING or COMPLETED).
     */
    public List<Task> getTasksByStatus(Task.Status status) {
        log.info("Fetching tasks with status: {}", status);
        return taskRepository.findByStatus(status);
    }

    /**
     * Returns tasks whose reminder_time has passed and are still PENDING.
     * Called by the frontend every 30 seconds for browser notifications.
     */
    public List<Task> getDueReminders() {
        LocalDateTime now = LocalDateTime.now();
        log.info("Checking due reminders at: {}", now);
        return taskRepository.findDueReminders(now, Task.Status.PENDING);
    }

    // ─────────────────────────────────────────────
    //  WRITE OPERATIONS
    // ─────────────────────────────────────────────

    /**
     * Creates a new task. Status defaults to PENDING (set in entity).
     */
    public Task createTask(Task task) {
        log.info("Creating new task: {}", task.getTitle());
        // Ensure status is always PENDING for new tasks
        task.setStatus(Task.Status.PENDING);
        return taskRepository.save(task);
    }

    /**
     * Updates an existing task (all fields).
     * We load the existing task first so we don't accidentally null out fields.
     */
    public Task updateTask(Long id, Task updatedTask) {
        log.info("Updating task with id: {}", id);

        // Verify the task exists first
        Task existingTask = getTaskById(id);

        // Update only the editable fields
        existingTask.setTitle(updatedTask.getTitle());
        existingTask.setDescription(updatedTask.getDescription());
        existingTask.setDeadline(updatedTask.getDeadline());
        existingTask.setReminderTime(updatedTask.getReminderTime());
        existingTask.setStatus(updatedTask.getStatus());

        return taskRepository.save(existingTask);
    }

    /**
     * Marks a task as COMPLETED (convenience shortcut).
     * Used by the "Mark Complete" button in the UI.
     */
    public Task markTaskComplete(Long id) {
        log.info("Marking task {} as COMPLETED", id);
        Task task = getTaskById(id);
        task.setStatus(Task.Status.COMPLETED);
        return taskRepository.save(task);
    }

    /**
     * Permanently deletes a task from the database.
     */
    public void deleteTask(Long id) {
        log.info("Deleting task with id: {}", id);
        // Check it exists before trying to delete
        getTaskById(id);
        taskRepository.deleteById(id);
    }
}

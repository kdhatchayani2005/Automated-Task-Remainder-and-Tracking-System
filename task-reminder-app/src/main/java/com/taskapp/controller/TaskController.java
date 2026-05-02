package com.taskapp.controller;

import com.taskapp.model.Task;
import com.taskapp.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * TaskController - exposes all REST API endpoints for task management.
 *
 * @RestController = @Controller + @ResponseBody (auto-serializes to JSON)
 * @RequestMapping sets the base path for all endpoints in this class
 * @CrossOrigin allows the HTML frontend (even from a different port) to call
 *   these APIs - necessary when serving index.html from a file:// or different host
 * @RequiredArgsConstructor (Lombok) injects TaskService via constructor
 * @Tag (Swagger) groups endpoints under "Task Management" in Swagger UI
 */
@RestController
@RequestMapping("/api/tasks")
@CrossOrigin(origins = "*")   // Allow all origins for local dev; restrict in production
@RequiredArgsConstructor
@Tag(name = "Task Management", description = "CRUD operations for tasks and reminders")
public class TaskController {

    private final TaskService taskService;

    // ─────────────────────────────────────────────
    //  GET ENDPOINTS
    // ─────────────────────────────────────────────

    /**
     * GET /api/tasks
     * Returns all tasks (no filter).
     */
    @GetMapping
    @Operation(summary = "Get all tasks", description = "Returns every task in the database")
    public ResponseEntity<List<Task>> getAllTasks() {
        return ResponseEntity.ok(taskService.getAllTasks());
    }

    /**
     * GET /api/tasks/{id}
     * Returns one task by its ID. Returns 404 if not found.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get task by ID")
    public ResponseEntity<?> getTaskById(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(taskService.getTaskById(id));
        } catch (RuntimeException e) {
            // Return 404 with a descriptive error message
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * GET /api/tasks/status/{status}
     * Filter tasks by status. Example: /api/tasks/status/PENDING
     */
    @GetMapping("/status/{status}")
    @Operation(summary = "Get tasks by status", description = "Use PENDING or COMPLETED")
    public ResponseEntity<?> getTasksByStatus(@PathVariable String status) {
        try {
            // Convert the string path param to the enum value
            Task.Status taskStatus = Task.Status.valueOf(status.toUpperCase());
            return ResponseEntity.ok(taskService.getTasksByStatus(taskStatus));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Invalid status. Use PENDING or COMPLETED"));
        }
    }

    /**
     * GET /api/tasks/due
     * Returns tasks whose reminder_time has passed and are still PENDING.
     * Polled by the frontend every 30 seconds to trigger Web Notifications.
     */
    @GetMapping("/due")
    @Operation(summary = "Get due reminders",
               description = "Tasks whose reminder_time has passed and are still PENDING")
    public ResponseEntity<List<Task>> getDueReminders() {
        return ResponseEntity.ok(taskService.getDueReminders());
    }

    // ─────────────────────────────────────────────
    //  POST / PUT / DELETE ENDPOINTS
    // ─────────────────────────────────────────────

    /**
     * POST /api/tasks
     * Creates a new task. Expects a JSON body matching the Task fields.
     * Returns 201 Created with the saved task (including generated id).
     */
    @PostMapping
    @Operation(summary = "Create a new task")
    public ResponseEntity<Task> createTask(@RequestBody Task task) {
        Task savedTask = taskService.createTask(task);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedTask);
    }

    /**
     * PUT /api/tasks/{id}
     * Updates all fields of an existing task. Returns 404 if not found.
     */
    @PutMapping("/{id}")
    @Operation(summary = "Update a task")
    public ResponseEntity<?> updateTask(@PathVariable Long id, @RequestBody Task task) {
        try {
            return ResponseEntity.ok(taskService.updateTask(id, task));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * PUT /api/tasks/{id}/complete
     * Convenience endpoint to mark a single task as COMPLETED.
     * No request body needed - just call PUT /api/tasks/5/complete
     */
    @PutMapping("/{id}/complete")
    @Operation(summary = "Mark task as completed")
    public ResponseEntity<?> markTaskComplete(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(taskService.markTaskComplete(id));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * DELETE /api/tasks/{id}
     * Permanently deletes a task. Returns 204 No Content on success.
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a task")
    public ResponseEntity<?> deleteTask(@PathVariable Long id) {
        try {
            taskService.deleteTask(id);
            return ResponseEntity.noContent().build(); // 204
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}

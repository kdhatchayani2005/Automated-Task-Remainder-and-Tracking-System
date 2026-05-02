package com.taskapp.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Task Entity - maps to the 'tasks' table in MySQL.
 *
 * Lombok annotations:
 *   @Data       = generates getters, setters, toString, equals, hashCode
 *   @Builder    = enables builder pattern: Task.builder().title("...").build()
 *   @NoArgsConstructor / @AllArgsConstructor = required by JPA + builder
 */
@Entity
@Table(name = "tasks")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Task {

    /** Primary key - auto-incremented by MySQL */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Short title of the task - cannot be null */
    @Column(nullable = false, length = 255)
    private String title;

    /** Detailed description - stored as TEXT to allow long content */
    @Column(columnDefinition = "TEXT")
    private String description;

    /** When the task must be completed by */
    @Column(name = "deadline")
    private LocalDateTime deadline;

    /** When to send the reminder notification */
    @Column(name = "reminder_time")
    private LocalDateTime reminderTime;

    /**
     * Task status - stored as a STRING in the DB (e.g., "PENDING", "COMPLETED").
     * EnumType.STRING is safer than ORDINAL (which breaks if enum order changes).
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Status status = Status.PENDING;

    /** Automatically set when the record is first inserted */
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    /**
     * Enum for task status.
     * Only two states: task is either pending or completed.
     */
    public enum Status {
        PENDING,
        COMPLETED
    }
}

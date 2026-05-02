package com.taskapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main entry point for the Task Reminder Application.
 *
 * @SpringBootApplication = @Configuration + @EnableAutoConfiguration + @ComponentScan
 * @EnableScheduling activates the @Scheduled annotation in SchedulerService
 */
@SpringBootApplication
@EnableScheduling
public class TaskReminderApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaskReminderApplication.class, args);
        System.out.println("✅ Task Reminder App started! Visit: http://localhost:8080");
        System.out.println("📄 Swagger UI: http://localhost:8080/swagger-ui.html");
    }
}

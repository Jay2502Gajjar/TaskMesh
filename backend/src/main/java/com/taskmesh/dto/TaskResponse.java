package com.taskmesh.dto;

import com.taskmesh.model.Task;
import com.taskmesh.model.TaskStatus;

import java.time.Instant;
import java.util.UUID;

public record TaskResponse(UUID id, UUID workflowId, String name, String description,
                           TaskStatus status, Instant createdAt, Instant updatedAt) {
    public static TaskResponse from(Task task) {
        return new TaskResponse(task.getId(), task.getWorkflow().getId(), task.getName(), task.getDescription(),
                task.getStatus(), task.getCreatedAt(), task.getUpdatedAt());
    }
}

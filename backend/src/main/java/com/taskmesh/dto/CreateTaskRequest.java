package com.taskmesh.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTaskRequest(
        @NotBlank(message = "Task name is required")
        @Size(max = 150, message = "Task name must not exceed 150 characters")
        String name,

        @Size(max = 1000, message = "Task description must not exceed 1000 characters")
        String description
) {
}

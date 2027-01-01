package com.taskmesh.controller;

import com.taskmesh.dto.CreateTaskRequest;
import com.taskmesh.dto.TaskResponse;
import com.taskmesh.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
public class TaskController {
    private final TaskService taskService;

    public TaskController(TaskService taskService) { this.taskService = taskService; }

    @PostMapping("/api/workflows/{workflowId}/tasks")
    public ResponseEntity<TaskResponse> createTask(@PathVariable UUID workflowId, @Valid @RequestBody CreateTaskRequest request) {
        TaskResponse created = taskService.createTask(workflowId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().replacePath("/api/tasks/{id}")
                .buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/api/workflows/{workflowId}/tasks")
    public ResponseEntity<List<TaskResponse>> getTasks(@PathVariable UUID workflowId) {
        return ResponseEntity.ok(taskService.getTasksByWorkflowId(workflowId));
    }

    @GetMapping("/api/tasks/{taskId}")
    public ResponseEntity<TaskResponse> getTask(@PathVariable UUID taskId) {
        return ResponseEntity.ok(taskService.getTaskById(taskId));
    }
}

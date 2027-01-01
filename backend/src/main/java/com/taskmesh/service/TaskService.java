package com.taskmesh.service;

import com.taskmesh.dto.CreateTaskRequest;
import com.taskmesh.dto.TaskResponse;
import com.taskmesh.exception.TaskNotFoundException;
import com.taskmesh.exception.WorkflowNotFoundException;
import com.taskmesh.model.Task;
import com.taskmesh.model.TaskStatus;
import com.taskmesh.model.Workflow;
import com.taskmesh.repository.TaskRepository;
import com.taskmesh.repository.WorkflowRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class TaskService {
    private final TaskRepository taskRepository;
    private final WorkflowRepository workflowRepository;

    public TaskService(TaskRepository taskRepository, WorkflowRepository workflowRepository) {
        this.taskRepository = taskRepository;
        this.workflowRepository = workflowRepository;
    }

    @Transactional
    public TaskResponse createTask(UUID workflowId, CreateTaskRequest request) {
        Workflow workflow = workflowRepository.findById(workflowId)
                .orElseThrow(() -> new WorkflowNotFoundException(workflowId));
        Instant now = Instant.now();
        Task task = new Task(request.name().trim(), request.description(), TaskStatus.PENDING, now, now, workflow);
        return TaskResponse.from(taskRepository.save(task));
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(UUID id) {
        return taskRepository.findById(id).map(TaskResponse::from).orElseThrow(() -> new TaskNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByWorkflowId(UUID workflowId) {
        if (!workflowRepository.existsById(workflowId)) throw new WorkflowNotFoundException(workflowId);
        return taskRepository.findAllByWorkflowIdOrderByCreatedAtAsc(workflowId).stream().map(TaskResponse::from).toList();
    }
}

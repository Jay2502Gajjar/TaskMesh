package com.taskmesh.repository;

import com.taskmesh.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, UUID> {
    List<Task> findAllByWorkflowIdOrderByCreatedAtAsc(UUID workflowId);
}

package com.taskmesh.service;

import com.taskmesh.dto.CreateWorkflowRequest;
import com.taskmesh.dto.WorkflowResponse;
import com.taskmesh.exception.WorkflowNotFoundException;
import com.taskmesh.model.Workflow;
import com.taskmesh.model.WorkflowStatus;
import com.taskmesh.repository.WorkflowRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class WorkflowService {

    private final WorkflowRepository workflowRepository;

    public WorkflowService(WorkflowRepository workflowRepository) {
        this.workflowRepository = workflowRepository;
    }

    @Transactional
    public WorkflowResponse createWorkflow(CreateWorkflowRequest request) {
        Instant now = Instant.now();
        Workflow workflow = new Workflow(
                request.name().trim(),
                request.description(),
                WorkflowStatus.CREATED,
                now,
                now
        );
        Workflow saved = workflowRepository.save(workflow);
        return WorkflowResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<WorkflowResponse> getAllWorkflows() {
        return workflowRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(WorkflowResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public WorkflowResponse getWorkflowById(UUID id) {
        Workflow workflow = workflowRepository.findById(id)
                .orElseThrow(() -> new WorkflowNotFoundException(id));
        return WorkflowResponse.from(workflow);
    }
}

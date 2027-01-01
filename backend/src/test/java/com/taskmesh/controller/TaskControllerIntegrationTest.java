package com.taskmesh.controller;

import com.taskmesh.model.Task;
import com.taskmesh.model.TaskStatus;
import com.taskmesh.model.Workflow;
import com.taskmesh.model.WorkflowStatus;
import com.taskmesh.repository.TaskRepository;
import com.taskmesh.repository.WorkflowRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaskControllerIntegrationTest {
    @Autowired MockMvc mockMvc;
    @Autowired TaskRepository taskRepository;
    @Autowired WorkflowRepository workflowRepository;
    @Autowired ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        taskRepository.deleteAll();
        workflowRepository.deleteAll();
    }

    private Workflow workflow(String name) {
        Instant now = Instant.now();
        return workflowRepository.save(new Workflow(name, null, WorkflowStatus.CREATED, now, now));
    }

    @Test
    void createsTaskWithPendingStatusAndIgnoresSystemFields() throws Exception {
        Workflow workflow = workflow("Target");
        String body = """
                {"id":"11111111-1111-1111-1111-111111111111","name":"  Extract  ","description":"Source data","status":"FAILED","createdAt":"2020-01-01T00:00:00Z"}
                """;
        mockMvc.perform(post("/api/workflows/{id}/tasks", workflow.getId()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.workflowId", is(workflow.getId().toString())))
                .andExpect(jsonPath("$.name", is("Extract"))).andExpect(jsonPath("$.status", is("PENDING")))
                .andExpect(jsonPath("$.createdAt", notNullValue())).andExpect(jsonPath("$.updatedAt", notNullValue()));
        assertThat(taskRepository.count()).isEqualTo(1);
        assertThat(taskRepository.findAll().getFirst().getStatus()).isEqualTo(TaskStatus.PENDING);
    }

    @Test
    void createTaskReturnsNotFoundForMissingWorkflow() throws Exception {
        mockMvc.perform(post("/api/workflows/{id}/tasks", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Task\"}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    void getTaskByIdReturnsTaskAndMissingTaskIsNotFound() throws Exception {
        Workflow workflow = workflow("Lookup");
        Instant now = Instant.now();
        Task task = taskRepository.save(new Task("Lookup task", "Desc", TaskStatus.PENDING, now, now, workflow));
        mockMvc.perform(get("/api/tasks/{id}", task.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(task.getId().toString())))
                .andExpect(jsonPath("$.workflowId", is(workflow.getId().toString())))
                .andExpect(jsonPath("$.name", is("Lookup task")));
        mockMvc.perform(get("/api/tasks/{id}", UUID.randomUUID())).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    void listsOnlyTasksForRequestedWorkflow() throws Exception {
        Workflow first = workflow("First");
        Workflow second = workflow("Second");
        Instant now = Instant.now();
        taskRepository.save(new Task("First task", null, TaskStatus.PENDING, now, now, first));
        taskRepository.save(new Task("Second task", null, TaskStatus.PENDING, now, now, second));
        mockMvc.perform(get("/api/workflows/{id}/tasks", first.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].workflowId", is(first.getId().toString())))
                .andExpect(jsonPath("$[0].name", is("First task")));
    }

    @Test
    void invalidMissingAndOverlongFieldsReturnBadRequest() throws Exception {
        String[] invalidNames = {"{}", "{\"name\":\" \"}", "{\"name\":\"" + "n".repeat(151) + "\"}"};
        Workflow workflow = workflow("Validation");
        for (String body : invalidNames) {
            mockMvc.perform(post("/api/workflows/{id}/tasks", workflow.getId()).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status", is(400)))
                    .andExpect(jsonPath("$.fieldErrors.name", notNullValue()));
        }
        mockMvc.perform(post("/api/workflows/{id}/tasks", workflow.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"ok\",\"description\":\"" + "d".repeat(1001) + "\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.description", containsString("1000")));
    }

    @Test
    void createsWorkflowAndTaskThenRetrievesTaskByIdAndReturnsNotFoundForMissingTask() throws Exception {
        MvcResult workflowResult = mockMvc.perform(post("/api/workflows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"End-to-End Workflow","description":"Verifies task lookup by ID"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode workflowJson = objectMapper.readTree(workflowResult.getResponse().getContentAsString());
        String workflowId = workflowJson.get("id").asString();

        MvcResult taskResult = mockMvc.perform(post("/api/workflows/{workflowId}/tasks", workflowId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"End-to-End Task","description":"Created via API"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.workflowId", is(workflowId)))
                .andExpect(jsonPath("$.name", is("End-to-End Task")))
                .andExpect(jsonPath("$.description", is("Created via API")))
                .andExpect(jsonPath("$.status", is("PENDING")))
                .andReturn();
        JsonNode taskJson = objectMapper.readTree(taskResult.getResponse().getContentAsString());
        String taskId = taskJson.get("id").asString();

        assertThat(taskResult.getResponse().getHeader("Location"))
                .endsWith("/api/tasks/" + taskId);

        mockMvc.perform(get("/api/workflows/{workflowId}/tasks", workflowId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is(taskId)));

        mockMvc.perform(get("/api/tasks/{taskId}", taskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(taskId)))
                .andExpect(jsonPath("$.workflowId", is(workflowId)))
                .andExpect(jsonPath("$.name", is("End-to-End Task")))
                .andExpect(jsonPath("$.description", is("Created via API")))
                .andExpect(jsonPath("$.status", is("PENDING")))
                .andExpect(jsonPath("$.createdAt", notNullValue()))
                .andExpect(jsonPath("$.updatedAt", notNullValue()));

        UUID missingTaskId = UUID.randomUUID();
        mockMvc.perform(get("/api/tasks/{taskId}", missingTaskId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", containsString(missingTaskId.toString())));
    }

    @Test
    void malformedJsonReturnsBadRequest() throws Exception {
        Workflow workflow = workflow("Malformed");
        mockMvc.perform(post("/api/workflows/{id}/tasks", workflow.getId()).contentType(MediaType.APPLICATION_JSON).content("{ invalid json }"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", is("Malformed JSON request body")));
    }
}

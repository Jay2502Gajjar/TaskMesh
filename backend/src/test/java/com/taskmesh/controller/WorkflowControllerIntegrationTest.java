package com.taskmesh.controller;

import com.taskmesh.model.Workflow;
import com.taskmesh.model.WorkflowStatus;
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

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WorkflowControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WorkflowRepository workflowRepository;

    @BeforeEach
    void setUp() {
        workflowRepository.deleteAll();
    }

    @Test
    void createWorkflowReturnsCreatedWithInitialStatusAndPersists() throws Exception {
        String payload = """
                {
                    "name": "Daily Data Pipeline",
                    "description": "Ingests and aggregates daily operational metrics."
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/workflows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/workflows/")))
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.name", is("Daily Data Pipeline")))
                .andExpect(jsonPath("$.description", is("Ingests and aggregates daily operational metrics.")))
                .andExpect(jsonPath("$.status", is("CREATED")))
                .andExpect(jsonPath("$.createdAt", notNullValue()))
                .andExpect(jsonPath("$.updatedAt", notNullValue()))
                .andReturn();

        assertThat(workflowRepository.count()).isEqualTo(1);
        Workflow persisted = workflowRepository.findAll().getFirst();
        assertThat(persisted.getId()).isNotNull();
        assertThat(persisted.getName()).isEqualTo("Daily Data Pipeline");
        assertThat(persisted.getStatus()).isEqualTo(WorkflowStatus.CREATED);
        assertThat(persisted.getCreatedAt()).isNotNull();
        assertThat(persisted.getUpdatedAt()).isNotNull();
        assertThat(result.getResponse().getHeader("Location")).endsWith("/api/workflows/" + persisted.getId());
    }

    @Test
    void createWorkflowIgnoresClientSuppliedSystemFields() throws Exception {
        String clientId = "11111111-1111-1111-1111-111111111111";
        String payload = """
                {
                    "id": "%s",
                    "name": "Protected Fields Test",
                    "status": "COMPLETED",
                    "createdAt": "2020-01-01T00:00:00Z",
                    "updatedAt": "2020-01-01T00:00:00Z"
                }
                """.formatted(clientId);

        mockMvc.perform(post("/api/workflows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", not(is(clientId))))
                .andExpect(jsonPath("$.status", is("CREATED")))
                .andExpect(jsonPath("$.description", nullValue()))
                .andExpect(jsonPath("$.createdAt", not(is("2020-01-01T00:00:00Z"))));
    }

    @Test
    void getAllWorkflowsReturnsPersistedWorkflows() throws Exception {
        Instant t1 = Instant.parse("2026-01-01T10:00:00Z");
        Instant t2 = Instant.parse("2026-01-01T11:00:00Z");

        workflowRepository.save(new Workflow("First Workflow", "Desc 1", WorkflowStatus.CREATED, t1, t1));
        workflowRepository.save(new Workflow("Second Workflow", null, WorkflowStatus.CREATED, t2, t2));

        mockMvc.perform(get("/api/workflows"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name", is("Second Workflow")))
                .andExpect(jsonPath("$[1].name", is("First Workflow")));
    }

    @Test
    void getWorkflowByIdReturnsWorkflow() throws Exception {
        Instant now = Instant.now();
        Workflow saved = workflowRepository.save(
                new Workflow("Lookup Workflow", "Fetch by UUID", WorkflowStatus.CREATED, now, now)
        );

        mockMvc.perform(get("/api/workflows/{id}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(saved.getId().toString())))
                .andExpect(jsonPath("$.name", is("Lookup Workflow")))
                .andExpect(jsonPath("$.description", is("Fetch by UUID")))
                .andExpect(jsonPath("$.status", is("CREATED")));
    }

    @Test
    void getWorkflowByIdReturnsNotFoundWhenMissing() throws Exception {
        UUID missingId = UUID.randomUUID();

        mockMvc.perform(get("/api/workflows/{id}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.error", is("Not Found")))
                .andExpect(jsonPath("$.message", containsString(missingId.toString())))
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }

    @Test
    void getWorkflowByIdReturnsBadRequestForInvalidUuid() throws Exception {
        mockMvc.perform(get("/api/workflows/{id}", "not-a-valid-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.error", is("Bad Request")))
                .andExpect(jsonPath("$.message", containsString("not-a-valid-uuid")));
    }

    @Test
    void createWorkflowWithMissingNameReturnsBadRequest() throws Exception {
        String payload = """
                {
                    "description": "Missing required name"
                }
                """;

        mockMvc.perform(post("/api/workflows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Validation failed")))
                .andExpect(jsonPath("$.fieldErrors.name", notNullValue()));
    }

    @Test
    void createWorkflowWithBlankNameReturnsBadRequest() throws Exception {
        String payload = """
                {
                    "name": "   "
                }
                """;

        mockMvc.perform(post("/api/workflows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name", notNullValue()));
    }

    @Test
    void createWorkflowWithNameExceedingMaxLengthReturnsBadRequest() throws Exception {
        String longName = "a".repeat(151);
        String payload = """
                {
                    "name": "%s"
                }
                """.formatted(longName);

        mockMvc.perform(post("/api/workflows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name", containsString("150")));
    }

    @Test
    void createWorkflowWithDescriptionExceedingMaxLengthReturnsBadRequest() throws Exception {
        String longDescription = "d".repeat(1001);
        String payload = """
                {
                    "name": "Valid Name",
                    "description": "%s"
                }
                """.formatted(longDescription);

        mockMvc.perform(post("/api/workflows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.description", containsString("1000")));
    }

    @Test
    void createWorkflowWithMalformedJsonReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/workflows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ invalid json }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Malformed JSON request body")));
    }
}

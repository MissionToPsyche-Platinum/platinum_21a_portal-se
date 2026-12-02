
package com.psyche.portal_backend.repository;

import com.psyche.portal_backend.PortalBackendApplication;
import com.psyche.portal_backend.model.GameUploadRequest;
import com.psyche.portal_backend.model.RequestStatus;
import com.psyche.portal_backend.model.dto.GameUploadRequestDTO;
import com.psyche.portal_backend.service.UserService;

import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class UploadRequestPersistenceTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    private record RequestSnapshot(long id,RequestStatus status, String gameJson) {}

    @Test
    void tenRequestsPersistAfterBackendRestart()
            throws Exception {

        int totalRequests = 10;
        int successful = 0;

        List<RequestSnapshot> snapshots = new ArrayList<>();

        String runId = UUID.randomUUID().toString().substring(0, 8);

        String username = "qa392_" + runId;

        System.out.println();
        System.out.println("======================================");
        System.out.println("Task #392: Upload Request Persistence");
        System.out.println("Metric #10: Upload Request Persistence");
        System.out.println("======================================");

        try {

            //create requests before restart

            try (ConfigurableApplicationContext context = startBackend()) {

                System.out.println("Initial backend started.");

                GameUploadRequestRepository repository = context.getBean(GameUploadRequestRepository.class);

                UserService userService =
                    context.getBean(UserService.class);

                userService.createUser(username, username + "@example.com", "QA-TestPassword123!");

                MockMvc mockMvc = createMockMvc(context);

                for (int i = 1; i <= totalRequests; i++) {

                    GameUploadRequestDTO dto = validRequest(runId, i);

                    MvcResult result = mockMvc.perform(post("/api/game-upload-requests")
                            .with(user(username).roles("USER")).with(csrf()).header("X-Username", username)
                            .contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(dto)))
                            .andReturn();

                    int httpStatus = result.getResponse().getStatus();

                    assertEquals(200, httpStatus);

                    var response = jsonMapper.readTree(result.getResponse().getContentAsString());

                    long id = response.path("requestId").asLong();

                    assertTrue(id > 0);

                    GameUploadRequest saved = repository.findById(id).orElseThrow();

                    assertEquals(RequestStatus.PENDING, saved.getRequestStatus());

                    assertNotNull(saved.getGameJson());

                    snapshots.add(new RequestSnapshot(saved.getRequestId(), saved.getRequestStatus(),
                    saved.getGameJson()));

                    System.out.printf("Before restart %02d | ID: %d | " + "Status: %s | Stored: YES%n", i,
                    saved.getRequestId(), saved.getRequestStatus());
                }

                assertEquals(totalRequests, snapshots.size());

                assertEquals(totalRequests, snapshots.stream().map(RequestSnapshot::id).distinct().count());

                System.out.println("All 10 requests stored in PostgreSQL.");

                System.out.println("Stopping backend...");
            }

            //restart the backend

            System.out.println("--------------------------------------");
            System.out.println("Initial backend stopped.");
            System.out.println("Restarting backend...");
            System.out.println("--------------------------------------");

            try (ConfigurableApplicationContext context = startBackend()) {

                System.out.println("Backend restarted.");

                GameUploadRequestRepository repository = context.getBean(GameUploadRequestRepository.class);

                MockMvc mockMvc = createMockMvc(context);

                //verify records after restart

                for (int i = 0; i < snapshots.size(); i++) {

                    RequestSnapshot original = snapshots.get(i);

                    GameUploadRequest reloaded = repository.findById(original.id()).orElse(null);

                    boolean exists = reloaded != null;

                    boolean idMatches = exists && reloaded.getRequestId() == original.id();

                    boolean statusMatches =
                        exists && reloaded.getRequestStatus() == original.status();

                    boolean dataMatches = exists && Objects.equals(original.gameJson(), reloaded.getGameJson());

                    int httpStatus = 0;
                    boolean apiPassed = false;

                    if (exists) {

                        MvcResult result = mockMvc.perform(get("/api/game-upload-requests/{id}",original.id())
                        .with(user("admin").roles("ADMIN"))).andReturn();

                        httpStatus = result.getResponse().getStatus();

                        if (httpStatus == 200) {

                            var response = jsonMapper.readTree(result.getResponse().getContentAsString());

                            apiPassed =
                                response.path("requestId").asLong() == original.id() && original.status().name()
                                .equals(response.path("requestStatus").asText());
                        }
                    }

                    boolean passed = exists && idMatches && statusMatches && dataMatches && apiPassed;

                    if (passed) {
                        successful++;
                    }

                    System.out.printf("Case %02d | ID: %d | Exists: %s | " + "ID match: %s | Status match: %s | " +
                                     "Data match: %s | HTTP: %d | %s%n", i + 1, original.id(), exists ? "YES" : "NO",
                                     idMatches ? "YES" : "NO", statusMatches ? "YES" : "NO", dataMatches ? "YES" : "NO",
                                      httpStatus, passed ? "PASS" : "FAIL");
                }
            }

            //calculate persistence accuracy

            double accuracy = successful * 100.0 / totalRequests;

            System.out.println("--------------------------------------");

            System.out.println("Backend restart completed: YES");

            System.out.printf("Total requests: %d%n", totalRequests);

            System.out.printf("Successfully persisted: %d/%d%n", successful, totalRequests);

            System.out.printf("Failed requests: %d%n", totalRequests - successful);

            System.out.printf("Persistence accuracy: %.2f%%%n", accuracy);

            System.out.println("Acceptance target: 100%");
            System.out.println("======================================");

            assertEquals(totalRequests, successful);
            assertEquals(100.0, accuracy, 0.001);

        } finally {

            //clean up only test-generated data

            try (ConfigurableApplicationContext context = startBackend()) {

                GameUploadRequestRepository repository = context.getBean(GameUploadRequestRepository.class);

                UserRepository userRepository =
                    context.getBean(UserRepository.class);

                repository.deleteAll(repository.findBySubmittedBy_Username(username));

                userRepository.findByUsername(username)
                    .ifPresent(userRepository::delete);

                System.out.println("Test data cleanup completed.");
            }
        }
    }

    private ConfigurableApplicationContext startBackend() {

        return new SpringApplicationBuilder(PortalBackendApplication.class).run("--server.port=0",
                    "--spring.jpa.hibernate.ddl-auto=validate");
    }

    private MockMvc createMockMvc(ConfigurableApplicationContext context) {

        return MockMvcBuilders.webAppContextSetup((WebApplicationContext) context).apply(springSecurity()).build();
    }

    private GameUploadRequestDTO validRequest(
            String runId, int index) {

        GameUploadRequestDTO dto = new GameUploadRequestDTO();

        dto.setTitle("QA Persistence " + runId + " " + index);

        dto.setGenre("Educational");
        dto.setDifficulty("Easy");
        dto.setAge("10+");
        dto.setCredits("Quality Assurance");
        dto.setDescription("Persistence test " + index);

        dto.setSrc("https://example.org/persistence-" + index);

        dto.setClassName("Science");
        dto.setGtype("Web");
        dto.setEngine("Browser");

        return dto;
    }
}

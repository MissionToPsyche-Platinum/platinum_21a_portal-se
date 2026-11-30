
package com.psyche.portal_backend.controller;

import com.psyche.portal_backend.model.GameUploadRequest;
import com.psyche.portal_backend.model.RequestStatus;
import com.psyche.portal_backend.model.dto.GameUploadRequestDTO;
import com.psyche.portal_backend.repository.GameUploadRequestRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@SpringBootTest
@AutoConfigureMockMvc
class AdminApprovalDenialAccuracyTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GameUploadRequestRepository requestRepository;

    private final JsonMapper jsonMapper =
        JsonMapper.builder().build();

    @Test
    void tenPendingRequestsAreCorrectlyApprovedOrDenied()
            throws Exception {

        List<Long> requestIds = new ArrayList<>();

        int approvedCorrectly = 0;
        int deniedCorrectly = 0;

        String testRunId = UUID.randomUUID().toString();

        //create and save 10 pending requests
        for (int i = 1; i <= 10; i++) {

            GameUploadRequestDTO dto = new GameUploadRequestDTO();

            dto.setTitle("QA389 Game " + testRunId + "-" + i);
            dto.setGenre("Educational");
            dto.setDifficulty("Easy");
            dto.setAge("10+");
            dto.setCredits("Sprint 13 QA");
            dto.setDescription("Approval and denial test " + i);
            dto.setSrc("https://example.org/qa389/" + testRunId + "/" + i);
            dto.setClassName("Science");
            dto.setGtype("Web");
            dto.setEngine("Browser");

            GameUploadRequest request = new GameUploadRequest(null, null);

            request.setGameJson(jsonMapper.writeValueAsString(dto));

            request.setRequestStatus(RequestStatus.PENDING);

            GameUploadRequest saved = requestRepository.save(request);

            requestIds.add(saved.getRequestId());
        }

        assertEquals(10, requestIds.size());
        assertEquals(10, requestIds.stream().distinct().count());

        //verify that all requests initially have PENDING status
        for (Long id : requestIds) {

            GameUploadRequest request = requestRepository.findById(id).orElseThrow();

            assertEquals(RequestStatus.PENDING, request.getRequestStatus());
        }

        System.out.println();
        System.out.println("======================================");
        System.out.println("TASK #389: ADMIN APPROVAL/DENIAL TEST");
        System.out.println("======================================");
        System.out.println("Total pending requests: 10");

        //test all 10 approval and denial requests
        for (int i = 0; i < requestIds.size(); i++) {

            Long id = requestIds.get(i);

            boolean approve = i < 5;

            String action = approve ? "approve" : "deny";

            RequestStatus expectedStatus = approve ? RequestStatus.APPROVED : RequestStatus.DENIED;

            try {

                int httpStatus = mockMvc.perform(put("/api/game-upload-requests/{id}/" + action, id)
                        .with(user("admin").roles("ADMIN")).with(csrf())).andReturn().getResponse().getStatus();

                //read the persisted status from PostgreSQL
                GameUploadRequest updated = requestRepository.findById(id).orElseThrow();

                boolean passed = httpStatus == 200 && updated.getRequestStatus() == expectedStatus;

                if (passed) {
                    if (approve) {
                        approvedCorrectly++;
                    } else {
                        deniedCorrectly++;
                    }
                }

                System.out.printf("Case %02d | ID: %d | %s | HTTP: %d | " + "Expected: %s | Actual: %s | %s%n",
                    i + 1, id, action.toUpperCase(), httpStatus, expectedStatus, updated.getRequestStatus(),
                    passed ? "PASS" : "FAIL");

            } catch (Exception e) {

                // record the failure and continue testing
                System.out.printf("Case %02d | ID: %d | %s | FAIL | %s%n", i + 1, id, action.toUpperCase(),
                    e.getMessage());
            }
        }

        //calculate the final determination accuracy
        int totalRequests = requestIds.size();

        int totalSuccessful = approvedCorrectly + deniedCorrectly;

        int totalFailed = totalRequests - totalSuccessful;

        double accuracy =(totalSuccessful * 100.0) / totalRequests;

        //print results for the Software Quality Report
        System.out.println("--------------------------------------");

        System.out.printf("Correctly approved: %d/5%n",approvedCorrectly);

        System.out.printf("Correctly denied: %d/5%n", deniedCorrectly);

        System.out.printf("Total successful: %d/%d%n", totalSuccessful, totalRequests);

        System.out.printf("Total failed: %d%n", totalFailed);

        System.out.printf("Determination accuracy: %.2f%%%n", accuracy);

        System.out.println("Acceptance target: 100%");
        System.out.println("======================================");

        //verify that the quality acceptance criteria are met
        assertEquals(5, approvedCorrectly,"All five approval requests must succeed");

        assertEquals(5, deniedCorrectly, "All five denial requests must succeed");

        assertEquals(100.0, accuracy, 0.001, "Approval/denial accuracy must be 100%");
    }
}

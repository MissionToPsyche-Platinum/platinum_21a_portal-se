
package com.psyche.portal_backend.controller;

import com.psyche.portal_backend.model.GameUploadRequest;
import com.psyche.portal_backend.model.RequestStatus;
import com.psyche.portal_backend.model.dto.GameUploadRequestDTO;
import com.psyche.portal_backend.repository.GameUploadRequestRepository;
import com.psyche.portal_backend.service.UserService;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GameUploadSubmissionAccuracyTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GameUploadRequestRepository requestRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private EntityManager entityManager;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    private record InvalidSubmission(String description, String body) {}

    @Test
    void tenValidAndFiveInvalidSubmissionsAreHandledCorrectly()
            throws Exception {

        int validTotal = 10;
        int invalidTotal = 5;

        int validPassed = 0;
        int invalidPassed = 0;

        String runId = UUID.randomUUID().toString().substring(0, 8);

        String username = "qa5_" + runId;

        userService.createUser(username, username + "@example.com", "QA-TestPassword123!");

        entityManager.flush();
        entityManager.clear();

        System.out.println();
        System.out.println("======================================");
        System.out.println("Metric #5: Game Upload Submission");
        System.out.println("======================================");
        System.out.println("Valid submissions: " + validTotal);
        System.out.println("Invalid submissions: " + invalidTotal);
        System.out.println("--------------------------------------");

        //test 10 valid submissions

        for (int i = 1; i <= validTotal; i++) {

            GameUploadRequestDTO dto = validRequest(runId, i);

            long beforeCount = requestRepository.count();

            MvcResult result = mockMvc.perform(
                post("/api/game-upload-requests")
                    .with(user(username).roles("USER"))
                    .with(csrf())
                    .header("X-Username", username)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        jsonMapper.writeValueAsString(dto))).andReturn();

            int status = result.getResponse().getStatus();

            entityManager.flush();
            entityManager.clear();

            long afterCount = requestRepository.count();

            List<GameUploadRequest> matchingRequests = requestRepository.findBySubmittedBy_Username(username)
                    .stream()
                    .filter(request -> request.getGame() != null && dto.getTitle().equals(request.getGame().getTitle()))
                    .toList();

            boolean stored = afterCount == beforeCount + 1 && matchingRequests.size() == 1;

            boolean pending = stored && matchingRequests.get(0).getRequestStatus() == RequestStatus.PENDING;

            boolean dataCorrect = false;

            if (stored) {

                var expected = jsonMapper.readTree(jsonMapper.writeValueAsString(dto));

                var actual = jsonMapper.readTree(matchingRequests.get(0).getGameJson());

                dataCorrect = expected.equals(actual);
            }

            boolean passed =
                status >= 200 && status < 300 && stored && pending && dataCorrect;

            if (passed) {
                validPassed++;
            }

            System.out.printf("Valid %02d | HTTP: %d | Stored: %s | " + "PENDING: %s | Data correct: %s | %s%n",i,
                status,stored ? "YES" : "NO", pending ? "YES" : "NO", dataCorrect ? "YES" : "NO",
                 passed ? "PASS" : "FAIL");
        }

        System.out.println("--------------------------------------");

        //prepare five invalid submissions

        GameUploadRequestDTO missingTitle = validRequest(runId, 11);
        missingTitle.setTitle(null);

        GameUploadRequestDTO blankTitle = validRequest(runId, 12);
        blankTitle.setTitle(" ");

        GameUploadRequestDTO missingSource = validRequest(runId, 13);
        missingSource.setSrc(null);

        List<InvalidSubmission> invalidCases = List.of(

            new InvalidSubmission("Missing game title", jsonMapper.writeValueAsString(missingTitle)),

            new InvalidSubmission("Blank game title",jsonMapper.writeValueAsString(blankTitle)),

            new InvalidSubmission("Missing game source",jsonMapper.writeValueAsString(missingSource)),

            new InvalidSubmission("Empty JSON object","{}"),

            new InvalidSubmission("Malformed JSON","{\"title\":")
        );

        //verify invalid submissions are rejected

        for (int i = 0; i < invalidCases.size(); i++) {

            InvalidSubmission testCase = invalidCases.get(i);

            long beforeCount = requestRepository.count();

            MvcResult result = mockMvc.perform(
                post("/api/game-upload-requests").with(user(username).roles("USER")).with(csrf())
                    .header("X-Username", username)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(testCase.body())).andReturn();

            int status = result.getResponse().getStatus();

            entityManager.flush();
            entityManager.clear();

            long afterCount = requestRepository.count();

            boolean rejected = status >= 400 && status < 500;

            boolean noRecordCreated = beforeCount == afterCount;

            boolean passed =rejected && noRecordCreated;

            if (passed) {
                invalidPassed++;
            }

            System.out.printf("Invalid %02d | %s | HTTP: %d | " + "Rejected: %s | No record created: %s | %s%n",
                i + 1,testCase.description(), status, rejected ? "YES" : "NO", noRecordCreated ? "YES" : "NO",
                passed ? "PASS" : "FAIL");
        }

        int total = validTotal + invalidTotal;
        int successful = validPassed + invalidPassed;
        int failed = total - successful;

        double accuracy = successful * 100.0 / total;

        System.out.println("--------------------------------------");

        System.out.printf("Valid submissions passed: %d/%d%n", validPassed, validTotal);

        System.out.printf("Invalid submissions rejected: %d/%d%n", invalidPassed, invalidTotal);

        System.out.printf("Total tested: %d%n", total);

        System.out.printf("Successful cases: %d/%d%n", successful, total);

        System.out.printf("Failed cases: %d%n", failed);

        System.out.printf("Submission accuracy: %.2f%%%n", accuracy);

        System.out.println("Acceptance target: 100%");
        System.out.println("======================================");

        assertEquals(validTotal, validPassed);
        assertEquals(invalidTotal, invalidPassed);
        assertEquals(100.0, accuracy, 0.001);
    }

    private GameUploadRequestDTO validRequest(
            String runId, int index) {

        GameUploadRequestDTO dto = new GameUploadRequestDTO();

        dto.setTitle("QA Submission " + runId + " " + index);

        dto.setGenre("Educational");
        dto.setDifficulty("Easy");
        dto.setAge("10+");
        dto.setCredits("Quality Assurance");
        dto.setDescription("Test submission " + index);
        dto.setSrc("https://example.org/test-game-" + index);
        dto.setClassName("Science");
        dto.setGtype("Web");
        dto.setEngine("Browser");

        return dto;
    }
}

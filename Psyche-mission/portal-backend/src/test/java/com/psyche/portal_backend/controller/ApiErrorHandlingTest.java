
package com.psyche.portal_backend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiErrorHandlingTest {

    @Autowired
    private MockMvc mockMvc;

    private final JsonMapper jsonMapper =
        JsonMapper.builder().build();

    private record InvalidRequest(
        String description,
        MockHttpServletRequestBuilder request,
        int expectedStatus
    ) {}

    @Test
    void tenInvalidRequestsReturnCorrectClientErrors() {

        List<InvalidRequest> testCases = List.of(

            // Case 1: Malformed game JSON.
            new InvalidRequest(
                "Malformed game JSON",
                post("/api/games")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"title\":"),
                400
            ),

            // Case 2: Invalid game body type.
            new InvalidRequest(
                "Game body is an array",
                post("/api/games")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("[]"),
                400
            ),

            // Case 3: Empty game request body.
            new InvalidRequest(
                "Missing game request body",
                post("/api/games")
                    .contentType(MediaType.APPLICATION_JSON),
                400
            ),

            // Case 4: Unsupported game content type.
            new InvalidRequest(
                "Unsupported game content type",
                post("/api/games")
                    .contentType(MediaType.TEXT_PLAIN)
                    .content("invalid game data"),
                415
            ),

            // Case 5: Malformed upload JSON.
            new InvalidRequest(
                "Malformed upload JSON",
                post("/api/game-upload-requests")
                    .header("X-Username", "admin")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"title\":"),
                400
            ),

            // Case 6: Invalid upload body type.
            new InvalidRequest(
                "Upload body is an array",
                post("/api/game-upload-requests")
                    .header("X-Username", "admin")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("[]"),
                400
            ),

            // Case 7: Empty upload request body.
            new InvalidRequest(
                "Missing upload request body",
                post("/api/game-upload-requests")
                    .header("X-Username", "admin")
                    .contentType(MediaType.APPLICATION_JSON),
                400
            ),

            // Case 8: Invalid upload request ID.
            new InvalidRequest(
                "Invalid upload request ID",
                get("/api/game-upload-requests/invalid-id"),
                400
            ),

            // Case 9: Invalid approval request ID.
            new InvalidRequest(
                "Invalid approval request ID",
                put("/api/game-upload-requests/invalid-id/approve"),
                400
            ),

            // Case 10: Invalid denial request ID.
            new InvalidRequest(
                "Invalid denial request ID",
                put("/api/game-upload-requests/invalid-id/deny"),
                400
            )
        );

        int successful = 0;
        int serverErrors = 0;

        System.out.println();
        System.out.println("======================================");
        System.out.println("Metric #13: API Error Handeling Test");
        System.out.println("======================================");
        System.out.println("Total invalid requests: " + testCases.size());

        for (int i = 0; i < testCases.size(); i++) {

            InvalidRequest testCase = testCases.get(i);

            try {

                MvcResult result = mockMvc.perform(
                    testCase.request()
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                ).andReturn();

                int status = result.getResponse().getStatus();

                String contentType =
                    result.getResponse().getContentType();

                String body =
                    result.getResponse().getContentAsString();

                boolean correctStatus =
                    status == testCase.expectedStatus();

                boolean clientError =
                    status >= 400 && status < 500;

                boolean jsonError =
                    hasJsonErrorMessage(contentType, body);

                boolean passed =
                    correctStatus && clientError && jsonError;

                if (status >= 500) {
                    serverErrors++;
                }

                if (passed) {
                    successful++;
                }

                System.out.printf(
                    "Case %02d | %s | Expected: %d | HTTP: %d | JSON error: %s | %s%n",
                    i + 1,
                    testCase.description(),
                    testCase.expectedStatus(),
                    status,
                    jsonError ? "YES" : "NO",
                    passed ? "PASS" : "FAIL"
                );

                if (!passed) {
                    System.out.println("Response body: " + body);
                }

            } catch (Exception exception) {

                System.out.printf(
                    "Case %02d | %s | EXCEPTION | FAIL%n",
                    i + 1,
                    testCase.description()
                );

                System.out.println(exception.getMessage());
            }
        }

        int total = testCases.size();
        int failed = total - successful;

        double accuracy =
            successful * 100.0 / total;

        System.out.println("--------------------------------------");
        System.out.printf("Total tested: %d%n", total);
        System.out.printf("Correctly handled: %d/%d%n", successful, total);
        System.out.printf("Failed: %d%n", failed);
        System.out.printf("HTTP 5xx responses: %d%n", serverErrors);
        System.out.printf("Error handling accuracy: %.2f%%%n", accuracy);
        System.out.println("Acceptance target: 100%");
        System.out.println("======================================");

        assertTrue(total >= 10);
        assertEquals(0, serverErrors);
        assertEquals(100.0, accuracy, 0.001);
    }

    private boolean hasJsonErrorMessage(
            String contentType, String body) {

        if (contentType == null ||
            body == null ||
            body.isBlank()) {
            return false;
        }

        try {

            MediaType type =
                MediaType.parseMediaType(contentType);

            boolean isJson =
                MediaType.APPLICATION_JSON.isCompatibleWith(type)
                || type.getSubtype().endsWith("+json");

            if (!isJson) {
                return false;
            }

            var json = jsonMapper.readTree(body);

            if (!json.isObject()) {
                return false;
            }

            for (String field :
                    List.of("message", "error", "detail", "title")) {

                var value = json.get(field);

                if (value != null &&
                    value.isString() &&
                    !value.asText().isBlank()) {
                    return true;
                }
            }

            return false;

        } catch (Exception exception) {
            return false;
        }
    }
}

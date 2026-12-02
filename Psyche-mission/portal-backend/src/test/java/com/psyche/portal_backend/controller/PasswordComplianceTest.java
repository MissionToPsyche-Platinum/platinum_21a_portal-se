
package com.psyche.portal_backend.controller;

import com.psyche.portal_backend.model.User;
import com.psyche.portal_backend.repository.UserRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.UUID;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PasswordComplianceTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void tenAccountsMeetPasswordHashingRequirements()
            throws Exception {

        int totalAccounts = 10;

        int registeredCorrectly = 0;
        int correctlyHashed = 0;
        int validLogins = 0;
        int rejectedInvalidLogins = 0;
        int fullyCompliant = 0;

        Set<String> uniqueHashes = new HashSet<>();

        String runId = UUID.randomUUID()
            .toString()
            .substring(0, 8);

        //use the same password to verify
        // that BCrypt generates different hashes.
        String password = "QA-TestPassword123!";
        String incorrectPassword = "IncorrectPassword456!";

        System.out.println();
        System.out.println("======================================");
        System.out.println("Metric #9: Password Compliance");
        System.out.println("======================================");
        System.out.println("Total test accounts: " + totalAccounts);

        for (int i = 1; i <= totalAccounts; i++) {

            String username = "qa9_" + runId + "_" + i;
            String email = username + "@example.com";

            //register the account using the real API
            String registrationJson =
                jsonMapper.writeValueAsString(Map.of("username", username, "email", email,"password", password));

            MvcResult registrationResult = mockMvc.perform(post("/api/users").with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(registrationJson)).andReturn();

            int registrationStatus = registrationResult.getResponse().getStatus();

            boolean registrationPassed = registrationStatus == 201;

            if (registrationPassed) {
                registeredCorrectly++;
            } else {
                System.out.printf("Case %02d | Registration HTTP: %d | FAIL%n",i, registrationStatus);
                continue;
            }

            //flush and reload the account from PostgreSQL
            entityManager.flush();
            entityManager.clear();

            User savedUser = userRepository.findByUsername(username).orElseThrow();

            String storedHash = savedUser.getPassword();

            //verify BCrypt format and password matching
            boolean isBCrypt = storedHash != null && storedHash.matches("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");

            boolean notPlaintext = storedHash != null &&
                !password.equals(storedHash);

            boolean correctPasswordMatches = isBCrypt && bcrypt.matches(password, storedHash);

            boolean incorrectPasswordRejected = isBCrypt && !bcrypt.matches(incorrectPassword, storedHash);

            boolean uniqueHash = isBCrypt && uniqueHashes.add(storedHash);

            boolean hashingPassed = isBCrypt && notPlaintext && correctPasswordMatches && incorrectPasswordRejected &&
                                     uniqueHash;

            if (hashingPassed) {
                correctlyHashed++;
            }

            //authenticate using the correct password
            String validLoginJson = jsonMapper.writeValueAsString(Map.of("username", username,"password", password));

            MvcResult validLoginResult = mockMvc.perform(post("/api/users/login").with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(validLoginJson)).andReturn();

            int validLoginStatus = validLoginResult.getResponse().getStatus();

            //verify that successful login establishes
            // an authenticated session for the correct user
            MockHttpSession session = (MockHttpSession)
                validLoginResult.getRequest().getSession(false);

            boolean validLoginPassed = false;

            if (validLoginStatus == 200 && session != null) {

                MvcResult meResult = mockMvc.perform(get("/api/auth/me").session(session)).andReturn();

                if (meResult.getResponse().getStatus() == 200) {

                    var meJson = jsonMapper.readTree(meResult.getResponse().getContentAsString());

                    validLoginPassed = username.equals(meJson.path("username").asText());
                }
            }

            if (validLoginPassed) {
                validLogins++;
            }

            //attempt login with an incorrect password
            // do not reuse the authenticated session
            String invalidLoginJson = jsonMapper.writeValueAsString(Map.of("username", username,"password",
                                       incorrectPassword));

            MvcResult invalidLoginResult = mockMvc.perform(post("/api/users/login").with(csrf())
                                            .contentType(MediaType.APPLICATION_JSON)
                                            .content(invalidLoginJson)).andReturn();

            int invalidLoginStatus = invalidLoginResult.getResponse().getStatus();

            boolean invalidLoginPassed = invalidLoginStatus == 401;

            if (invalidLoginPassed) {
                rejectedInvalidLogins++;
            }

            //determine overall account compliance
            boolean passed = registrationPassed && hashingPassed && validLoginPassed && invalidLoginPassed;

            if (passed) {
                fullyCompliant++;
            }

            System.out.printf("Case %02d | Registration: %d | BCrypt: %s | " + "Unique hash: %s | Valid login: %d | " +
                              "Session verified: %s | Invalid login: %d | %s%n",i, registrationStatus,
                              hashingPassed ? "YES" : "NO", uniqueHash ? "YES" : "NO", validLoginStatus,
                               validLoginPassed ? "YES" : "NO", invalidLoginStatus, passed ? "PASS" : "FAIL" );
        }

        double compliance = fullyCompliant * 100.0 / totalAccounts;

        System.out.println("--------------------------------------");

        System.out.printf("Accounts registered: %d/%d%n", registeredCorrectly, totalAccounts);

        System.out.printf("Correctly hashed passwords: %d/%d%n", correctlyHashed, totalAccounts);

        System.out.printf("Unique BCrypt hashes: %d/%d%n", uniqueHashes.size(), totalAccounts);

        System.out.printf("Successful valid logins: %d/%d%n", validLogins, totalAccounts);

        System.out.printf("Rejected invalid logins: %d/%d%n", rejectedInvalidLogins, totalAccounts);

        System.out.printf("Fully compliant accounts: %d/%d%n", fullyCompliant, totalAccounts);

        System.out.printf("Failed accounts: %d%n", totalAccounts - fullyCompliant);

        System.out.printf("Password hashing compliance: %.2f%%%n",compliance);

        System.out.println("Acceptance target: 100%");
        System.out.println("======================================");

        assertEquals(totalAccounts, registeredCorrectly);
        assertEquals(totalAccounts, correctlyHashed);
        assertEquals(totalAccounts, uniqueHashes.size());
        assertEquals(totalAccounts, validLogins);
        assertEquals(totalAccounts, rejectedInvalidLogins);
        assertEquals(100.0, compliance, 0.001);
    }
}

package com.apiforge;

import com.apiforge.entity.*;
import com.apiforge.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiForgeIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ApiUsageLogRepository usageLogRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String viewerToken;

    @BeforeEach
    void setup() throws Exception {
        usageLogRepository.deleteAll();
        auditLogRepository.deleteAll();
        projectRepository.deleteAll();
        userRepository.deleteAll();

        createTestUser("Admin User", "admin@test.local", "Test@1234", Role.ADMIN);
        createTestUser("Viewer User", "viewer@test.local", "Test@1234", Role.VIEWER);

        adminToken = loginAndGetToken("admin@test.local", "Test@1234");
        viewerToken = loginAndGetToken("viewer@test.local", "Test@1234");
    }

    @Test
    void fullWorkflowAuthRbacKeysGatewayRateLimitAndAnalytics() throws Exception {
        // 1. Unauthenticated returns 401
        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isUnauthorized());

        // 2. Viewer cannot create project (403)
        mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Blocked\",\"description\":\"No access\"}"))
                .andExpect(status().isForbidden());

        // 3. Admin creates project
        MvcResult projRes = mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Billing API\",\"description\":\"Invoices\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long projectId = objectMapper.readTree(projRes.getResponse().getContentAsString()).get("id").asLong();

        // 4. Viewer cannot access unassigned project (403)
        mockMvc.perform(get("/api/projects/" + projectId)
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isForbidden());

        // 5. Admin creates DEVELOPMENT environment with rate limit = 2
        MvcResult envRes = mockMvc.perform(post("/api/projects/" + projectId + "/environments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Dev\",\"environmentType\":\"DEVELOPMENT\",\"baseUrl\":\"http://localhost:8080/gateway/" + projectId + "/development\",\"description\":\"Dev\",\"rateLimit\":2}"))
                .andExpect(status().isCreated())
                .andReturn();
        long envId = objectMapper.readTree(envRes.getResponse().getContentAsString()).get("id").asLong();

        // 6. Admin generates API key scoped to read:products
        MvcResult keyRes = mockMvc.perform(post("/api/projects/" + projectId + "/keys")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test Key\",\"environmentId\":" + envId + ",\"scopes\":[\"read:products\"]}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode keyJson = objectMapper.readTree(keyRes.getResponse().getContentAsString());
        String rawKey = keyJson.get("rawKey").asText();
        long keyId = keyJson.get("apiKey").get("id").asLong();
        assertThat(rawKey).startsWith("af_dev_");

        // 7. Valid gateway call -> 200
        mockMvc.perform(get("/gateway/" + projectId + "/development/products")
                        .header("X-API-Key", rawKey))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());

        // 8. Missing scope -> 403
        mockMvc.perform(get("/gateway/" + projectId + "/development/users")
                        .header("X-API-Key", rawKey))
                .andExpect(status().isForbidden());

        // 9. Second allowed call (2/2) -> 200, then third allowed call exceeds rate limit -> 429
        mockMvc.perform(get("/gateway/" + projectId + "/development/products")
                        .header("X-API-Key", rawKey))
                .andExpect(status().isOk());

        mockMvc.perform(get("/gateway/" + projectId + "/development/products")
                        .header("X-API-Key", rawKey))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));

        // 10. Revoke key -> subsequent call rejected with 401
        mockMvc.perform(patch("/api/keys/" + keyId + "/revoke")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVOKED"));

        mockMvc.perform(get("/gateway/" + projectId + "/development/products")
                        .header("X-API-Key", rawKey))
                .andExpect(status().isUnauthorized());

        // 11. Analytics & audit logs reflect recorded activity
        mockMvc.perform(get("/api/analytics/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRequests").value(5));

        assertThat(auditLogRepository.count()).isGreaterThanOrEqualTo(4);
    }

    private void createTestUser(String name, String email, String pass, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(pass));
        u.setGlobalRole(role);
        u.setStatus(UserStatus.ACTIVE);
        userRepository.save(u);
    }

    private String loginAndGetToken(String email, String pass) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + pass + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }
}

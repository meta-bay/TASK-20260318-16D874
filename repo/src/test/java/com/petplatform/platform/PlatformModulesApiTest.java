package com.petplatform.platform;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petplatform.auth.domain.UserAccount;
import com.petplatform.auth.repository.AccessTokenBlacklistRepository;
import com.petplatform.auth.repository.RefreshTokenRepository;
import com.petplatform.auth.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
    "auth.jwt.secret=ZmFrZS1zZWNyZXQtZm9yLXBsYXRmb3JtLWFwaS10ZXN0aW5nLXNlY3JldA==",
    "auth.jwt.access-token-expiration-seconds=7200",
    "auth.jwt.refresh-token-expiration-seconds=3600"
})
class PlatformModulesApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private AccessTokenBlacklistRepository accessTokenBlacklistRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        accessTokenBlacklistRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userAccountRepository.deleteAll();

        createUser("admin", "Admin1234", "ADMIN");
        createUser("merchant1", "Merchant123", "MERCHANT");
        createUser("reviewer1", "Reviewer123", "REVIEWER");
    }

    @Test
    void shouldCoverMessagingNotificationCookingAchievementReportingAndSecurityFlows() throws Exception {
        String merchantToken = loginAndExtractAccessToken("merchant1", "Merchant123");
        String adminToken = loginAndExtractAccessToken("admin", "Admin1234");
        String reviewerToken = loginAndExtractAccessToken("reviewer1", "Reviewer123");

        String sessionBody = mockMvc.perform(post("/api/im/sessions")
                .header("Authorization", "Bearer " + merchantToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"ONE_ON_ONE\",\"participantIds\":[1]}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        Long sessionId = objectMapper.readTree(sessionBody).path("data").path("id").asLong();

        mockMvc.perform(post("/api/im/sessions/{sessionId}/messages", sessionId)
                .header("Authorization", "Bearer " + merchantToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"TEXT\",\"content\":\"hello\"}"))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/notifications")
                .header("Authorization", "Bearer " + merchantToken))
            .andExpect(status().isOk());

        String processBody = mockMvc.perform(post("/api/cooking/processes")
                .header("Authorization", "Bearer " + merchantToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Roast\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        Long processId = objectMapper.readTree(processBody).path("data").path("id").asLong();

        mockMvc.perform(post("/api/cooking/executions")
                .header("Authorization", "Bearer " + merchantToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"processId\":" + processId + "}"))
            .andExpect(status().isCreated());

        String achievementBody = mockMvc.perform(post("/api/achievements")
                .header("Authorization", "Bearer " + merchantToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Q1\",\"period\":\"2026-Q1\",\"responsiblePerson\":\"Alice\",\"conclusion\":\"Done\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        Long achievementId = objectMapper.readTree(achievementBody).path("data").path("id").asLong();

        mockMvc.perform(put("/api/achievements/{id}/review", achievementId)
                .header("Authorization", "Bearer " + reviewerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"APPROVED\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/reports/indicators")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Orders\"}"))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/approvals")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"operationType\":\"ROLE_CHANGE\",\"operationPayload\":\"{}\"}"))
            .andExpect(status().isOk());
    }

    private void createUser(String username, String password, String role) {
        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRoleCode(role);
        userAccountRepository.save(user);
    }

    private String loginAndExtractAccessToken(String username, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        JsonNode root = objectMapper.readTree(body);
        String accessToken = root.path("data").path("accessToken").asText();
        assertThat(accessToken).isNotBlank();
        return accessToken;
    }
}

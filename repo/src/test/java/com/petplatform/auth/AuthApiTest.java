package com.petplatform.auth;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
    "auth.jwt.secret=ZmFrZS1zZWNyZXQtZm9yLXRlc3Rpbmctb25seS1hdXRoLW1vZHVsZS1zZWNyZXQ=",
    "auth.jwt.access-token-expiration-seconds=5",
    "auth.jwt.refresh-token-expiration-seconds=3600"
})
class AuthApiTest {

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

        UserAccount user = new UserAccount();
        user.setUsername("admin");
        user.setPasswordHash(passwordEncoder.encode("Admin1234"));
        user.setRoleCode("ADMIN");
        userAccountRepository.save(user);
    }

    @Test
    void shouldLoginSuccessfullyAndReturnTokens() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"Admin1234\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
            .andExpect(jsonPath("$.data.tokenType").value("Bearer"));
    }

    @Test
    void shouldLockAccountAfterFiveFailedAttempts() throws Exception {
        for (int i = 1; i <= 4; i++) {
            mockMvc.perform(post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"username\":\"admin\",\"password\":\"Wrong1234\"}"))
                .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"Wrong1234\"}"))
            .andExpect(status().isLocked())
            .andExpect(jsonPath("$.code").value(423))
            .andExpect(jsonPath("$.data.lockout_expires_at").exists());
    }

    @Test
    void shouldReturnLockedEvenWithCorrectPasswordWhenAccountIsLocked() throws Exception {
        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"username\":\"admin\",\"password\":\"Wrong1234\"}"));
        }

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"Admin1234\"}"))
            .andExpect(status().isLocked())
            .andExpect(jsonPath("$.code").value(423));
    }

    @Test
    void shouldAllowProtectedEndpointWithValidJwt() throws Exception {
        String accessToken = loginAndExtract("accessToken");

        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.username").value("admin"));
    }

    @Test
    void shouldRejectProtectedEndpointWithInvalidJwt() throws Exception {
        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer invalid.token.value"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void shouldRejectExpiredJwt() throws Exception {
        String accessToken = loginAndExtract("accessToken");
        Thread.sleep(5500L);

        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.msg").value("Token expired"));
    }

    @Test
    void shouldRefreshAccessToken() throws Exception {
        String refreshToken = loginAndExtract("refreshToken");

        mockMvc.perform(post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.data.tokenType").value("Bearer"));
    }

    @Test
    void shouldInvalidateAccessTokenAfterLogout() throws Exception {
        String accessToken = loginAndExtract("accessToken");
        String refreshToken = loginAndExtract("refreshToken");

        mockMvc.perform(post("/api/auth/logout")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.msg").value("Token invalidated"));
    }

    private String loginAndExtract(String fieldName) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"Admin1234\"}"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

        JsonNode root = objectMapper.readTree(body);
        String value = root.path("data").path(fieldName).asText();
        assertThat(value).isNotBlank();
        return value;
    }
}

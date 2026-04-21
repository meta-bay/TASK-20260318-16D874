package com.petplatform.user;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
    "auth.jwt.secret=ZmFrZS1zZWNyZXQtZm9yLXVzZXItbW9kdWxlLXRlc3Rpbmctb25seS1zZWNyZXQ=",
    "auth.jwt.access-token-expiration-seconds=7200",
    "auth.jwt.refresh-token-expiration-seconds=3600"
})
class UserApiTest {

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
    }

    @Test
    void adminShouldCreateUser() throws Exception {
        String adminToken = loginAndExtractAccessToken("admin", "Admin1234");

        mockMvc.perform(post("/api/users")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"buyer1\",\"password\":\"Buyer1234\",\"role\":\"BUYER\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.code").value(201))
            .andExpect(jsonPath("$.msg").value("User created"))
            .andExpect(jsonPath("$.data.username").value("buyer1"));
    }

    @Test
    void nonAdminShouldBeForbiddenCreatingUser() throws Exception {
        String merchantToken = loginAndExtractAccessToken("merchant1", "Merchant123");

        mockMvc.perform(post("/api/users")
                .header("Authorization", "Bearer " + merchantToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"buyer1\",\"password\":\"Buyer1234\",\"role\":\"BUYER\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnConflictForDuplicateUsername() throws Exception {
        String adminToken = loginAndExtractAccessToken("admin", "Admin1234");

        mockMvc.perform(post("/api/users")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"merchant1\",\"password\":\"Buyer1234\",\"role\":\"BUYER\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value(409));
    }

    @Test
    void shouldListUsersForAdmin() throws Exception {
        String adminToken = loginAndExtractAccessToken("admin", "Admin1234");

        mockMvc.perform(get("/api/users")
                .header("Authorization", "Bearer " + adminToken)
                .param("role", "MERCHANT"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.items[0].role").value("MERCHANT"));
    }

    @Test
    void shouldReturnSelfProfile() throws Exception {
        String merchantToken = loginAndExtractAccessToken("merchant1", "Merchant123");

        mockMvc.perform(get("/api/users/me")
                .header("Authorization", "Bearer " + merchantToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.username").value("merchant1"))
            .andExpect(jsonPath("$.data.role").value("MERCHANT"));
    }

    @Test
    void adminShouldUpdateAndDeleteUser() throws Exception {
        String adminToken = loginAndExtractAccessToken("admin", "Admin1234");
        Long targetId = userAccountRepository.findByUsernameIgnoreCase("merchant1").orElseThrow().getId();

        mockMvc.perform(put("/api/users/{id}", targetId)
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"REVIEWER\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.role").value("REVIEWER"));

        mockMvc.perform(delete("/api/users/{id}", targetId)
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void shouldListRolesForAdmin() throws Exception {
        String adminToken = loginAndExtractAccessToken("admin", "Admin1234");

        mockMvc.perform(get("/api/users/roles")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.roles").isArray());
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
            .andReturn()
            .getResponse()
            .getContentAsString();

        JsonNode root = objectMapper.readTree(body);
        String accessToken = root.path("data").path("accessToken").asText();
        assertThat(accessToken).isNotBlank();
        return accessToken;
    }
}

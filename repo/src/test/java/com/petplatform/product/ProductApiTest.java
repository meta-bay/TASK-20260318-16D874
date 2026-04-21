package com.petplatform.product;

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
    "auth.jwt.secret=ZmFrZS1zZWNyZXQtZm9yLXByb2R1Y3QtdGVzdGluZy1tb2R1bGUtc2VjcmV0",
    "auth.jwt.access-token-expiration-seconds=7200",
    "auth.jwt.refresh-token-expiration-seconds=3600"
})
class ProductApiTest {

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
    void shouldCreateCategoryBrandAttributeAndProduct() throws Exception {
        String token = loginAndExtractAccessToken("merchant1", "Merchant123");

        String categoryBody = mockMvc.perform(post("/api/categories")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Pet Food\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        Long categoryId = objectMapper.readTree(categoryBody).path("data").path("id").asLong();

        String brandBody = mockMvc.perform(post("/api/brands")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Acme\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        Long brandId = objectMapper.readTree(brandBody).path("data").path("id").asLong();

        mockMvc.perform(post("/api/attributes")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Size\",\"type\":\"ENUM\",\"values\":[\"S\",\"M\"]}"))
            .andExpect(status().isCreated());

        String spuBody = mockMvc.perform(post("/api/products")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productCode\":\"P-001\",\"name\":\"Dog Food\",\"categoryId\":" + categoryId + ",\"brandId\":" + brandId + "}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.status").value("DRAFT"))
            .andReturn().getResponse().getContentAsString();
        Long spuId = objectMapper.readTree(spuBody).path("data").path("id").asLong();

        String skuBody = mockMvc.perform(post("/api/products/{spuId}/skus", spuId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"barcode\":\"B001\",\"price\":99.99,\"stock\":20}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        Long skuId = objectMapper.readTree(skuBody).path("data").path("id").asLong();

        mockMvc.perform(get("/api/products/skus/{skuId}/inventory", skuId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.stock").value(20));
    }

    @Test
    void shouldRejectFifthLevelCategory() throws Exception {
        String token = loginAndExtractAccessToken("merchant1", "Merchant123");

        Long parent = null;
        for (int i = 1; i <= 4; i++) {
            String body = mockMvc.perform(post("/api/categories")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(parent == null ? "{\"name\":\"L" + i + "\"}" : "{\"name\":\"L" + i + "\",\"parentId\":" + parent + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
            parent = objectMapper.readTree(body).path("data").path("id").asLong();
        }

        mockMvc.perform(post("/api/categories")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"L5\",\"parentId\":" + parent + "}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.msg").value("Category depth cannot exceed 4 levels"));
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

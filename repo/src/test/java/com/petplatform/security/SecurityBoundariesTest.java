package com.petplatform.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petplatform.auth.domain.UserAccount;
import com.petplatform.auth.repository.AccessTokenBlacklistRepository;
import com.petplatform.auth.repository.RefreshTokenRepository;
import com.petplatform.auth.repository.UserAccountRepository;
import com.petplatform.product.domain.Brand;
import com.petplatform.product.domain.Category;
import com.petplatform.product.domain.Sku;
import com.petplatform.product.domain.Spu;
import com.petplatform.product.repository.BrandRepository;
import com.petplatform.product.repository.CategoryRepository;
import com.petplatform.product.repository.SkuRepository;
import com.petplatform.product.repository.SpuRepository;
import com.petplatform.achievement.domain.AchievementReport;
import com.petplatform.achievement.repository.AchievementReportRepository;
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

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
    "auth.jwt.secret=ZmFrZS1zZWNyZXQtZm9yLXNlY3VyaXR5LWJvdW5kYXJpZXMtdGVzdC1zZWNyZXQ=",
    "auth.jwt.access-token-expiration-seconds=7200",
    "auth.jwt.refresh-token-expiration-seconds=3600"
})
class SecurityBoundariesTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private SpuRepository spuRepository;

    @Autowired
    private SkuRepository skuRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private AchievementReportRepository achievementReportRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long merchant1Id;
    private Long merchant2Id;
    private Long buyerId;
    private Long sku1Id;
    private Long achievement1Id;

    @BeforeEach
    void setUp() {
        achievementReportRepository.deleteAll();
        skuRepository.deleteAll();
        spuRepository.deleteAll();
        brandRepository.deleteAll();
        categoryRepository.deleteAll();
        userAccountRepository.deleteAll();

        merchant1Id = createUser("merchant1", "MERCHANT");
        merchant2Id = createUser("merchant2", "MERCHANT");
        buyerId = createUser("buyer", "BUYER");

        Category cat = new Category();
        cat.setName("Cat1");
        cat.setDepth((byte) 1);
        cat = categoryRepository.save(cat);

        Brand brand = new Brand();
        brand.setName("Brand1");
        brand = brandRepository.save(brand);

        Spu spu = new Spu();
        spu.setProductCode("P1");
        spu.setName("Product 1");
        spu.setCategoryId(cat.getId());
        spu.setBrandId(brand.getId());
        spu.setMerchantId(merchant1Id);
        spu.setStatus("PUBLISHED");
        spu = spuRepository.save(spu);

        Sku sku = new Sku();
        sku.setSpuId(spu.getId());
        sku.setBarcode("B1");
        sku.setPrice(BigDecimal.TEN);
        sku.setStock(100);
        sku = skuRepository.save(sku);
        sku1Id = sku.getId();

        AchievementReport report = new AchievementReport();
        report.setTitle("Report 1");
        report.setPeriod("2026-Q1");
        report.setResponsiblePerson("Alice");
        report.setConclusion("Done");
        report.setSubmitterId(merchant1Id);
        report = achievementReportRepository.save(report);
        achievement1Id = report.getId();
    }

    @Test
    void shouldRejectInventoryAdjustmentByBuyer() throws Exception {
        String token = login("buyer", "Password123");
        mockMvc.perform(post("/api/products/skus/{skuId}/inventory/adjust", sku1Id)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"delta\":10,\"reason\":\"test\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectInventoryAdjustmentByOtherMerchant() throws Exception {
        String token = login("merchant2", "Password123");
        mockMvc.perform(post("/api/products/skus/{skuId}/inventory/adjust", sku1Id)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"delta\":10,\"reason\":\"test\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowInventoryAdjustmentByOwner() throws Exception {
        String token = login("merchant1", "Password123");
        mockMvc.perform(post("/api/products/skus/{skuId}/inventory/adjust", sku1Id)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"delta\":10,\"reason\":\"test\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void shouldRejectAchievementDetailByOtherMerchant() throws Exception {
        String token = login("merchant2", "Password123");
        mockMvc.perform(get("/api/achievements/{id}", achievement1Id)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAchievementDetailByOwner() throws Exception {
        String token = login("merchant1", "Password123");
        mockMvc.perform(get("/api/achievements/{id}", achievement1Id)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());
    }

    private Long createUser(String username, String role) {
        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode("Password123"));
        user.setRoleCode(role);
        return userAccountRepository.save(user).getId();
    }

    private String login(String username, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("accessToken").asText();
    }
}

package com.shubh.inventory.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class SecurityRulesTest {

    private static final String VALID_PRODUCT =
            "{\"name\":\"Laptop\",\"sku\":\"LAP-001\",\"price\":55000}";

    @Autowired private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())          // the real security filters
                .build();
    }

    @Test
    void noLogin_isRefusedWith401_inTheStandardShape() throws Exception {
        mockMvc.perform(get("/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Basic realm=\"inventory\""))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_cannotCreateProducts() throws Exception {
        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PRODUCT))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_cannotUpdateOrDeleteProducts() throws Exception {
        mockMvc.perform(put("/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PRODUCT))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/products/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_cannotCreateUsers() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"abc\",\"password\":\"password123\",\"role\":\"STAFF\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_canReadProducts() throws Exception {
        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/products/low-stock"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_isAllowedToMoveStock_soOnlyValidationStopsAnEmptyBody() throws Exception {
        mockMvc.perform(post("/products/1/stock-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())      // 400, not 403
                .andExpect(jsonPath("$.fieldErrors[0].field").value("quantity"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void admin_getsPastSecurity_soOnlyValidationStopsAnEmptyBody() throws Exception {
        // 400 (not 403) also proves CSRF is switched off
        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    @Test
    @WithMockUser(username = "staff1", roles = "STAFF")
    void me_returnsTheUsernameAndRoleWithoutThePrefix() throws Exception {
        mockMvc.perform(get("/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("staff1"))
                .andExpect(jsonPath("$.roles[0]").value("STAFF"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void unknownUrl_isA404_notA500() throws Exception {
        mockMvc.perform(get("/nothing"))
                .andExpect(status().isNotFound());
    }
}
package com.e_commerce.rest.controllers;

import com.e_commerce.rest.TestContainerConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full application context, so springdoc and the real security rules are both loaded.
 * Guards against a later SecurityConfig change hiding the API docs behind a login.
 */
@Import(TestContainerConfig.class)
@SpringBootTest
@AutoConfigureMockMvc
public class ApiDocsAccessTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiDocs_shouldBeReachableWithoutToken() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("E-Commerce API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @Test
    void swaggerUi_shouldBeReachableWithoutToken() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void protectedEndpoint_shouldStillRequireToken() throws Exception {
        // opening up the docs must not open up the API itself
        mockMvc.perform(get("/api/product/products"))
                .andExpect(status().isUnauthorized());
    }
}

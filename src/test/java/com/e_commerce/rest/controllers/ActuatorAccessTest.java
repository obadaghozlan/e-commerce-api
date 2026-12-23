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
 * A hosting platform calls the health endpoint without a token, so it must be public.
 * The other Actuator endpoints can reveal sensitive data, so they must stay protected.
 */
@Import(TestContainerConfig.class)
@SpringBootTest
@AutoConfigureMockMvc
public class ActuatorAccessTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void health_shouldBeUpWithoutToken_andHideDetails() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                // details would show the database type and disk paths to everyone
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test
    void otherActuatorEndpoints_shouldRequireToken() throws Exception {
        // fails if someone opens up /actuator/** in SecurityConfig
        mockMvc.perform(get("/actuator/env"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/heapdump"))
                .andExpect(status().isUnauthorized());
    }
}

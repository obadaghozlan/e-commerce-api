package com.e_commerce.rest.controllers;

import com.e_commerce.rest.controller.UserController;
import com.e_commerce.rest.security.CustomUserDetailService;
import com.e_commerce.rest.security.JwtUtil;
import com.e_commerce.rest.security.SecurityConfig;
import com.e_commerce.rest.services.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Mistakes by the client must return a 4xx and stay out of the error log.
 * Unexpected errors must return a 500 without details, but be logged in full.
 */
@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
@ExtendWith(OutputCaptureExtension.class)
public class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private CustomUserDetailService customUserDetailService;

    @Test
    @WithMockUser
    void unknownUrl_shouldReturnNotFound(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("URL not found"));

        assertFalse(output.getAll().contains("ERROR"));
    }

    @Test
    void wrongHttpMethod_shouldReturnMethodNotAllowed(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/api/auth/login"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        assertFalse(output.getAll().contains("ERROR"));
    }

    @Test
    void wrongContentType_shouldReturnUnsupportedMediaType(CapturedOutput output) throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));

        assertFalse(output.getAll().contains("ERROR"));
    }

    @Test
    void unexpectedError_shouldHideDetailsFromClient_butLogThem(CapturedOutput output) throws Exception {
        when(userService.registerUser(any())).thenThrow(new IllegalStateException("internal detail"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationWithPassword("passwordtest123")))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Something went wrong"));

        assertTrue(output.getAll().contains("ERROR"));
        assertTrue(output.getAll().contains("IllegalStateException: internal detail"));
    }

    @Test
    void rejectedPassword_shouldNeverBeLogged(CapturedOutput output) throws Exception {
        // the validation exception contains the rejected value, so logging it would leak the password
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationWithPassword("tooshort1")))
                .andExpect(status().isBadRequest());

        assertFalse(output.getAll().contains("tooshort1"));
    }

    private String registrationWithPassword(String password) {
        return "{\"name\": \"Test\", \"email\": \"test@example.com\", \"lastName\": \"User\", \"username\": \"usertest\", \"password\": \"" + password + "\"}";
    }
}

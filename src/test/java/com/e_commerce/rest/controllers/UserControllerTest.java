package com.e_commerce.rest.controllers;

import org.springframework.security.authentication.BadCredentialsException;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import com.e_commerce.rest.controller.UserController;
import com.e_commerce.rest.exception.UsernameAlreadyExistsException;
import com.e_commerce.rest.security.CustomUserDetailService;
import com.e_commerce.rest.security.JwtUtil;
import com.e_commerce.rest.security.SecurityConfig;
import com.e_commerce.rest.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.dao.DataIntegrityViolationException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
public class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private CustomUserDetailService customUserDetailService;

    private static final String VALID_REGISTRATION =
            "{\"name\": \"Test\", \"email\": \"test@example.com\", \"lastName\": \"User\", \"username\": \"usertest\", \"password\": \"passwordtest123\"}";

    @Test
    void register_shouldReturnCreated_whenRequestIsValid() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REGISTRATION))
                .andExpect(status().isCreated());
    }

    @Test
    void register_shouldReturnConflict_whenUsernameIsTaken() throws Exception {
        when(userService.registerUser(any())).thenThrow(new UsernameAlreadyExistsException("Username taken"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REGISTRATION))
                .andExpect(status().isConflict());
    }

    @Test
    void register_shouldReturnConflictWithoutSqlDetails_whenDatabaseRejectsDuplicate() throws Exception {
        // two registrations raced past existsByUsername; the unique constraint stops the second one
        when(userService.registerUser(any())).thenThrow(new DataIntegrityViolationException(
                "duplicate key value violates unique constraint \"uk_users_username\""));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REGISTRATION))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Request conflicts with existing data"))
                .andExpect(content().string(not(containsString("constraint"))));
    }

    @Test
    void register_shouldReturnBadRequest_whenPasswordIsTooShort() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Test\", \"email\": \"test@example.com\", \"username\": \"usertest\", \"password\": \"short\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void login_shouldReturnBadRequest_whenFieldsAreBlank() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"\", \"password\": \"\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void login_shouldReturnUnauthorized_whenCredentialsAreWrong() throws Exception {
        when(userService.loginUser(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"usertest\", \"password\": \"wrongpassword\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    void register_shouldReturnBadRequest_whenJsonIsMalformed() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": "))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }
}

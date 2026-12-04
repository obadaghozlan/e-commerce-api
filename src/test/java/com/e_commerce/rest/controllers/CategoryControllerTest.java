package com.e_commerce.rest.controllers;

import com.e_commerce.rest.controller.CategoryController;
import com.e_commerce.rest.dto.categoryDTO.CategoryResponseDTO;
import com.e_commerce.rest.security.CustomUserDetailService;
import com.e_commerce.rest.security.JwtUtil;
import com.e_commerce.rest.security.SecurityConfig;
import com.e_commerce.rest.services.CategoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@Import(SecurityConfig.class)
public class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private CustomUserDetailService customUserDetailService;

    private static final String VALID_CATEGORY =
            "{\"name\": \"Sports\", \"description\": \"Sport equipment\"}";

    private final CategoryResponseDTO sports = new CategoryResponseDTO(1L, "Sports", "Sport equipment");

    @Test
    void getCategories_shouldReturnUnauthorized_sinceUserIsNotLoggedIn() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "bob")
    void getCategories_shouldReturnCategories_sinceUserIsLoggedIn() throws Exception {
        when(categoryService.getCategories()).thenReturn(List.of(sports));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Sports"))
                .andExpect(jsonPath("$[0].products").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "USER")
    void createCategory_shouldReturnForbidden_sinceUserIsNotAdmin() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CATEGORY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(categoryService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCategory_shouldReturnCreatedWithBody_sinceLoggedInIsAdmin() throws Exception {
        when(categoryService.createCategorie(any())).thenReturn(sports);

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CATEGORY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Sports"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCategory_shouldReturnBadRequest_whenNameIsBlank() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"  \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(categoryService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCategory_shouldReturnBadRequest_whenNameIsTooShort() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"ab\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(categoryService);
    }

    @Test
    @WithMockUser(roles = "USER")
    void updateCategory_shouldReturnForbidden_sinceUserIsNotAdmin() throws Exception {
        mockMvc.perform(put("/api/categories/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CATEGORY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(categoryService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateCategory_shouldReturnUpdatedCategory_sinceUserIsAdmin() throws Exception {
        when(categoryService.updateCategorie(eq(1L), any())).thenReturn(sports);

        mockMvc.perform(put("/api/categories/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CATEGORY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sports"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void deleteCategory_shouldReturnForbidden_sinceUserIsNotAdmin() throws Exception {
        mockMvc.perform(delete("/api/categories/1"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(categoryService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteCategory_shouldReturnOk_sinceUserIsAdmin() throws Exception {
        mockMvc.perform(delete("/api/categories/1"))
                .andExpect(status().isOk());
    }
}

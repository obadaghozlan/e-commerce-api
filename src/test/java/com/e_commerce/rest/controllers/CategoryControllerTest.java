package com.e_commerce.rest.controllers;


import com.e_commerce.rest.controller.CategoryController;
import com.e_commerce.rest.entity.Category;
import com.e_commerce.rest.security.CustomUserDetailService;
import com.e_commerce.rest.security.JwtUtil;
import com.e_commerce.rest.security.SecurityConfig;
import com.e_commerce.rest.services.CategorieService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;


import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@Import(SecurityConfig.class)
public class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategorieService categorieService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private CustomUserDetailService customUserDetailService;


    @Test
    void getCategories_shouldReturnUnauthorized_sinceUserIsNotLoggedIn() throws Exception {
        Category category = new Category();
        category.setName("test category");

        when(categorieService.getCategories()).thenReturn(List.of(category));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isUnauthorized());

    }

    @Test
    @WithMockUser(username = "bob")
    void getCategories_shouldReturnCategories_sinceUserIsLoggedIn() throws Exception {
        Category category = new Category();
        category.setName("test category");

        when(categorieService.getCategories()).thenReturn(List.of(category));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void createCategory_shouldReturnForbidden_sinceUserIsNotAdmin() throws Exception {
        Category category = new Category();

        mockMvc.perform(post("/api/categories").
                contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCategory_shouldReturnStatusOk_sinceLoggedInIsAdmin() throws Exception {
        Category category = new Category();

        mockMvc.perform(post("/api/categories")
                .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Test\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void updateCategory_shouldReturnForbidden_sinceUserIsNotAdmin() throws Exception {
        Category category = new Category();

        mockMvc.perform(put("/api/categories/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateCategory_shouldReturnOk_sinceUserIsAdmin() throws Exception {
        Category category = new Category();

        mockMvc.perform(put("/api/categories/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"Test\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void deleteCategory_shouldReturnForbidden_sinceUserIsNotAdmin() throws Exception {
        Category category = new Category();

        mockMvc.perform(delete("/api/categories/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteCategory_shouldReturnOk_sinceUserIsAdmin() throws Exception {
        Category category = new Category();

        mockMvc.perform(delete("/api/categories/1"))
                .andExpect(status().isOk());
    }

}

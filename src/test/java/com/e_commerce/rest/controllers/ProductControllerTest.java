package com.e_commerce.rest.controllers;

import com.e_commerce.rest.controller.ProductController;
import com.e_commerce.rest.entity.Product;
import com.e_commerce.rest.security.CustomUserDetailService;
import com.e_commerce.rest.security.JwtUtil;
import com.e_commerce.rest.security.SecurityConfig;
import com.e_commerce.rest.services.ProductService;
import org.springframework.http.MediaType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.parameters.P;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import(SecurityConfig.class)
public class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private CustomUserDetailService customUserDetailService;


    @Test
    @WithMockUser
    void getProduct_ShouldReturnAllProducts() throws Exception {

        Product fakeProduct = new Product();
        fakeProduct.setProductName("Bottle");
        when(productService.getProducts()).thenReturn(List.of(fakeProduct));

        mockMvc.perform(get("/api/product/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productName").value("Bottle"));

    }

    @Test
    void getProducts_shouldReturnForbidden_whenUserNotLoggedIn() throws Exception {
        Product product = new Product();
        product.setProductName("Bottle");
        when(productService.getProducts()).thenReturn(List.of(product));

        mockMvc.perform(get("/api/product/products"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "USER")
    void createProduct_shouldBlockTheUsersRequest_onlyAdminAccess() throws Exception{

        Product product = new Product();
        product.setProductName("Bottle");

        mockMvc.perform(post("/api/product/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productName\": \"Test\"}"))
                .andExpect(status().isForbidden());

    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProduct_shouldReturnIsCreated_sinceAdminIsLoggedIn() throws Exception{

        Product product = new Product();
        product.setProductName("Admin Product");

        when(productService.createProduct(any())).thenReturn(product);

        mockMvc.perform(post("/api/product/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productName\": \"Test\", \"productPrice\": 10.0, \"stockQuantity\": 5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productName").value("Admin Product"));

    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateProduct_shouldReturnIsCreated_sinceAdminIsLoggedIn() throws Exception {

        Product product = new Product();
        product.setProductName("Bottle");
        when(productService.updateProduct(any())).thenReturn(product);

        mockMvc.perform(put("/api/product/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productName\": \"Test\", \"productPrice\": 5.0, \"stockQuantity\": 10}"))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "USER")
    void updateProduct_shouldReturnIsForbidden_sinceLoggedInIsNotAdmin() throws Exception {
        Product product = new Product();
        product.setProductName("Bottle");

        mockMvc.perform(put("/api/product/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productName\": \"Test\", \"productPrice\": 5.0, \"stockQuantity\": 10}"))
                .andExpect(status().isForbidden());

    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteProduct_shouldReturnStatusOk_sinceAdminIsLoggedIn() throws Exception {
        Product product = new Product();
        product.setProductId(99L);

        mockMvc.perform(delete("/api/product/products/99"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void delelteProduct_shouldReturnStatusForbidden_sinceRoleUserIsLoggedIn() throws Exception {
        Product product = new Product();
        product.setProductId(99L);

        mockMvc.perform(delete("/api/product/products/99"))
                .andExpect(status().isForbidden());
    }


}

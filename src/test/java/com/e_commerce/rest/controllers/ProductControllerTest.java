package com.e_commerce.rest.controllers;

import com.e_commerce.rest.controller.ProductController;
import com.e_commerce.rest.dto.productDTO.ProductResponseDTO;
import com.e_commerce.rest.security.CustomUserDetailService;
import com.e_commerce.rest.security.JwtUtil;
import com.e_commerce.rest.security.SecurityConfig;
import com.e_commerce.rest.services.DescriptionService;
import com.e_commerce.rest.services.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
    private DescriptionService descriptionService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private CustomUserDetailService customUserDetailService;

    private static final String VALID_PRODUCT =
            "{\"productName\": \"Bottle\", \"productPrice\": 10.0, \"stockQuantity\": 5, \"categoryIds\": [1]}";

    private final ProductResponseDTO bottle =
            new ProductResponseDTO(1L, "Bottle", new BigDecimal("10.00"), 5, "A bottle", List.of("Sports"));

    @Test
    @WithMockUser
    void getProducts_shouldReturnAllProducts() throws Exception {
        when(productService.getProducts(0, 20))
                .thenReturn(new PageImpl<>(List.of(bottle), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/api/product/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].productName").value("Bottle"))
                .andExpect(jsonPath("$.content[0].categories[0]").value("Sports"))
                .andExpect(jsonPath("$.content[0].version").doesNotExist());
    }

    @Test
    @WithMockUser
    void getProducts_shouldReturnStablePageShape() throws Exception {
        // 45 products in total, this is page 1 with 20 per page
        when(productService.getProducts(1, 20))
                .thenReturn(new PageImpl<>(List.of(bottle), PageRequest.of(1, 20), 45));

        mockMvc.perform(get("/api/product/products").param("pageNo", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].productName").value("Bottle"))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(45))
                .andExpect(jsonPath("$.page.totalPages").value(3))
                // internal PageImpl fields must not leak into the response
                .andExpect(jsonPath("$.pageable").doesNotExist())
                .andExpect(jsonPath("$.sort").doesNotExist());
    }

    @Test
    @WithMockUser
    void getProducts_shouldPassPageParamsToService() throws Exception {
        when(productService.getProducts(2, 5)).thenReturn(Page.empty());

        mockMvc.perform(get("/api/product/products").param("pageNo", "2").param("pageSize", "5"))
                .andExpect(status().isOk());

        verify(productService).getProducts(2, 5);
    }

    @Test
    void getProducts_shouldReturnUnauthorized_whenUserNotLoggedIn() throws Exception {
        mockMvc.perform(get("/api/product/products"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void createProduct_shouldReturnForbidden_whenUserIsNotAdmin() throws Exception {
        mockMvc.perform(post("/api/product/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PRODUCT))
                .andExpect(status().isForbidden());

        verifyNoInteractions(productService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProduct_shouldReturnCreated_whenAdminSendsValidProduct() throws Exception {
        when(productService.createProduct(any())).thenReturn(bottle);

        mockMvc.perform(post("/api/product/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PRODUCT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productName").value("Bottle"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProduct_shouldReturnBadRequest_whenNameIsBlank() throws Exception {
        assertCreateRejected("{\"productName\": \" \", \"productPrice\": 10.0, \"stockQuantity\": 5}");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProduct_shouldReturnBadRequest_whenPriceIsMissing() throws Exception {
        assertCreateRejected("{\"productName\": \"Bottle\", \"stockQuantity\": 5}");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProduct_shouldReturnBadRequest_whenPriceIsNegative() throws Exception {
        assertCreateRejected("{\"productName\": \"Bottle\", \"productPrice\": -1, \"stockQuantity\": 5}");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProduct_shouldReturnBadRequest_whenStockIsNegative() throws Exception {
        assertCreateRejected("{\"productName\": \"Bottle\", \"productPrice\": 10.0, \"stockQuantity\": -1}");
    }

    private void assertCreateRejected(String body) throws Exception {
        mockMvc.perform(post("/api/product/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateProduct_shouldReturnOk_whenAdminSendsValidProduct() throws Exception {
        when(productService.updateProduct(eq(1L), any())).thenReturn(bottle);

        mockMvc.perform(put("/api/product/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PRODUCT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @WithMockUser(roles = "USER")
    void updateProduct_shouldReturnForbidden_whenUserIsNotAdmin() throws Exception {
        mockMvc.perform(put("/api/product/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PRODUCT))
                .andExpect(status().isForbidden());

        verifyNoInteractions(productService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateProduct_shouldReturnBadRequest_whenBodyIsInvalid() throws Exception {
        mockMvc.perform(put("/api/product/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productName\": \"\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteProduct_shouldReturnOk_whenAdminIsLoggedIn() throws Exception {
        mockMvc.perform(delete("/api/product/products/99"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void deleteProduct_shouldReturnForbidden_whenUserIsNotAdmin() throws Exception {
        mockMvc.perform(delete("/api/product/products/99"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(productService);
    }
}

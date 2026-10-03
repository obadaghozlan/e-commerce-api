package com.e_commerce.rest.controllers;

import com.e_commerce.rest.Status;
import com.e_commerce.rest.controller.OrderController;
import com.e_commerce.rest.dto.OrderRequestDTO;
import com.e_commerce.rest.dto.OrderResponseDTO;
import com.e_commerce.rest.entity.Order;
import com.e_commerce.rest.security.CustomUserDetailService;
import com.e_commerce.rest.security.JwtUtil;
import com.e_commerce.rest.security.SecurityConfig;
import com.e_commerce.rest.services.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;


@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
public class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private CustomUserDetailService customUserDetailService;


    @Test
    void getMyOrders_shouldReturnForbidden_sinceUserIsNotLoggedIn() throws Exception {
        OrderResponseDTO orderResponseDTO = new OrderResponseDTO(1L, 10.0, Status.PREPARATION, LocalDate.now(), List.of());

        when(orderService.getMyOrders()).thenReturn(List.of(orderResponseDTO));

        mockMvc.perform(get("/api/orders/my-orders"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "bob")
    void getMyOrders_shouldReturnOk_sinceUserIsLoggedIn() throws Exception {
        OrderResponseDTO orderResponseDTO = new OrderResponseDTO(1L, 10.0, Status.PREPARATION, LocalDate.now(), List.of());

        when(orderService.getMyOrders()).thenReturn(List.of(orderResponseDTO));

        mockMvc.perform(get("/api/orders/my-orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].totalPrice").value(10.0));
    }

    @Test
    void purchase_shouldReturnForbidden_sinceUserIsNotLoggedIn() throws Exception {

        OrderResponseDTO orderResponseDTO = new OrderResponseDTO(1L, 10.0, Status.PREPARATION, LocalDate.now(), List.of());
        when(orderService.purchase(any())).thenReturn(orderResponseDTO);
        mockMvc.perform(post("/api/orders/purchase"))
                .andExpect(status().isForbidden());

    }

    @Test
    @WithMockUser(username = "bob")
    void purchase_shouldReturnIsCreated_sinceUserIsLoggedIn() throws Exception {

        OrderResponseDTO orderResponseDTO = new OrderResponseDTO(1L, 10.0, Status.PREPARATION, LocalDate.now(), List.of());

        when(orderService.purchase(any())).thenReturn(orderResponseDTO);

        mockMvc.perform(post("/api/orders/purchase")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\": []}"))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.totalPrice").value(10.0));
    }

    @Test
    @WithMockUser(roles = "USER")
    void updateStatus_shouldReturnForbidden_sinceUserIsNotAdmin() throws Exception {
        Order order = new Order();


        when(orderService.updateStatus(any(), any())).thenReturn(order);

        mockMvc.perform(put("/api/orders/1/status"))
                .andExpect(status().isForbidden());
    }


    @Test
    @WithMockUser(roles = "ADMIN")
    void updateStatus_shouldReturnOk_sinceLoggedInUserIsAdmin() throws Exception {
        Order order = new Order();
        order.setStatus(Status.TRANSIT);

        when(orderService.updateStatus(any(), any())).thenReturn(order);

        mockMvc.perform(put("/api/orders/1/status" ))
                .andExpect(status().isOk());

    }


}

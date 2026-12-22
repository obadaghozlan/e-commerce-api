package com.e_commerce.rest.controllers;

import org.springframework.dao.OptimisticLockingFailureException;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import com.e_commerce.rest.Status;
import com.e_commerce.rest.controller.OrderController;
import com.e_commerce.rest.dto.orderDTO.AdminOrderResponseDTO;
import com.e_commerce.rest.dto.orderDTO.OrderItemResponseDTO;
import com.e_commerce.rest.dto.orderDTO.OrderResponseDTO;
import com.e_commerce.rest.exception.ResourceNotFoundException;
import com.e_commerce.rest.security.CustomUserDetailService;
import com.e_commerce.rest.security.JwtUtil;
import com.e_commerce.rest.security.SecurityConfig;
import com.e_commerce.rest.services.OrderService;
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
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
    void getMyOrders_shouldReturnUnauthorized_sinceUserIsNotLoggedIn() throws Exception {
        OrderResponseDTO orderResponseDTO = new OrderResponseDTO(1L, new BigDecimal("10.00"), Status.PREPARATION, LocalDate.now(), List.of());

        mockMvc.perform(get("/api/orders/my-orders"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderService);
    }

    @Test
    @WithMockUser(username = "bob")
    void getMyOrders_shouldReturnOk_sinceUserIsLoggedIn() throws Exception {
        OrderResponseDTO orderResponseDTO = new OrderResponseDTO(1L, new BigDecimal("10.00"), Status.PREPARATION, LocalDate.now(), List.of());

        when(orderService.getMyOrders(0, 20))
                .thenReturn(new PageImpl<>(List.of(orderResponseDTO), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/api/orders/my-orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].totalPrice").value(10.0));
    }

    @Test
    @WithMockUser(username = "bob")
    void getMyOrders_shouldPassPageParamsToService() throws Exception {
        when(orderService.getMyOrders(2, 5)).thenReturn(Page.empty());

        mockMvc.perform(get("/api/orders/my-orders").param("pageNo", "2").param("pageSize", "5"))
                .andExpect(status().isOk());

        verify(orderService).getMyOrders(2, 5);
    }

    @Test
    void purchase_shouldReturnUnauthorized_sinceUserIsNotLoggedIn() throws Exception {

        OrderResponseDTO orderResponseDTO = new OrderResponseDTO(1L, new BigDecimal("10.00"), Status.PREPARATION, LocalDate.now(), List.of());
        when(orderService.purchase(any(), any())).thenReturn(orderResponseDTO);
        mockMvc.perform(post("/api/orders/purchase"))
                .andExpect(status().isUnauthorized());

    }

    @Test
    @WithMockUser(username = "bob")
    void purchase_shouldReturnIsCreated_sinceUserIsLoggedIn() throws Exception {

        OrderResponseDTO orderResponseDTO = new OrderResponseDTO(1L, new BigDecimal("10.00"), Status.PREPARATION, LocalDate.now(), List.of());

        when(orderService.purchase(any(), any())).thenReturn(orderResponseDTO);

        mockMvc.perform(post("/api/orders/purchase")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\": [{\"productId\": 1, \"quantity\": 2}]}"))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.totalPrice").value(10.0));
    }

    @Test
    @WithMockUser(username = "bob")
    void purchase_shouldReturnBadRequest_whenItemsAreMissing() throws Exception {
        assertPurchaseRejected("{}");
    }

    @Test
    @WithMockUser(username = "bob")
    void purchase_shouldReturnBadRequest_whenItemsAreEmpty() throws Exception {
        assertPurchaseRejected("{\"items\": []}");
    }

    @Test
    @WithMockUser(username = "bob")
    void purchase_shouldReturnBadRequest_whenQuantityIsNegative() throws Exception {
        assertPurchaseRejected("{\"items\": [{\"productId\": 1, \"quantity\": -5}]}");
    }

    @Test
    @WithMockUser(username = "bob")
    void purchase_shouldReturnBadRequest_whenQuantityIsZero() throws Exception {
        assertPurchaseRejected("{\"items\": [{\"productId\": 1, \"quantity\": 0}]}");
    }

    @Test
    @WithMockUser(username = "bob")
    void purchase_shouldReturnBadRequest_whenProductIdIsMissing() throws Exception {
        assertPurchaseRejected("{\"items\": [{\"quantity\": 1}]}");
    }

    @Test
    @WithMockUser(username = "bob")
    void purchase_shouldReturnBadRequest_whenItemIsNull() throws Exception {
        assertPurchaseRejected("{\"items\": [null]}");
    }

    private void assertPurchaseRejected(String body) throws Exception {
        mockMvc.perform(post("/api/orders/purchase")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(orderService);
    }

    @Test
    @WithMockUser(roles = "USER")
    void updateStatus_shouldReturnForbidden_sinceUserIsNotAdmin() throws Exception {
        mockMvc.perform(put("/api/orders/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"TRANSIT\"}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(orderService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateStatus_shouldReturnUpdatedOrder_sinceLoggedInUserIsAdmin() throws Exception {
        when(orderService.updateStatus(any(), any()))
                .thenReturn(new OrderResponseDTO(1L, new BigDecimal("10.00"), Status.TRANSIT, LocalDate.now(), List.of()));

        mockMvc.perform(put("/api/orders/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"TRANSIT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TRANSIT"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateStatus_shouldReturnBadRequest_whenStatusIsMissing() throws Exception {
        mockMvc.perform(put("/api/orders/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(orderService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateStatus_shouldReturnBadRequestWithoutInternalDetails_whenStatusIsUnknown() throws Exception {
        mockMvc.perform(put("/api/orders/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"SHIPPED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString("com.e_commerce"))));

        verifyNoInteractions(orderService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateStatus_shouldReturnBadRequest_whenIdIsNotANumber() throws Exception {
        mockMvc.perform(put("/api/orders/abc/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"TRANSIT\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(orderService);
    }

    @Test
    @WithMockUser(username = "bob")
    void purchase_shouldReturnConflict_whenStockChangedMeanwhile() throws Exception {
        when(orderService.purchase(any(), any())).thenThrow(new OptimisticLockingFailureException("stale"));

        mockMvc.perform(post("/api/orders/purchase")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\": [{\"productId\": 1, \"quantity\": 1}]}"))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = "alice")
    void getOrderById_shouldReturnOrder_whenLoggedIn() throws Exception {
        when(orderService.getOrderById(5L)).thenReturn(new OrderResponseDTO(5L, new BigDecimal("20.00"),
                Status.PREPARATION, LocalDate.now(), List.of(new OrderItemResponseDTO(7L, "Bottle", 2, new BigDecimal("10.00")))));

        mockMvc.perform(get("/api/orders/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.listItems[0].productId").value(7));

        verify(orderService).getOrderById(5L);
    }

    @Test
    @WithMockUser(username = "mallory")
    void getOrderById_shouldReturnNotFound_whenServiceSaysNoSuchOrder() throws Exception {
        when(orderService.getOrderById(5L)).thenThrow(new ResourceNotFoundException("No such order exist"));

        mockMvc.perform(get("/api/orders/5"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "alice")
    void getOrderById_shouldReturnBadRequest_whenIdIsNotANumber() throws Exception {
        mockMvc.perform(get("/api/orders/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(orderService);
    }

    @Test
    void getOrderById_shouldReturnUnauthorized_whenNotLoggedIn() throws Exception {
        mockMvc.perform(get("/api/orders/5"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderService);
    }

    @Test
    @WithMockUser(username = "alice")
    void myOrders_shouldStillHitTheListEndpoint_notGetOrderById() throws Exception {
        // "/my-orders" is a literal path, so Spring must prefer it over "/{id}"
        when(orderService.getMyOrders(0, 20)).thenReturn(Page.empty());

        mockMvc.perform(get("/api/orders/my-orders"))
                .andExpect(status().isOk());

        verify(orderService).getMyOrders(0, 20);
    }

    // ---------- GET /api/orders (admin) ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllOrders_shouldReturnEveryOrderWithUsernames_whenAdmin() throws Exception {
        AdminOrderResponseDTO alices = new AdminOrderResponseDTO(7L, "alice", new BigDecimal("20.00"),
                Status.PREPARATION, LocalDate.now(), List.of());
        AdminOrderResponseDTO bobs = new AdminOrderResponseDTO(6L, "bob", new BigDecimal("5.00"),
                Status.TRANSIT, LocalDate.now(), List.of());
        when(orderService.getAllOrders(0, 20))
                .thenReturn(new PageImpl<>(List.of(alices, bobs), PageRequest.of(0, 20), 2));

        mockMvc.perform(get("/api/orders")) // no page params: the defaults must kick in
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("alice"))
                .andExpect(jsonPath("$.content[1].username").value("bob"))
                .andExpect(jsonPath("$.page.totalElements").value(2));

        verify(orderService).getAllOrders(0, 20);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllOrders_shouldPassPageParamsToService() throws Exception {
        when(orderService.getAllOrders(2, 5)).thenReturn(Page.empty());

        mockMvc.perform(get("/api/orders").param("pageNo", "2").param("pageSize", "5"))
                .andExpect(status().isOk());

        verify(orderService).getAllOrders(2, 5);
    }

    @Test
    @WithMockUser(roles = "USER")
    void getAllOrders_shouldReturnForbidden_whenNotAdmin() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(orderService);
    }

    @Test
    void getAllOrders_shouldReturnUnauthorized_whenNotLoggedIn() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderService);
    }

    @Test
    @WithMockUser(roles = "USER")
    void adminRule_shouldNotBlockUsersFromTheirOwnSingleOrder() throws Exception {
        // the admin matcher is the exact path "/api/orders", so "/api/orders/5" must stay open to users
        when(orderService.getOrderById(5L)).thenReturn(new OrderResponseDTO(5L, new BigDecimal("20.00"),
                Status.PREPARATION, LocalDate.now(), List.of()));

        mockMvc.perform(get("/api/orders/5"))
                .andExpect(status().isOk());
    }

    // ---------- Idempotency-Key header ----------

    @Test
    @WithMockUser(username = "bob")
    void purchase_shouldPassIdempotencyKeyToService() throws Exception {
        UUID key = UUID.randomUUID();

        mockMvc.perform(post("/api/orders/purchase")
                        .header("Idempotency-Key", key.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\": [{\"productId\": 1, \"quantity\": 2}]}"))
                .andExpect(status().isCreated());

        verify(orderService).purchase(any(), eq(key));
    }

    @Test
    @WithMockUser(username = "bob")
    void purchase_shouldStillWork_withoutIdempotencyKey() throws Exception {
        mockMvc.perform(post("/api/orders/purchase")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\": [{\"productId\": 1, \"quantity\": 2}]}"))
                .andExpect(status().isCreated());

        verify(orderService).purchase(any(), isNull());
    }

    @Test
    @WithMockUser(username = "bob")
    void purchase_shouldReturnBadRequest_whenIdempotencyKeyIsNotAUuid() throws Exception {
        mockMvc.perform(post("/api/orders/purchase")
                        .header("Idempotency-Key", "not-a-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\": [{\"productId\": 1, \"quantity\": 2}]}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(orderService);
    }
}

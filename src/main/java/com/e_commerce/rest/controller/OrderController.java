package com.e_commerce.rest.controller;

import com.e_commerce.rest.Status;
import com.e_commerce.rest.dto.orderDTO.AdminOrderResponseDTO;
import com.e_commerce.rest.dto.orderDTO.OrderRequestDTO;
import com.e_commerce.rest.dto.orderDTO.OrderResponseDTO;
import com.e_commerce.rest.dto.orderDTO.UpdateStatusRequestDTO;
import com.e_commerce.rest.services.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }


    @GetMapping("")
    @Operation(summary = "Get All Orders for Admin")
    public Page<AdminOrderResponseDTO> getAllOrders (@RequestParam(defaultValue = "0") int pageNo,
                                                     @RequestParam(defaultValue = "20") int pageSize) {
        return orderService.getAllOrders(pageNo, pageSize);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an order by an id")
    public ResponseEntity<OrderResponseDTO> getOrderById (@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getOrderById(id));
    }



    @GetMapping("/my-orders")
    @Operation(summary = "My orders")
    public Page<OrderResponseDTO> getMyOrders(@RequestParam(defaultValue = "0") int pageNo,
                                              @RequestParam(defaultValue = "20") int pageSize) {

        return orderService.getMyOrders(pageNo, pageSize);
    }


    @PostMapping("/purchase")
    @Operation(summary = "Purchase")
    public ResponseEntity<OrderResponseDTO> purchase(@Valid @RequestBody OrderRequestDTO orderReq,
                                                     @RequestHeader(value = "idempotency-key", required = false) UUID idempotencyKey) {
        OrderResponseDTO responseDTO = orderService.purchase(orderReq, idempotencyKey);
        return new ResponseEntity<>(responseDTO, HttpStatus.CREATED);
    }



    @PutMapping("/{id}/status")
    @Operation(summary = "Update order status")
    public ResponseEntity<OrderResponseDTO> updateStatus (@PathVariable Long id, @Valid @RequestBody UpdateStatusRequestDTO statusDTO) {
        return ResponseEntity.ok(orderService.updateStatus(id, statusDTO));

    }
}

package com.e_commerce.rest.controller;

import com.e_commerce.rest.Status;
import com.e_commerce.rest.dto.OrderItemRequestDTO;
import com.e_commerce.rest.dto.OrderRequestDTO;
import com.e_commerce.rest.dto.OrderResponseDTO;
import com.e_commerce.rest.entity.Order;
import com.e_commerce.rest.services.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/my-orders")
    public List<OrderResponseDTO> getMyOrders() {
        return orderService.getMyOrders();
    }


    @PostMapping("/purchase")
    public ResponseEntity<OrderResponseDTO> purchase(@RequestBody OrderRequestDTO orderReq) {
        OrderResponseDTO responseDTO = orderService.purchase(orderReq);
        return new ResponseEntity<>(responseDTO, HttpStatus.CREATED);
    }



    @PutMapping("/orders/{id}/status")
    public ResponseEntity<Order> updateStatus (@PathVariable Long id, Status newStatus) {
        orderService.updateStatus(id, newStatus);
        return new ResponseEntity<>(HttpStatus.OK);

    }
}

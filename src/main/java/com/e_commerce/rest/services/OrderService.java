package com.e_commerce.rest.services;


import com.e_commerce.rest.Status;
import com.e_commerce.rest.dto.orderDTO.*;
import com.e_commerce.rest.entity.Order;
import com.e_commerce.rest.entity.OrderItem;
import com.e_commerce.rest.entity.Product;
import com.e_commerce.rest.entity.User;
import com.e_commerce.rest.exception.InsufficientStockException;
import com.e_commerce.rest.exception.ResourceNotFoundException;
import com.e_commerce.rest.repositories.OrderItemRepository;
import com.e_commerce.rest.repositories.OrderRepository;
import com.e_commerce.rest.repositories.ProductRepository;
import com.e_commerce.rest.repositories.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class OrderService {


    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderItemRepository orderItemRepository;

    public OrderService(OrderRepository orderRepository, ProductRepository productRepository, UserRepository userRepository, OrderItemRepository orderItemRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.orderItemRepository = orderItemRepository;
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public Page<AdminOrderResponseDTO> getAllOrders(int pageNo, int pageSize) {
        int page = Math.max(pageNo, 0);
        int size = Math.min(Math.max(pageSize,1), 50);

        Pageable pageable = PageRequest.of(page,size, Sort.by("timeStamp").descending().
                and(Sort.by("orderId").descending()));

        Page<Order> orders = orderRepository.findAll(pageable);


        return orders.map(e -> new AdminOrderResponseDTO(e.getOrderId(), e.getUser().getUsername(),
                e.getTotalPrice(), e.getStatus(), e.getTimeStamp(), responseDTO(e).listItems()));


    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public OrderResponseDTO getOrderById(Long id) {
        String loggedUser= SecurityContextHolder.getContext().getAuthentication().getName();
        Order order = orderRepository.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("No such order exist"));
        if(!(order.getUser().getUsername().equals(loggedUser))) {
            throw new ResourceNotFoundException("No such order exist");
        }

        return responseDTO(order);
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public Page<OrderResponseDTO> getMyOrders(int pageNo, int pageSize) {

        int page = Math.max(pageNo, 0);
        int size = Math.min(Math.max(pageSize,1), 50);

        Pageable pageable = PageRequest.of(page,size, Sort.by("timeStamp").descending().
                and(Sort.by("orderId").descending()));

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        Page<Order> response = orderRepository.findByUser_Username(username, pageable);
        return response.map(this:: responseDTO);
    }


    @Transactional
    public OrderResponseDTO purchase(OrderRequestDTO orderReq, UUID idempotencyKey) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findUserByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User was not found"));

        if(idempotencyKey !=null) {
            Optional<Order> existing = orderRepository.findByUser_UsernameAndIdempotencyKey(username, idempotencyKey);
            if(existing.isPresent()) {
                return responseDTO(existing.get());
            }
        }

        Order order = new Order();
        BigDecimal orderTotalPrice = BigDecimal.ZERO;


        ArrayList<OrderItem> orders = new ArrayList<>();
        for(int i =0; i< orderReq.items().size(); i++) {
            OrderItem orderItem = new OrderItem();
            Product product = productRepository.findByProductIdAndActiveTrue(orderReq.items().get(i).productId()).
                    orElseThrow(() -> new ResourceNotFoundException("Product ID does not exist"));
            if(product.getStockQuantity() < orderReq.items().get(i).quantity()) {
                throw new InsufficientStockException("The Quantity for the product with the ID " + orderReq.items().get(i).productId() + " is currently unavailable please try again later");
            }

            orderItem.setProduct(product);
            orderItem.setQuantity(orderReq.items().get(i).quantity());
            orderItem.setPriceAtPurchase(product.getProductPrice());
            orderItem.setOrder(order);

            orders.add(orderItem);
            orderTotalPrice = orderTotalPrice.add(product.getProductPrice().multiply(BigDecimal.valueOf(orderReq.items().get(i).quantity())));

            product.setStockQuantity(product.getStockQuantity() - orderReq.items().get(i).quantity());
            productRepository.save(product);
        }
        order.setTotalPrice(orderTotalPrice);
        order.setTimeStamp(LocalDate.now());
        order.setStatus(Status.PREPARATION);
        order.setUser(user);
        order.setItems(orders);
        order.setIdempotencyKey(idempotencyKey);

        orderRepository.save(order);

        return responseDTO(order);
    }

    @Transactional
    public OrderResponseDTO updateStatus(Long id, UpdateStatusRequestDTO statusDTO) {

        Order order = orderRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order does not exist"));

        order.setStatus(statusDTO.status());
        orderRepository.save(order);

        return responseDTO(order);


    }

    private OrderResponseDTO responseDTO (Order order) {
        List<OrderItemResponseDTO> orderItemResponseDTOS = order.getItems()
                .stream()
                .map(e -> new OrderItemResponseDTO(e.getProduct().getProductId(), e.getProduct().getProductName(), e.getQuantity(), e.getPriceAtPurchase())).toList();

        return new OrderResponseDTO(order.getOrderId(), order.getTotalPrice(), order.getStatus(),
                order.getTimeStamp(), orderItemResponseDTOS);
    }

}

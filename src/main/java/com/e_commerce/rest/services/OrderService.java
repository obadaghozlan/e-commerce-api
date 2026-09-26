package com.e_commerce.rest.services;


import com.e_commerce.rest.Status;
import com.e_commerce.rest.dto.OrderItemRequestDTO;
import com.e_commerce.rest.dto.OrderItemResponseDTO;
import com.e_commerce.rest.dto.OrderRequestDTO;
import com.e_commerce.rest.dto.OrderResponseDTO;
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
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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


    public List<OrderResponseDTO> getMyOrders() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findUserByUsername(username).
                orElseThrow(() -> new UsernameNotFoundException("User not found"));
        List<Order> response = orderRepository.findByUser_Username(user.getUsername());
        return response.stream().map(order -> {
            List<OrderItemResponseDTO> itemDTOs = order.getItems().stream()
                    .map(a -> new OrderItemResponseDTO(a.getProduct().getProductId(),
                            a.getProduct().getProductName(),
                            a.getQuantity(),
                            a.getPriceAtPurchase()))
            .toList();
            return new OrderResponseDTO(
                    order.getOrderId(),
                    order.getTotalPrice(),
                    order.getStatus(),
                    order.getTimeStamp(),
                    itemDTOs
            );
        }).toList();
    }


    @Transactional
    public OrderResponseDTO purchase(OrderRequestDTO orderReq) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findUserByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User was not found"));
        Order order = new Order();
        double orderTotalPrice = 0;

        ArrayList<OrderItem> orders = new ArrayList<>();
        for(int i =0; i< orderReq.items().size(); i++) {
            OrderItem orderItem = new OrderItem();
            Product product = productRepository.findById(orderReq.items().get(i).productId()).
                    orElseThrow(() -> new ResourceNotFoundException("Product ID does not exist"));
            if(product.getStockQuantity() < orderReq.items().get(i).quantity()) {
                throw new InsufficientStockException("The Quantity for the product with the ID " + orderReq.items().get(i).productId() + " is currently unavailable please try again later");
            }

            orderItem.setProduct(product);
            orderItem.setQuantity(orderReq.items().get(i).quantity());
            orderItem.setPriceAtPurchase(product.getProductPrice());
            orderItem.setOrder(order);

            orders.add(orderItem);
            orderTotalPrice += product.getProductPrice() * orderReq.items().get(i).quantity();

            product.setStockQuantity(product.getStockQuantity() - orderReq.items().get(i).quantity());
            productRepository.save(product);
        }
        order.setTotalPrice(orderTotalPrice);
        order.setTimeStamp(LocalDate.now());
        order.setStatus(Status.PREPARATION);
        order.setUser(user);
        order.setItems(orders);

        orderRepository.save(order);

        List<OrderItemResponseDTO> response = orders.stream().map(a -> new OrderItemResponseDTO(
                a.getProduct().getProductId(),
                a.getProduct().getProductName(),
                a.getQuantity(),
                a.getPriceAtPurchase()
        )).toList();


        return new OrderResponseDTO(order.getOrderId(), order.getTotalPrice(), order.getStatus(), order.getTimeStamp(), response);
    }

    public Order updateStatus(Long id, Status newStatus) {

        Order order = orderRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order does not exist"));

        order.setStatus(newStatus);
        orderRepository.save(order);

        return order;


    }
}

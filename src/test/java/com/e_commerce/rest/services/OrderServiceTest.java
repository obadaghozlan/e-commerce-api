package com.e_commerce.rest.services;

import com.e_commerce.rest.Status;
import com.e_commerce.rest.dto.orderDTO.UpdateStatusRequestDTO;
import com.e_commerce.rest.entity.OrderItem;
import com.e_commerce.rest.dto.orderDTO.OrderItemRequestDTO;
import com.e_commerce.rest.dto.orderDTO.OrderRequestDTO;
import com.e_commerce.rest.dto.orderDTO.OrderResponseDTO;
import com.e_commerce.rest.entity.Order;
import com.e_commerce.rest.entity.Product;
import com.e_commerce.rest.entity.User;
import com.e_commerce.rest.exception.InsufficientStockException;
import com.e_commerce.rest.exception.ResourceNotFoundException;
import com.e_commerce.rest.repositories.OrderItemRepository;
import com.e_commerce.rest.repositories.OrderRepository;
import com.e_commerce.rest.repositories.ProductRepository;
import com.e_commerce.rest.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @InjectMocks
    private OrderService orderService;



    @Test
    void getMyOrders_shouldReturnEmptyList_whenOrderNotFound() {
        try(MockedStatic<SecurityContextHolder> mockedHolder =
                mockStatic(SecurityContextHolder.class)) {
            SecurityContext securityContext = mock(SecurityContext.class);
            Authentication authentication = mock(Authentication.class);

            mockedHolder.when(SecurityContextHolder::getContext).thenReturn((securityContext));
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("testuser");


            User user = new User();
            user.setUsername("testuser");
            when(userRepository.findUserByUsername("testuser")).thenReturn(Optional.of(user));
            when(orderRepository.findByUser_Username(eq("testuser"), any(Pageable.class))).thenReturn(Page.empty());
            Page<OrderResponseDTO> result = orderService.getMyOrders(0, 20);

            assertTrue(result.isEmpty());
        }
    }


    @Test
    void getMyOrders_shouldReturnListOfOrders_whenUserOwnsOrders() {
        try(MockedStatic<SecurityContextHolder> mockHolder = mockStatic(SecurityContextHolder.class)) {
            SecurityContext securityContext = mock(SecurityContext.class);
            Authentication authentication = mock(Authentication.class);

            mockHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("testuser");


            User user = new User();
            user.setUsername("testuser");

            Order order = new Order();
            Long orderId = 1L;
            order.setOrderId(orderId);

            when(userRepository.findUserByUsername("testuser")).thenReturn(Optional.of(user));
            order.setItems(new ArrayList<>());

            when(orderRepository.findByUser_Username(eq("testuser"), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(order)));
            Page<OrderResponseDTO> result = orderService.getMyOrders(0, 20);

            assertEquals(1, result.getTotalElements());
            assertEquals(1L, result.getContent().get(0).id());

        }

    }


    @Test
    void getMyOrders_shouldClampPageAndSize_andSortNewestFirst() {
        try(MockedStatic<SecurityContextHolder> mockHolder = mockStatic(SecurityContextHolder.class)) {
            SecurityContext securityContext = mock(SecurityContext.class);
            Authentication authentication = mock(Authentication.class);

            mockHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("testuser");

            User user = new User();
            user.setUsername("testuser");
            when(userRepository.findUserByUsername("testuser")).thenReturn(Optional.of(user));
            when(orderRepository.findByUser_Username(eq("testuser"), any(Pageable.class))).thenReturn(Page.empty());

            orderService.getMyOrders(-3, 1000);

            ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
            verify(orderRepository).findByUser_Username(eq("testuser"), captor.capture());
            Pageable used = captor.getValue();

            assertEquals(0, used.getPageNumber());   // negative page becomes 0
            assertEquals(50, used.getPageSize());    // size is capped at 50
            assertEquals(Sort.Direction.DESC, used.getSort().getOrderFor("timeStamp").getDirection());
            assertEquals(Sort.Direction.DESC, used.getSort().getOrderFor("orderId").getDirection());
        }
    }


    @Test
    void purchase_shouldThrowException_productNotFound() {
        try(MockedStatic<SecurityContextHolder> mockHolder = mockStatic(SecurityContextHolder.class)) {
            SecurityContext securityContext= mock(SecurityContext.class);
            Authentication authentication = mock(Authentication.class);

            mockHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("usertest");

            User user = new User();
            user.setUsername("usertest");

            Long fakeProdId = 99L;

            OrderItemRequestDTO item = new OrderItemRequestDTO(fakeProdId, 2);
            OrderRequestDTO requestDTO = new OrderRequestDTO(List.of(item));

            when(userRepository.findUserByUsername("usertest")).thenReturn(Optional.of(user));
            when(productRepository.findByProductIdAndActiveTrue(fakeProdId)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> {
                orderService.purchase(requestDTO);
            });

        }
    }

    @Test
    void purchase_shouldThrowException_userOrderedMoreThanStockQuantity() {
        try(MockedStatic<SecurityContextHolder> mockHolder = mockStatic(SecurityContextHolder.class)) {
            SecurityContext securityContext = mock(SecurityContext.class);
            Authentication authentication = mock(Authentication.class);

            mockHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("usertest");

            User user = new User();
            user.setUsername("usertest");

            Long prodId = 1L;

            Product product = new Product();
            product.setProductId(prodId);
            product.setStockQuantity(1);

            OrderItemRequestDTO item = new OrderItemRequestDTO(prodId, 2);
            OrderRequestDTO orderRequestDTO = new OrderRequestDTO(List.of(item));


            when(userRepository.findUserByUsername("usertest")).thenReturn(Optional.of(user));
            when(productRepository.findByProductIdAndActiveTrue(prodId)).thenReturn(Optional.of(product));

            assertThrows(InsufficientStockException.class, () -> {
                orderService.purchase(orderRequestDTO);
            });

        }
    }

    @Test
    void purchase_shouldReturnOrder() {
        try(MockedStatic<SecurityContextHolder> mockHolder = mockStatic(SecurityContextHolder.class)) {
            SecurityContext securityContext = mock(SecurityContext.class);
            Authentication authentication = mock(Authentication.class);

            mockHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("usertest");


            User user = new User();
            user.setUsername("usertest");

            Long prodId = 1L;

            Product product = new Product();
            product.setProductId(prodId);
            product.setStockQuantity(10);
            product.setProductPrice(10);

            OrderItemRequestDTO item = new OrderItemRequestDTO(prodId, 2);
            OrderRequestDTO orderRequestDTO = new OrderRequestDTO(List.of(item));

            Long orderId = 1L;
            Order order = new Order();
            order.setOrderId(orderId);
            order.setUser(user);
            order.setTotalPrice(product.getProductPrice() * 2);

            when(userRepository.findUserByUsername("usertest")).thenReturn(Optional.of(user));
            when(productRepository.findByProductIdAndActiveTrue(prodId)).thenReturn(Optional.of(product));

            OrderResponseDTO result = orderService.purchase(orderRequestDTO);
            assertNotNull(result);
            assertEquals(20, result.totalPrice());

            verify(orderRepository).save(any());

        }
    }

    @Test
    void updateStatus_shouldSaveNewStatus_andReturnProductIds() {
        Product product = new Product();
        product.setProductId(7L);
        product.setProductName("Bottle");

        OrderItem item = new OrderItem();
        item.setId(99L);
        item.setProduct(product);
        item.setQuantity(2);

        Order order = new Order();
        order.setOrderId(1L);
        order.setStatus(Status.PREPARATION);
        order.setItems(List.of(item));

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        OrderResponseDTO result = orderService.updateStatus(1L, new UpdateStatusRequestDTO(Status.TRANSIT));

        verify(orderRepository).save(order);
        assertEquals(Status.TRANSIT, result.status());
        assertEquals(7L, result.listItems().get(0).productId());
    }

    @Test
    void updateStatus_shouldThrowException_whenOrderNotFound() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> orderService.updateStatus(99L, new UpdateStatusRequestDTO(Status.TRANSIT)));
    }
}

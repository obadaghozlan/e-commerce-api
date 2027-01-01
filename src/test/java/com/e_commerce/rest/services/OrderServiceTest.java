package com.e_commerce.rest.services;

import com.e_commerce.rest.Status;
import com.e_commerce.rest.dto.orderDTO.UpdateStatusRequestDTO;
import com.e_commerce.rest.dto.orderDTO.AdminOrderResponseDTO;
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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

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
                orderService.purchase(requestDTO, null);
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
                orderService.purchase(orderRequestDTO, null);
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
            product.setProductPrice(new BigDecimal("10.00"));

            OrderItemRequestDTO item = new OrderItemRequestDTO(prodId, 2);
            OrderRequestDTO orderRequestDTO = new OrderRequestDTO(List.of(item));

            Long orderId = 1L;
            Order order = new Order();
            order.setOrderId(orderId);
            order.setUser(user);
            order.setTotalPrice(product.getProductPrice().multiply(BigDecimal.valueOf(2)));

            when(userRepository.findUserByUsername("usertest")).thenReturn(Optional.of(user));
            when(productRepository.findByProductIdAndActiveTrue(prodId)).thenReturn(Optional.of(product));

            OrderResponseDTO result = orderService.purchase(orderRequestDTO, null);
            assertNotNull(result);
            assertEquals(0, new BigDecimal("20.00").compareTo(result.totalPrice()));

            verify(orderRepository).save(any());

        }
    }


    @Test
    void purchase_shouldWork_whenBuyingTheLastItems() {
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
            product.setStockQuantity(2);
            product.setProductPrice(new BigDecimal("10.00"));

            OrderItemRequestDTO item = new OrderItemRequestDTO(prodId, 2);
            OrderRequestDTO orderRequestDTO = new OrderRequestDTO(List.of(item));


            when(userRepository.findUserByUsername("usertest")).thenReturn(Optional.of(user));
            when(productRepository.findByProductIdAndActiveTrue(prodId)).thenReturn(Optional.of(product));

            OrderResponseDTO result = orderService.purchase(orderRequestDTO, null);
            assertNotNull(result);
            assertEquals(0, new BigDecimal("20.00").compareTo(result.totalPrice()));
            assertEquals(0, product.getStockQuantity());

            verify(orderRepository).save(any());

        }
    }

    @Test
    void purchase_shouldCalculateExactTotal_withoutFloatingPointErrors() {
        try(MockedStatic<SecurityContextHolder> mockHolder = mockStatic(SecurityContextHolder.class)) {
            SecurityContext securityContext = mock(SecurityContext.class);
            Authentication authentication = mock(Authentication.class);

            mockHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("usertest");

            User user = new User();
            user.setUsername("usertest");

            // with double, 0.10 * 3 + 0.20 gives 0.5000000000000001
            Product sticker = new Product();
            sticker.setProductId(1L);
            sticker.setStockQuantity(10);
            sticker.setProductPrice(new BigDecimal("0.10"));

            Product pen = new Product();
            pen.setProductId(2L);
            pen.setStockQuantity(10);
            pen.setProductPrice(new BigDecimal("0.20"));

            OrderRequestDTO request = new OrderRequestDTO(List.of(
                    new OrderItemRequestDTO(1L, 3),
                    new OrderItemRequestDTO(2L, 1)));

            when(userRepository.findUserByUsername("usertest")).thenReturn(Optional.of(user));
            when(productRepository.findByProductIdAndActiveTrue(1L)).thenReturn(Optional.of(sticker));
            when(productRepository.findByProductIdAndActiveTrue(2L)).thenReturn(Optional.of(pen));

            OrderResponseDTO result = orderService.purchase(request, null);

            assertEquals(0, new BigDecimal("0.50").compareTo(result.totalPrice()));
            assertEquals(0, new BigDecimal("0.10").compareTo(result.listItems().get(0).priceAtPurchase()));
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

    // ---------- getOrderById ----------

    private Order orderOwnedBy(String username) {
        User owner = new User();
        owner.setUsername(username);

        Product product = new Product();
        product.setProductId(7L);
        product.setProductName("Bottle");

        OrderItem item = new OrderItem();
        item.setId(99L); // deliberately different from the product id
        item.setProduct(product);
        item.setQuantity(2);
        item.setPriceAtPurchase(new BigDecimal("10.00"));

        Order order = new Order();
        order.setOrderId(5L);
        order.setUser(owner);
        order.setTotalPrice(new BigDecimal("20.00"));
        order.setStatus(Status.PREPARATION);
        order.setItems(new ArrayList<>(List.of(item)));
        item.setOrder(order);
        return order;
    }

    private MockedStatic<SecurityContextHolder> loggedInAs(String username) {
        MockedStatic<SecurityContextHolder> holder = mockStatic(SecurityContextHolder.class);
        SecurityContext securityContext = mock(SecurityContext.class);
        Authentication authentication = mock(Authentication.class);
        holder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getName()).thenReturn(username);
        return holder;
    }

    @Test
    void getOrderById_shouldReturnOrder_withProductIds_whenUserOwnsIt() {
        try (MockedStatic<SecurityContextHolder> ignored = loggedInAs("alice")) {
            when(orderRepository.findById(5L)).thenReturn(Optional.of(orderOwnedBy("alice")));

            OrderResponseDTO result = orderService.getOrderById(5L);

            assertEquals(5L, result.id());
            assertEquals(0, new BigDecimal("20.00").compareTo(result.totalPrice()));
            assertEquals(1, result.listItems().size());
            assertEquals(7L, result.listItems().get(0).productId()); // product id, not item id 99
            assertEquals("Bottle", result.listItems().get(0).productName());
        }
    }

    @Test
    void getOrderById_shouldThrowNotFound_whenOrderBelongsToAnotherUser() {
        try (MockedStatic<SecurityContextHolder> ignored = loggedInAs("mallory")) {
            when(orderRepository.findById(5L)).thenReturn(Optional.of(orderOwnedBy("alice")));

            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                    () -> orderService.getOrderById(5L));

            // same message as a missing order, so it doesn't reveal that order 5 exists
            assertEquals("No such order exist", ex.getMessage());
        }
    }

    @Test
    void getOrderById_shouldThrowNotFound_whenOrderDoesNotExist() {
        try (MockedStatic<SecurityContextHolder> ignored = loggedInAs("alice")) {
            when(orderRepository.findById(404L)).thenReturn(Optional.empty());

            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                    () -> orderService.getOrderById(404L));

            assertEquals("No such order exist", ex.getMessage());
        }
    }

    // ---------- getAllOrders (admin) ----------

    @Test
    void getAllOrders_shouldReturnEveryOrder_eachWithItsOwnUsername() {
        Order alicesOrder = orderOwnedBy("alice");
        Order bobsOrder = orderOwnedBy("bob");
        bobsOrder.setOrderId(6L);
        when(orderRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(alicesOrder, bobsOrder)));

        Page<AdminOrderResponseDTO> result = orderService.getAllOrders(0, 20);

        assertEquals(2, result.getTotalElements());
        assertEquals("alice", result.getContent().get(0).username());
        assertEquals(5L, result.getContent().get(0).id());
        assertEquals("bob", result.getContent().get(1).username());
        assertEquals(6L, result.getContent().get(1).id());
        assertEquals(7L, result.getContent().get(0).listItems().get(0).productId());
    }

    @Test
    void getAllOrders_shouldClampPageAndSize_andSortNewestFirst() {
        when(orderRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        orderService.getAllOrders(-3, 500);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(orderRepository).findAll(captor.capture());
        Pageable pageable = captor.getValue();
        assertEquals(0, pageable.getPageNumber());
        assertEquals(50, pageable.getPageSize());
        assertEquals(Sort.Direction.DESC, pageable.getSort().getOrderFor("timeStamp").getDirection());
        assertEquals(Sort.Direction.DESC, pageable.getSort().getOrderFor("orderId").getDirection());
    }

    // ---------- purchase with an idempotency key ----------

    @Test
    void purchase_shouldReturnFirstOrder_andNotTouchStock_whenKeyWasAlreadyUsed() {
        try (MockedStatic<SecurityContextHolder> ignored = loggedInAs("alice")) {
            UUID key = UUID.randomUUID();
            Order firstOrder = orderOwnedBy("alice");
            when(userRepository.findUserByUsername("alice")).thenReturn(Optional.of(firstOrder.getUser()));
            when(orderRepository.findByUser_UsernameAndIdempotencyKey("alice", key)).thenReturn(Optional.of(firstOrder));

            OrderResponseDTO result = orderService.purchase(
                    new OrderRequestDTO(List.of(new OrderItemRequestDTO(7L, 2))), key);

            assertEquals(5L, result.id()); // the complete first order, not a half-empty copy
            assertEquals(0, new BigDecimal("20.00").compareTo(result.totalPrice()));
            verifyNoInteractions(productRepository);
            verify(orderRepository, never()).save(any());
        }
    }

    @Test
    void purchase_shouldSaveKeyOnOrder_whenKeyIsNew() {
        try (MockedStatic<SecurityContextHolder> ignored = loggedInAs("alice")) {
            UUID key = UUID.randomUUID();
            stubAliceAndBottle();
            when(orderRepository.findByUser_UsernameAndIdempotencyKey("alice", key)).thenReturn(Optional.empty());

            orderService.purchase(new OrderRequestDTO(List.of(new OrderItemRequestDTO(7L, 2))), key);

            ArgumentCaptor<Order> saved = ArgumentCaptor.forClass(Order.class);
            verify(orderRepository).save(saved.capture());
            assertEquals(key, saved.getValue().getIdempotencyKey());
        }
    }

    @Test
    void purchase_shouldSkipLookup_whenThereIsNoKey() {
        try (MockedStatic<SecurityContextHolder> ignored = loggedInAs("alice")) {
            stubAliceAndBottle();

            orderService.purchase(new OrderRequestDTO(List.of(new OrderItemRequestDTO(7L, 2))), null);

            verify(orderRepository, never()).findByUser_UsernameAndIdempotencyKey(any(), any());
            verify(orderRepository).save(any());
        }
    }

    private void stubAliceAndBottle() {
        User alice = new User();
        alice.setUsername("alice");

        Product bottle = new Product();
        bottle.setProductId(7L);
        bottle.setStockQuantity(10);
        bottle.setProductPrice(new BigDecimal("10.00"));

        when(userRepository.findUserByUsername("alice")).thenReturn(Optional.of(alice));
        when(productRepository.findByProductIdAndActiveTrue(7L)).thenReturn(Optional.of(bottle));
    }
}

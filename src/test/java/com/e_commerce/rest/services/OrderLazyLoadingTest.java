package com.e_commerce.rest.services;

import com.e_commerce.rest.Status;
import com.e_commerce.rest.TestContainerConfig;
import com.e_commerce.rest.dto.orderDTO.OrderResponseDTO;
import com.e_commerce.rest.entity.Order;
import com.e_commerce.rest.entity.OrderItem;
import com.e_commerce.rest.entity.Product;
import com.e_commerce.rest.entity.User;
import com.e_commerce.rest.repositories.OrderRepository;
import com.e_commerce.rest.repositories.ProductRepository;
import com.e_commerce.rest.repositories.UserRepository;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Guards against LazyInitializationException now that open-in-view is off.
 *
 * @DataJpaTest normally wraps every test in one transaction, which would keep the
 * session open and hide the bug. NOT_SUPPORTED turns that off, so each repository
 * call gets its own short session, exactly like a real request.
 */
@DataJpaTest
@Import({OrderService.class, TestContainerConfig.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class OrderLazyLoadingTest {

    @Autowired
    private OrderService orderService;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void createOrderWithItems() {
        User alice = new User();
        alice.setUsername("alice");
        alice.setPassword("encoded");
        userRepository.save(alice);

        Product bottle = new Product();
        bottle.setProductName("Bottle");
        bottle.setProductPrice(new BigDecimal("10.00"));
        bottle.setStockQuantity(5);
        productRepository.save(bottle);

        Order order = new Order();
        order.setUser(alice);
        order.setTotalPrice(new BigDecimal("20.00"));
        order.setTimeStamp(LocalDate.now());
        order.setStatus(Status.PREPARATION);

        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(bottle);
        item.setQuantity(2);
        item.setPriceAtPurchase(new BigDecimal("10.00"));
        order.setItems(new ArrayList<>(List.of(item)));

        orderRepository.save(order); // cascade saves the item too

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("alice", null, List.of()));
    }

    @AfterEach
    void cleanUp() {
        // no test transaction means no automatic rollback, so remove the rows ourselves
        orderRepository.deleteAll();
        productRepository.deleteAll();
        userRepository.deleteAll();
        SecurityContextHolder.clearContext();
    }

    @Test
    void readingItemsOutsideATransaction_shouldFail() {
        // the session closes as soon as the repository call returns
        Order order = orderRepository.findByUser_Username("alice", PageRequest.of(0, 20)).getContent().get(0);

        assertThrows(LazyInitializationException.class, () -> order.getItems().size());
    }

    @Test
    void getMyOrders_shouldLoadItems_becauseItRunsInATransaction() {
        List<OrderResponseDTO> orders = orderService.getMyOrders(0, 20).getContent();

        assertEquals(1, orders.size());
        assertEquals(1, orders.get(0).listItems().size());
        assertEquals("Bottle", orders.get(0).listItems().get(0).productName());
        assertEquals(2, orders.get(0).listItems().get(0).quantity());
    }

    @Test
    void getOrderById_shouldLoadItems_becauseItRunsInATransaction() {
        Long orderId = orderRepository.findAll().get(0).getOrderId();

        OrderResponseDTO order = orderService.getOrderById(orderId);

        assertEquals(1, order.listItems().size());
        assertEquals("Bottle", order.listItems().get(0).productName());
        assertEquals(2, order.listItems().get(0).quantity());
    }

    @Test
    void getAllOrders_shouldLoadItemsAndUsername_becauseItRunsInATransaction() {
        var orders = orderService.getAllOrders(0, 20).getContent();

        assertEquals(1, orders.size());
        assertEquals("alice", orders.get(0).username());
        assertEquals("Bottle", orders.get(0).listItems().get(0).productName());
    }
}

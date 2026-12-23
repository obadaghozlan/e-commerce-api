package com.e_commerce.rest.services;

import com.e_commerce.rest.TestContainerConfig;
import com.e_commerce.rest.dto.orderDTO.OrderItemRequestDTO;
import com.e_commerce.rest.dto.orderDTO.OrderRequestDTO;
import com.e_commerce.rest.dto.orderDTO.OrderResponseDTO;
import com.e_commerce.rest.entity.Product;
import com.e_commerce.rest.entity.User;
import com.e_commerce.rest.repositories.OrderRepository;
import com.e_commerce.rest.repositories.ProductRepository;
import com.e_commerce.rest.repositories.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * The whole idea in one place: clicking "Buy" twice must create one order.
 * Uses the real service and a real (PostgreSQL) database. NOT_SUPPORTED means every
 * purchase runs in its own transaction, like two separate requests.
 */
@DataJpaTest
@Import({OrderService.class, TestContainerConfig.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class PurchaseIdempotencyTest {

    @Autowired
    private OrderService orderService;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private UserRepository userRepository;

    private Long bottleId;

    @BeforeEach
    void createUsersAndProduct() {
        saveUser("alice");
        saveUser("bob");

        Product bottle = new Product();
        bottle.setProductName("Bottle");
        bottle.setProductPrice(new BigDecimal("10.00"));
        bottle.setStockQuantity(10);
        bottleId = productRepository.save(bottle).getProductId();
    }

    @AfterEach
    void cleanUp() {
        orderRepository.deleteAll();
        productRepository.deleteAll();
        userRepository.deleteAll();
        SecurityContextHolder.clearContext();
    }

    @Test
    void sameKeyTwice_shouldCreateOneOrder_andReduceStockOnce() {
        UUID key = UUID.randomUUID();

        OrderResponseDTO first = buyTwoBottlesAs("alice", key);
        OrderResponseDTO second = buyTwoBottlesAs("alice", key);

        assertEquals(first.id(), second.id());
        assertEquals(1, second.listItems().size());
        assertEquals(1, orderRepository.count());
        assertEquals(8, stock());
    }

    @Test
    void differentKeys_shouldCreateTwoOrders() {
        OrderResponseDTO first = buyTwoBottlesAs("alice", UUID.randomUUID());
        OrderResponseDTO second = buyTwoBottlesAs("alice", UUID.randomUUID());

        assertNotEquals(first.id(), second.id());
        assertEquals(2, orderRepository.count());
        assertEquals(6, stock());
    }

    @Test
    void sameKeyFromAnotherUser_shouldCreateTheirOwnOrder() {
        UUID key = UUID.randomUUID();

        OrderResponseDTO alices = buyTwoBottlesAs("alice", key);
        OrderResponseDTO bobs = buyTwoBottlesAs("bob", key);

        assertNotEquals(alices.id(), bobs.id()); // bob never sees alice's order
        assertEquals(2, orderRepository.count());
    }

    private OrderResponseDTO buyTwoBottlesAs(String username, UUID key) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, null, List.of()));
        return orderService.purchase(new OrderRequestDTO(List.of(new OrderItemRequestDTO(bottleId, 2))), key);
    }

    private int stock() {
        return productRepository.findById(bottleId).orElseThrow().getStockQuantity();
    }

    private void saveUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setPassword("encoded");
        userRepository.save(user);
    }
}

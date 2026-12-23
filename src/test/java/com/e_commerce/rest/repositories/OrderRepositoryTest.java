package com.e_commerce.rest.repositories;

import com.e_commerce.rest.Status;
import com.e_commerce.rest.TestContainerConfig;
import com.e_commerce.rest.entity.Order;
import com.e_commerce.rest.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import(TestContainerConfig.class)
@DataJpaTest
public class OrderRepositoryTest {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private OrderRepository orderRepository;

    @Test
    void findByUser_Username_shouldReturnListOfOrdersForGivenUser() {

        User user1 = new User();
        user1.setUsername("alice");
        Order order1 = new Order();
        order1.setUser(user1);
        order1.setItems(new ArrayList<>());
        order1.setTimeStamp(LocalDate.now());
        order1.setStatus(Status.PREPARATION);
        order1.setTotalPrice(new BigDecimal("10.00"));

        userRepository.save(user1);
        orderRepository.save(order1);

        User user2 = new User();
        user2.setUsername("bob");
        userRepository.save(user2);
        Order order2 = new Order();
        order2.setUser(user2);
        order2.setItems(new ArrayList<>());
        order2.setTimeStamp(LocalDate.now());
        order2.setStatus(Status.PREPARATION);
        order2.setTotalPrice(new BigDecimal("10.00"));


        orderRepository.save(order2);

        List<Order> orders = orderRepository.findByUser_Username("alice", PageRequest.of(0, 20)).getContent();
        assertEquals(1, orders.size());
        assertEquals("alice", orders.get(0).getUser().getUsername());

    }

    // ---------- unique (idempotency_key, user_id) ----------

    @Test
    void sameUserAndSameKey_shouldBeRejectedByTheDatabase() {
        User alice = saveUser("alice");
        UUID key = UUID.randomUUID();
        orderRepository.saveAndFlush(orderWithKey(alice, key));

        assertThrows(DataIntegrityViolationException.class,
                () -> orderRepository.saveAndFlush(orderWithKey(alice, key)));
    }

    @Test
    void sameKey_shouldBeAllowedForDifferentUsers_andFindOnlyTheirOwnOrder() {
        User alice = saveUser("alice");
        User bob = saveUser("bob");
        UUID key = UUID.randomUUID();
        Order aliceOrder = orderRepository.saveAndFlush(orderWithKey(alice, key));
        Order bobOrder = orderRepository.saveAndFlush(orderWithKey(bob, key));

        assertEquals(aliceOrder.getOrderId(),
                orderRepository.findByUser_UsernameAndIdempotencyKey("alice", key).orElseThrow().getOrderId());
        assertEquals(bobOrder.getOrderId(),
                orderRepository.findByUser_UsernameAndIdempotencyKey("bob", key).orElseThrow().getOrderId());
    }

    @Test
    void ordersWithoutKey_shouldNotConflict() {
        User alice = saveUser("alice");
        orderRepository.saveAndFlush(orderWithKey(alice, null));
        orderRepository.saveAndFlush(orderWithKey(alice, null));

        assertEquals(2, orderRepository.findByUser_Username("alice", PageRequest.of(0, 20)).getTotalElements());
    }

    private User saveUser(String username) {
        User user = new User();
        user.setUsername(username);
        return userRepository.save(user);
    }

    private Order orderWithKey(User user, UUID key) {
        Order order = new Order();
        order.setUser(user);
        order.setItems(new ArrayList<>());
        order.setTotalPrice(new BigDecimal("10.00"));
        order.setTimeStamp(LocalDate.now());
        order.setStatus(Status.PREPARATION);
        order.setIdempotencyKey(key);
        return order;
    }
}

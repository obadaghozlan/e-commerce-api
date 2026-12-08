package com.e_commerce.rest.repositories;

import com.e_commerce.rest.Status;
import com.e_commerce.rest.entity.Order;
import com.e_commerce.rest.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

        orderRepository.save(order2);

        List<Order> orders = orderRepository.findByUser_Username("alice", PageRequest.of(0, 20)).getContent();
        assertEquals(1, orders.size());
        assertEquals("alice", orders.get(0).getUser().getUsername());

    }

}

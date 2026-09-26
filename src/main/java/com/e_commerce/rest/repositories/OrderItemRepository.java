package com.e_commerce.rest.repositories;

import com.e_commerce.rest.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<Order, Long> {
}

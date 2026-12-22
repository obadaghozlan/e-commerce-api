package com.e_commerce.rest.repositories;

import com.e_commerce.rest.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;


@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Page<Order> findByUser_Username (String username, Pageable pageable);
    Optional<Order> findByUser_UsernameAndIdempotencyKey(String username, UUID idempotencyKey);
}

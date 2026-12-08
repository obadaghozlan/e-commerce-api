package com.e_commerce.rest.repositories;

import com.e_commerce.rest.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;


@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByProductName(String productName);
    Page<Product> findAllByActiveTrue(Pageable pageable);
    Optional<Product> findByProductIdAndActiveTrue(Long id);
}

package com.e_commerce.rest.repositories;

import com.e_commerce.rest.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;


@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByProductName(String productName);
    List<Product> findAllByActiveTrue();
    Optional<Product> findByProductIdAndActiveTrue(Long id);

}

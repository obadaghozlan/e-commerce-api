package com.e_commerce.rest.repositories;

import com.e_commerce.rest.TestContainerConfig;
import com.e_commerce.rest.entity.Product;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Import(TestContainerConfig.class)
@DataJpaTest
public class ProductRepositoryTest {

    @Autowired
    private ProductRepository productRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void save_shouldRejectStaleStockUpdate() {
        Product product = new Product();
        product.setProductName("Bottle");
        product.setStockQuantity(1);
        product.setProductPrice(new BigDecimal("10.00"));
        Long id = productRepository.saveAndFlush(product).getProductId();
        entityManager.clear();

        // two customers read the same product while one item is left
        Product first = productRepository.findById(id).orElseThrow();
        entityManager.detach(first);
        Product second = productRepository.findById(id).orElseThrow();
        entityManager.detach(second);

        first.setStockQuantity(0);
        productRepository.saveAndFlush(first);
        entityManager.clear();

        second.setStockQuantity(0);
        assertThrows(OptimisticLockingFailureException.class, () -> productRepository.saveAndFlush(second));
    }

    @Test
    void save_shouldIncreaseVersion_whenProductChanges() {
        Product product = new Product();
        product.setStockQuantity(5);
        product.setProductPrice(new BigDecimal("10.00"));
        Product saved = productRepository.saveAndFlush(product);
        long versionBefore = saved.getVersion();

        saved.setStockQuantity(4);
        productRepository.saveAndFlush(saved);

        assertEquals(versionBefore + 1, saved.getVersion());
    }

    @Test
    void newProduct_shouldBeActiveByDefault() {
        Product product = new Product();
        product.setProductName("Bottle");
        product.setProductPrice(new BigDecimal("10.00"));
        Long id = productRepository.saveAndFlush(product).getProductId();
        entityManager.clear();

        assertTrue(productRepository.findById(id).orElseThrow().isActive());
    }

    @Test
    void inactiveProduct_shouldBeHiddenFromActiveQueries_butKeptInTheTable() {
        Product bottle = new Product();
        bottle.setProductName("Bottle");
        bottle.setProductPrice(new BigDecimal("10.00"));
        Product ball = new Product();
        ball.setProductName("Ball");
        ball.setActive(false);
        ball.setProductPrice(new BigDecimal("10.00"));
        productRepository.saveAndFlush(bottle);
        Long ballId = productRepository.saveAndFlush(ball).getProductId();
        entityManager.clear();

        List<Product> active = productRepository.findAllByActiveTrue(PageRequest.of(0, 20)).getContent();
        assertEquals(List.of("Bottle"), active.stream().map(Product::getProductName).toList());
        assertTrue(productRepository.findByProductIdAndActiveTrue(ballId).isEmpty());

        // the row still exists, so old order items can keep pointing at it
        assertTrue(productRepository.findById(ballId).isPresent());
    }
}

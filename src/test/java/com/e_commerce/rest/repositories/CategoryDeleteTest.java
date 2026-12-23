package com.e_commerce.rest.repositories;

import com.e_commerce.rest.TestContainerConfig;
import com.e_commerce.rest.entity.Category;
import com.e_commerce.rest.entity.Product;
import com.e_commerce.rest.services.CategoryService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Runs the real delete against a database, so the join table and its foreign key are involved
@DataJpaTest
@Import({CategoryService.class, TestContainerConfig.class})
public class CategoryDeleteTest {

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void deleteCategory_shouldSucceedAndUnlinkProducts_whenProductsUseIt() {
        Category sports = new Category();
        sports.setName("Sports");
        categoryRepository.saveAndFlush(sports);

        Product ball = new Product();
        ball.setProductName("Ball");
        ball.setCategories(new ArrayList<>(List.of(sports)));
        ball.setProductPrice(new BigDecimal("10.00"));
        productRepository.saveAndFlush(ball);
        entityManager.clear();

        categoryService.deleteCategory(sports.getId());
        entityManager.flush();
        entityManager.clear();

        assertFalse(categoryRepository.existsById(sports.getId()));
        assertTrue(productRepository.findById(ball.getProductId()).orElseThrow().getCategories().isEmpty());
    }
}

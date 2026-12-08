package com.e_commerce.rest.services;


import com.e_commerce.rest.dto.productDTO.ProductRequestDTO;
import com.e_commerce.rest.dto.productDTO.ProductResponseDTO;
import com.e_commerce.rest.entity.Category;
import com.e_commerce.rest.entity.Product;
import com.e_commerce.rest.exception.ResourceNotFoundException;
import com.e_commerce.rest.repositories.CategoryRepository;
import com.e_commerce.rest.repositories.ProductRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public ProductResponseDTO createProduct(ProductRequestDTO productRequestDTO) {
        Product product = new Product();
        product.setProductName(productRequestDTO.productName());
        product.setProductPrice(productRequestDTO.productPrice());
        product.setStockQuantity(productRequestDTO.stockQuantity());
        product.setProductDescription(productRequestDTO.productDescription());
        product.setCategories(loadCategories(productRequestDTO.categoryIds()));
        productRepository.save(product);

        return toResponse(product);
    }

    @Transactional
    public Page<ProductResponseDTO> getProducts(int pageNo, int pageSize) {

        int page = Math.max(pageNo, 0);
        int size = Math.min(Math.max(pageSize, 1), 50);

        Pageable pageable = PageRequest.of(page, size, Sort.by("productName"));

        Page<Product> products = productRepository.findAllByActiveTrue(pageable);

        Page<ProductResponseDTO> productResponseDTOS = products.map(this::toResponse);
        return productResponseDTOS;
    }

    @Transactional
    public ProductResponseDTO updateProduct(Long id, ProductRequestDTO productRequestDTO) {
        Product updatedProduct = productRepository.findByProductIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product Does Not exist"));

        updatedProduct.setProductName(productRequestDTO.productName());
        updatedProduct.setProductDescription(productRequestDTO.productDescription());
        updatedProduct.setProductPrice(productRequestDTO.productPrice());
        updatedProduct.setCategories(loadCategories(productRequestDTO.categoryIds()));
        updatedProduct.setStockQuantity(productRequestDTO.stockQuantity());

        productRepository.save(updatedProduct);

        return toResponse(updatedProduct);
    }

    public void deleteProduct(Long id) {
        Product deleteProduct = productRepository.findByProductIdAndActiveTrue(id).orElseThrow(() -> new ResourceNotFoundException("Resource Not found"));
        deleteProduct.setActive(false);
        productRepository.save(deleteProduct);
    }

    private ProductResponseDTO toResponse(Product product) {
        List<String> categoryToString = List.of();
        if(product.getCategories() != null) {
            categoryToString = product.getCategories().stream().map(e -> e.getName()).toList();
        } else {
            categoryToString = List.of();
        }
        return new ProductResponseDTO(product.getProductId(), product.getProductName(), product.getProductPrice(),
                product.getStockQuantity(), product.getProductDescription(), categoryToString);
    }

    private List<Category> loadCategories(List<Long> ids) {
        List<Category> categories = new ArrayList<>();
        if(ids != null) {

            for(int i = 0; i < ids.size(); i++) {
                Category category= categoryRepository.findById(ids.get(i)).
                        orElseThrow(() -> new ResourceNotFoundException("Category doesn't exist"));
                categories.add(category);
            }
        }

        return categories.stream().distinct().toList();
    }
}

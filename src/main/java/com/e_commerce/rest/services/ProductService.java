package com.e_commerce.rest.services;


import com.e_commerce.rest.entity.Product;
import com.e_commerce.rest.exception.ResourceNotFoundException;
import com.e_commerce.rest.repositories.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public Product createProduct(Product product) {
        return productRepository.save(product);
    }

    public List<Product> getProducts() {
        return productRepository.findAll();
    }

    public Product updateProduct(Product product) {
        Product updatedProduct = productRepository.findById(product.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        updatedProduct.setProductId(product.getProductId());
        updatedProduct.setProductName(product.getProductName());
        updatedProduct.setProductDescription(product.getProductDescription());
        updatedProduct.setProductPrice(product.getProductPrice());
        updatedProduct.setCategories(product.getCategories());
        updatedProduct.setStockQuantity(product.getStockQuantity());

        productRepository.save(updatedProduct);

        return updatedProduct;
    }

    public void deleteProduct(Long id) {
        productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Resource Not found"));
        productRepository.deleteById(id);
    }
}

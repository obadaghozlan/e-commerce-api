package com.e_commerce.rest.controller;


import com.e_commerce.rest.dto.productDTO.DescriptionRequestDTO;
import com.e_commerce.rest.dto.productDTO.DescriptionResponseDTO;
import com.e_commerce.rest.dto.productDTO.ProductRequestDTO;
import com.e_commerce.rest.dto.productDTO.ProductResponseDTO;
import com.e_commerce.rest.entity.Product;
import com.e_commerce.rest.services.DescriptionService;
import com.e_commerce.rest.services.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/product")
@SecurityRequirement(name = "bearerAuth")
public class ProductController {

    private final ProductService productService;
    private final DescriptionService descriptionService;


    public ProductController(ProductService productService, DescriptionService descriptionService) {
        this.productService = productService;
        this.descriptionService = descriptionService;
    }

    @GetMapping("/products")
    @Operation(summary = "Get products")
    public Page<ProductResponseDTO> getProducts (@RequestParam(defaultValue = "0") int pageNo, @RequestParam(defaultValue = "20") int pageSize) {
        return productService.getProducts(pageNo, pageSize);
    }

    @PostMapping("/products")
    @Operation(summary = "Create a new Product")
    public ResponseEntity<ProductResponseDTO> createProduct(@Valid @RequestBody ProductRequestDTO productRequestDTO) {
        ProductResponseDTO savedProduct = productService.createProduct(productRequestDTO);
        return new ResponseEntity<>(savedProduct, HttpStatus.CREATED);
    }

    @PutMapping("/products/{id}")
    @Operation(summary = "Update an existing product")
    public ResponseEntity<ProductResponseDTO> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequestDTO productRequestDTO) {
        ProductResponseDTO updatedProduct = productService.updateProduct(id, productRequestDTO);
        return new ResponseEntity<>(updatedProduct,HttpStatus.OK);
    }

    @DeleteMapping("/products/{id}")
    @Operation(summary = "Delete a product")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PostMapping("/description")
    @Operation(summary = "Call the description")
    public ResponseEntity<DescriptionResponseDTO> generateDescription(@Valid @RequestBody DescriptionRequestDTO requestDTO) {
        return ResponseEntity.ok(descriptionService.generateDescription(requestDTO));
    }

}

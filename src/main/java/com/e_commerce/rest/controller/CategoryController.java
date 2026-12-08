package com.e_commerce.rest.controller;


import com.e_commerce.rest.dto.categoryDTO.CategoryRequestDTO;
import com.e_commerce.rest.dto.categoryDTO.CategoryResponseDTO;
import com.e_commerce.rest.services.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@SecurityRequirement(name = "bearerAuth")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("")
    @Operation(summary = "Show All categories")
    public List<CategoryResponseDTO> getCategories() {
        return categoryService.getCategories();
    }

    @PostMapping("")
    @Operation(summary = "Create a category")
    public ResponseEntity<CategoryResponseDTO> createCategory(@Valid @RequestBody CategoryRequestDTO category) {
        CategoryResponseDTO responseDTO = categoryService.createCategorie(category);
        return new ResponseEntity<>(responseDTO, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a category")
    public ResponseEntity<CategoryResponseDTO> updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequestDTO category) {
        CategoryResponseDTO updatedCategory = categoryService.updateCategorie(id, category);
        return new ResponseEntity<>(updatedCategory, HttpStatus.OK);
    }
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a Category")
    public ResponseEntity<Void> deleteCategorie(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return new ResponseEntity<>(HttpStatus.OK);
    }

}

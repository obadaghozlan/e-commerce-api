package com.e_commerce.rest.controller;


import com.e_commerce.rest.entity.Category;
import com.e_commerce.rest.repositories.CategoryRepository;
import com.e_commerce.rest.services.CategorieService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategorieService categorieService;

    public CategoryController(CategorieService categorieService) {
        this.categorieService = categorieService;
    }

    @GetMapping("")
    public List<Category> getCategories() {
        return categorieService.getCategories();
    }

    @PostMapping("")
    public ResponseEntity<Category> createCategorie(@RequestBody Category category) {
        categorieService.createCategorie(category);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Category> updateCategorie(@PathVariable Long id, @RequestBody Category category) {
        categorieService.updateCategorie(id, category);
        return new ResponseEntity<>(HttpStatus.OK);
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Category> deleteCategorie(@PathVariable Long id) {
        categorieService.deleteCategorie(id);
        return new ResponseEntity<>(HttpStatus.OK);
    }

}

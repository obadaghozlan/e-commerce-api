package com.e_commerce.rest.services;

import com.e_commerce.rest.entity.Category;
import com.e_commerce.rest.exception.ResourceNotFoundException;
import com.e_commerce.rest.repositories.CategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategorieService {

    private final CategoryRepository categoryRepository;

    public CategorieService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<Category> getCategories() {
        return categoryRepository.findAll();

    }


    public void createCategorie(Category category) {
        categoryRepository.save(category);

    }

    public void updateCategorie(Long id, Category category) {
        Category updatedCateogory = categoryRepository.findById(id).
                orElseThrow(() -> new ResourceNotFoundException("Category id not found"));
        updatedCateogory.setName(category.getName());
        updatedCateogory.setProducts(category.getProducts());
        updatedCateogory.setDescription(category.getDescription());

        categoryRepository.save(updatedCateogory);
    }

    public void deleteCategorie(Long id) {
        categoryRepository.findById(id).orElseThrow(()
                -> new ResourceNotFoundException("Resource does not exist. Cannot delete"));
        categoryRepository.deleteById(id);
    }
}

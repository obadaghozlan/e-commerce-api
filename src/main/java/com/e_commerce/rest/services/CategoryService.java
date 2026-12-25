package com.e_commerce.rest.services;

import com.e_commerce.rest.dto.categoryDTO.CategoryRequestDTO;
import com.e_commerce.rest.dto.categoryDTO.CategoryResponseDTO;
import com.e_commerce.rest.entity.Category;
import com.e_commerce.rest.entity.Product;
import com.e_commerce.rest.exception.ResourceNotFoundException;
import com.e_commerce.rest.repositories.CategoryRepository;
import jakarta.transaction.Transactional;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Cacheable("categories")
    public List<CategoryResponseDTO> getCategories() {
        List<Category> categories = categoryRepository.findAll();
        return categories.stream().map(this::toResponse).toList();
    }


    @CacheEvict(value = "categories", allEntries = true)
    public CategoryResponseDTO createCategorie(CategoryRequestDTO categoryRequestDTO) {
        Category category = new Category();
        category.setName(categoryRequestDTO.name());
        category.setDescription(categoryRequestDTO.description());

        Category savedCategory = categoryRepository.save(category);

        return toResponse(savedCategory);
    }

    @CacheEvict(value = "categories", allEntries = true)
    public CategoryResponseDTO updateCategorie(Long id, CategoryRequestDTO categoryRequestDTO) {
        Category updatedCateogory = categoryRepository.findById(id).
                orElseThrow(() -> new ResourceNotFoundException("Category id not found"));
        updatedCateogory.setName(categoryRequestDTO.name());
        updatedCateogory.setDescription(categoryRequestDTO.description());

        Category savedCategory = categoryRepository.save(updatedCateogory);

        return toResponse(savedCategory);
    }

    @Transactional
    @CacheEvict(value = "categories", allEntries = true)
    public void deleteCategory(Long id) {
        Category foundCategory= categoryRepository.findById(id).orElseThrow(()
                -> new ResourceNotFoundException("Resource does not exist. Cannot delete"));
        deleteCategoryFromProducts(foundCategory);
        categoryRepository.deleteById(id);
    }

    private CategoryResponseDTO toResponse(Category category) {
        return new CategoryResponseDTO(category.getId(), category.getName(), category.getDescription());
    }

    private void deleteCategoryFromProducts(Category category) {
        for(Product product: category.getProducts()) {
            product.getCategories().remove(category);
        }
    }
}

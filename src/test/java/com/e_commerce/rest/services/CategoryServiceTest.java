package com.e_commerce.rest.services;


import com.e_commerce.rest.entity.Category;
import com.e_commerce.rest.exception.ResourceNotFoundException;
import com.e_commerce.rest.repositories.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategorieService categorieService;

    @Test
    void deleteCategory_shouldThrowException_whenCategoryNotFound() {

        Long fakeCategoryId = 99L;

        Category category = new Category();
        category.setId(fakeCategoryId);

        when(categoryRepository.findById(fakeCategoryId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> {
            categorieService.deleteCategorie(fakeCategoryId);
        });

    }

    @Test
    void deleteCategory_shouldCallDeleteById_whenCategoryExists() {
        Long categoryId = 1L;

        Category category = new Category();
        category.setId(categoryId);

        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));

        categorieService.deleteCategorie(categoryId);

        verify(categoryRepository).deleteById(categoryId);
    }

    @Test
    void updateCategory_shouldThrowException_whenCategoryNotFound() {

        Long fakeCategoryId = 99L;

        Category category = new Category();
        category.setId(fakeCategoryId);

        when(categoryRepository.findById(fakeCategoryId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> {
            categorieService.updateCategorie(fakeCategoryId, category);
        });
    }

    @Test
    void updateCategory_saveCategoryShouldBeCalled_whenCategoryExist() {
        Long categoryId = 1L;

        Category category = new Category();
        category.setId(categoryId);
        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
        categorieService.updateCategorie(categoryId, category);

        verify(categoryRepository).save(category);
    }

}

package com.e_commerce.rest.services;

import com.e_commerce.rest.dto.categoryDTO.CategoryRequestDTO;
import com.e_commerce.rest.dto.categoryDTO.CategoryResponseDTO;
import com.e_commerce.rest.entity.Category;
import com.e_commerce.rest.exception.ResourceNotFoundException;
import com.e_commerce.rest.repositories.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    private final CategoryRequestDTO request = new CategoryRequestDTO("Sports", "Sport equipment");

    private Category category(Long id, String name) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        return category;
    }

    @Test
    void getCategories_shouldReturnDtos() {
        when(categoryRepository.findAll()).thenReturn(List.of(category(1L, "Sports")));

        List<CategoryResponseDTO> result = categoryService.getCategories();

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).id());
        assertEquals("Sports", result.get(0).name());
    }

    @Test
    void createCategory_shouldSaveNewCategory_andReturnItWithId() {
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category saved = invocation.getArgument(0);
            saved.setId(5L);
            return saved;
        });

        CategoryResponseDTO result = categoryService.createCategorie(request);

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());
        assertEquals("Sports", captor.getValue().getName());
        assertEquals("Sport equipment", captor.getValue().getDescription());

        assertEquals(5L, result.id());
        assertEquals("Sports", result.name());
    }

    @Test
    void updateCategory_shouldThrowException_whenCategoryNotFound() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> categoryService.updateCategorie(99L, request));

        verify(categoryRepository, never()).save(any());
    }

    @Test
    void updateCategory_shouldChangeNameAndDescription_whenCategoryExists() {
        Category existing = category(1L, "Old name");

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(categoryRepository.save(existing)).thenReturn(existing);

        CategoryResponseDTO result = categoryService.updateCategorie(1L, request);

        assertEquals("Sports", existing.getName());
        assertEquals("Sport equipment", existing.getDescription());
        assertEquals(1L, result.id());
        assertEquals("Sports", result.name());
    }

    @Test
    void deleteCategory_shouldThrowException_whenCategoryNotFound() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> categoryService.deleteCategory(99L));

        verify(categoryRepository, never()).deleteById(any());
    }

    @Test
    void deleteCategory_shouldCallDeleteById_whenCategoryExists() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, "Sports")));

        categoryService.deleteCategory(1L);

        verify(categoryRepository).deleteById(1L);
    }
}

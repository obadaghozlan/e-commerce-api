package com.e_commerce.rest.services;

import com.e_commerce.rest.dto.productDTO.ProductRequestDTO;
import com.e_commerce.rest.dto.productDTO.ProductResponseDTO;
import com.e_commerce.rest.entity.Category;
import com.e_commerce.rest.entity.Product;
import com.e_commerce.rest.exception.ResourceNotFoundException;
import com.e_commerce.rest.repositories.CategoryRepository;
import com.e_commerce.rest.repositories.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductService productService;

    private Category category(Long id, String name) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        return category;
    }

    private ProductRequestDTO request(List<Long> categoryIds) {
        return new ProductRequestDTO("Bottle", new BigDecimal("10.00"), 5, "A bottle", categoryIds);
    }

    @Test
    void createProduct_shouldSaveProductWithCategories_andReturnCategoryNames() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, "Sports")));

        ProductResponseDTO result = productService.createProduct(request(List.of(1L)));

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        Product saved = captor.getValue();

        assertEquals("Bottle", saved.getProductName());
        assertEquals(0, new BigDecimal("10.00").compareTo(saved.getProductPrice()));
        assertEquals(5, saved.getStockQuantity());
        assertEquals(1, saved.getCategories().size());
        assertEquals(List.of("Sports"), result.categories());
    }

    @Test
    void createProduct_shouldWork_whenNoCategoryIdsAreGiven() {
        ProductResponseDTO result = productService.createProduct(request(null));

        verify(productRepository).save(any(Product.class));
        assertTrue(result.categories().isEmpty());
    }

    @Test
    void createProduct_shouldThrowAndNotSave_whenCategoryDoesNotExist() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> productService.createProduct(request(List.of(99L))));

        verify(productRepository, never()).save(any());
    }

    @Test
    void getProducts_shouldReturnDtosWithCategoryNames() {
        Product product = new Product();
        product.setProductId(1L);
        product.setProductName("Bottle");
        product.setCategories(List.of(category(1L, "Sports")));

        when(productRepository.findAllByActiveTrue(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(product)));

        Page<ProductResponseDTO> result = productService.getProducts(0, 20);

        assertEquals(1, result.getTotalElements());
        assertEquals("Bottle", result.getContent().get(0).productName());
        assertEquals(List.of("Sports"), result.getContent().get(0).categories());
    }

    @Test
    void getProducts_shouldClampPageAndSize_andSortByName() {
        when(productRepository.findAllByActiveTrue(any(Pageable.class))).thenReturn(Page.empty());

        productService.getProducts(-1, 1000);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository).findAllByActiveTrue(captor.capture());
        Pageable used = captor.getValue();

        assertEquals(0, used.getPageNumber());
        assertEquals(50, used.getPageSize());
        assertEquals(Sort.Direction.ASC, used.getSort().getOrderFor("productName").getDirection());
    }

    @Test
    void getProducts_shouldUseAtLeastOneItemPerPage_whenSizeIsZero() {
        when(productRepository.findAllByActiveTrue(any(Pageable.class))).thenReturn(Page.empty());

        productService.getProducts(0, 0);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository).findAllByActiveTrue(captor.capture());
        assertEquals(1, captor.getValue().getPageSize());
    }

    @Test
    void updateProduct_shouldThrowException_whenProductNotFound() {
        when(productRepository.findByProductIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> productService.updateProduct(99L, request(List.of())));
    }

    @Test
    void updateProduct_shouldChangeFieldsAndCategories_whenProductExists() {
        Product existing = new Product();
        existing.setProductId(1L);
        existing.setProductName("Old name");
        existing.setStockQuantity(1);

        when(productRepository.findByProductIdAndActiveTrue(1L)).thenReturn(Optional.of(existing));
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category(2L, "Kitchen")));

        ProductResponseDTO result = productService.updateProduct(1L, request(List.of(2L)));

        verify(productRepository).save(existing);
        assertEquals("Bottle", existing.getProductName());
        assertEquals(5, existing.getStockQuantity());
        assertEquals("Bottle", result.productName());
        assertEquals(List.of("Kitchen"), result.categories());
    }

    @Test
    void updateProduct_shouldClearCategories_whenNoCategoryIdsAreGiven() {
        Product existing = new Product();
        existing.setProductId(1L);
        existing.setCategories(List.of(category(2L, "Kitchen")));

        when(productRepository.findByProductIdAndActiveTrue(1L)).thenReturn(Optional.of(existing));

        ProductResponseDTO result = productService.updateProduct(1L, request(null));

        assertTrue(result.categories().isEmpty());
    }

    @Test
    void deleteProduct_shouldThrowException_whenProductNotFound() {
        Long fakeId = 99L;

        when(productRepository.findByProductIdAndActiveTrue(fakeId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> productService.deleteProduct(fakeId));
    }

    @Test
    void deleteProduct_shouldMarkProductInactive_insteadOfDeletingTheRow() {
        Product product = new Product();
        product.setProductId(1L);
        product.setProductName("test bottle");

        when(productRepository.findByProductIdAndActiveTrue(1L)).thenReturn(Optional.of(product));

        productService.deleteProduct(1L);

        assertFalse(product.isActive());
        verify(productRepository).save(product);
        verify(productRepository, never()).deleteById(any());
        verify(productRepository, never()).delete(any());
    }

    @Test
    void deleteProduct_shouldThrow_whenProductIsAlreadyDeleted() {
        // an inactive product is not returned by the active-only lookup
        when(productRepository.findByProductIdAndActiveTrue(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> productService.deleteProduct(1L));

        verify(productRepository, never()).save(any());
    }

    @Test
    void createProduct_shouldSaveProductAsActive() {
        productService.createProduct(request(null));

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        assertTrue(captor.getValue().isActive());
    }

    @Test
    void updateProduct_shouldThrowAndNotSave_whenProductIsDeleted() {
        when(productRepository.findByProductIdAndActiveTrue(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> productService.updateProduct(1L, request(List.of())));

        verify(productRepository, never()).save(any());
    }
}

package com.e_commerce.rest.services;

import com.e_commerce.rest.entity.Product;
import com.e_commerce.rest.exception.ResourceNotFoundException;
import com.e_commerce.rest.repositories.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;


    @Test
    void deleteProduct_shouldThrowException_whenProductNotFound() {
        Long fakeId = 99L;

        when(productRepository.findById(fakeId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> {
            productService.deleteProduct(fakeId);
        });
    }

    @Test
    void deleteProduct_thatExists() {
        Long id = 1L;

        Product  product= new Product();
        product.setProductId(id);
        product.setProductName("test bottle");

        when(productRepository.findById(id)).thenReturn(Optional.of(product));

        productService.deleteProduct(id);

        verify(productRepository).deleteById(id);

    }

    @Test
    void updateProduct_shouldThrowException_whenProductNotFound() {
        Long fakeId = 99L;

        Product product = new Product();

        product.setProductId(fakeId);

        when(productRepository.findById(fakeId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                productService.updateProduct(product));
    }

    @Test
    void updateProduct_shouldReturnUpdatedProduct_whenProductExists() {
        Long id = 1L;
        Product product = new Product();
        product.setProductId(id);

        when(productRepository.findById(id)).thenReturn(Optional.of(product));


        assertEquals(product, productService.updateProduct(product));
        verify(productRepository).save(product);

    }

}

package com.e_commerce.rest.dto.productDTO;

import com.e_commerce.rest.entity.Category;

import java.math.BigDecimal;
import java.util.List;

public record ProductResponseDTO(Long id,
                                 String productName,
                                 BigDecimal productPrice,
                                 Integer stockQuantity,
                                 String description,
                                 List<String> categories) {
}

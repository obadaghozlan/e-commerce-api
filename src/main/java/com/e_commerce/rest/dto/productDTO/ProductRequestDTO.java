package com.e_commerce.rest.dto.productDTO;

import com.e_commerce.rest.entity.Category;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;

public record ProductRequestDTO(@NotBlank String productName,
                                @NotNull @Positive BigDecimal productPrice,
                                @NotNull @Min(0) Integer stockQuantity,
                                String productDescription,
                                List<Long> categoryIds) {
}

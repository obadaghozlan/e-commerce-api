package com.e_commerce.rest.dto.productDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DescriptionRequestDTO(@NotBlank @Size(max = 50) String productName,
                                    @NotBlank @Size(max = 100) String keywords) {
}

package com.e_commerce.rest.dto.categoryDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequestDTO(@NotBlank
                                 @Size(min=3, max=100) String name,
                                 @Size (max = 500)String description) {
}

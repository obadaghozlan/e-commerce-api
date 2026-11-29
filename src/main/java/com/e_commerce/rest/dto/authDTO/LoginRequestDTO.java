package com.e_commerce.rest.dto.authDTO;


import jakarta.validation.constraints.NotBlank;


public record LoginRequestDTO(
        @NotBlank String username,
        @NotBlank String password) {
}

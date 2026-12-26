package com.e_commerce.rest.dto.authDTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequestDTO(@NotBlank @Size (min = 3, max =50) String name,
                                 @NotBlank @Email String email,
                                 @NotBlank @Size(min=3, max=50)  String lastName,
                                 @NotBlank @Size(min =3, max=50) String username,
                                 @NotBlank @Size(min=12, max=72) String password) {
}

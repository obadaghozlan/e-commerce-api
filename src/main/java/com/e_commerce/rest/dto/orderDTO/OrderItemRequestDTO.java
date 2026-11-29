package com.e_commerce.rest.dto.orderDTO;


import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderItemRequestDTO(@NotNull Long productId,  @Positive int quantity) {
}

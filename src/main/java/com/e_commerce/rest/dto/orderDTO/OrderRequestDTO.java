package com.e_commerce.rest.dto.orderDTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record OrderRequestDTO(@NotEmpty  @Valid List<@NotNull OrderItemRequestDTO> items) {
}

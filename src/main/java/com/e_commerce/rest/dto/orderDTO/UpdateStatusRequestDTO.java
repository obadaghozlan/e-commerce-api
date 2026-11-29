package com.e_commerce.rest.dto.orderDTO;

import com.e_commerce.rest.Status;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequestDTO(@NotNull Status status) {
}

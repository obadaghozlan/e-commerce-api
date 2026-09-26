package com.e_commerce.rest.dto;

import com.e_commerce.rest.Status;

import java.time.LocalDate;
import java.util.List;

public record OrderResponseDTO(Long id, Double totalPrice, Status status, LocalDate timeStamp, List<OrderItemResponseDTO> listItems) {
}

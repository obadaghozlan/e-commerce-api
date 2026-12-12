package com.e_commerce.rest.dto.orderDTO;

import com.e_commerce.rest.Status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record OrderResponseDTO(Long id, BigDecimal totalPrice, Status status, LocalDate timeStamp, List<OrderItemResponseDTO> listItems) {
}

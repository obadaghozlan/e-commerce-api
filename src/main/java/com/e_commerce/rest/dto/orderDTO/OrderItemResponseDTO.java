package com.e_commerce.rest.dto.orderDTO;

import java.math.BigDecimal;

public record OrderItemResponseDTO(Long productId, String productName, int quantity, BigDecimal priceAtPurchase) {
}

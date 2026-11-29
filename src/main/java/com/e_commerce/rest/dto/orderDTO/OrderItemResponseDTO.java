package com.e_commerce.rest.dto.orderDTO;

public record OrderItemResponseDTO(Long productId, String productName, int quantity, Double priceAtPurchase) {
}

package com.e_commerce.rest.dto;

import com.e_commerce.rest.Status;

public record OrderItemResponseDTO(Long productId, String productName, int quantity, Double priceAtPurchase) {
}

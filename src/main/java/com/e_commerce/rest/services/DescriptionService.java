package com.e_commerce.rest.services;

import com.e_commerce.rest.dto.productDTO.DescriptionRequestDTO;
import com.e_commerce.rest.dto.productDTO.DescriptionResponseDTO;
import org.springframework.stereotype.Service;

@Service
public class DescriptionService {

    public DescriptionResponseDTO generateDescription(DescriptionRequestDTO requestDTO) {
        return new DescriptionResponseDTO("Test description for " + requestDTO.productName());
    }
}

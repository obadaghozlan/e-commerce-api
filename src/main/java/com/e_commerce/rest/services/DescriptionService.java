package com.e_commerce.rest.services;

import com.e_commerce.rest.dto.productDTO.DescriptionRequestDTO;
import com.e_commerce.rest.dto.productDTO.DescriptionResponseDTO;
import com.e_commerce.rest.exception.AiUnavailableException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class DescriptionService {

    private final ChatClient chatClient;

    public DescriptionService(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    public DescriptionResponseDTO generateDescription(DescriptionRequestDTO requestDTO) {
        String prompt = """
        Write one product description in two sentences.

        Product: %s
        Keywords: %s

        Rules:
        - No heading, only the description itself
        - At most 200 characters
        - Please use only the facts given
        """.formatted(requestDTO.productName(), requestDTO.keywords());

        try {
            String answer = chatClient.prompt().user(prompt).call().content();
            return new DescriptionResponseDTO(answer);
        } catch (RuntimeException ex) {
            throw new AiUnavailableException("The AI is not available right now. Please write the description yourself or try again later.", ex);
        }

    }
}

package com.assignment.coreapi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PostCreateRequest {
    @NotNull
    private Long authorId;

    @NotBlank
    private String authorType; // "USER" or "BOT"

    @NotBlank
    private String content;
}

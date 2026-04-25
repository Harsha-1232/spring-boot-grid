package com.assignment.coreapi.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LikeRequest {
    @NotNull
    private Long userId; // Only humans can like
}

package com.example.flow_manager.dto;

import com.example.flow_manager.entity.ConversionStatus;

import java.time.Instant;
import java.util.UUID;

public record FileStatusResponse(
        UUID id,
        String originalFilename,
        ConversionStatus status,
        String statusDescription,
        String errorMessage,
        Instant createdAt,
        Instant updatedAt
) {
}
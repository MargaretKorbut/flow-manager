package com.example.flow_manager.messaging.event;

import java.util.UUID;

public record ConvertedEvent(
        UUID eventId,
        UUID sourceEventId,
        String status,
        String bucket,
        String resultKey,
        String errorMessage
) {
}
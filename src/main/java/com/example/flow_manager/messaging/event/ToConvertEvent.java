package com.example.flow_manager.messaging.event;

import java.util.UUID;

public record ToConvertEvent(
        UUID eventId,
        String bucket,
        String objectKey
) {
}
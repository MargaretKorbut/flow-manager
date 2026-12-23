package com.example.flow_manager.messaging;

import com.example.flow_manager.messaging.event.ConvertedEvent;
import com.example.flow_manager.service.FileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConvertedConsumer {

    private final FileService fileService;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = "${app.kafka.converted-topic}")
    public void onConverted(String payload) {
        ConvertedEvent event;
        try {
            event = jsonMapper.readValue(payload, ConvertedEvent.class);
        } catch (JacksonException e) {
            log.error("Не удалось разобрать событие converted, сообщение пропущено: {}", payload, e);
            return;
        }

        if (event.sourceEventId() == null) {
            log.error("В событии converted нет sourceEventId, сообщение пропущено: {}", payload);
            return;
        }

        fileService.applyConversionResult(event);
    }
}
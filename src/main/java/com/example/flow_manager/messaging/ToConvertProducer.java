package com.example.flow_manager.messaging;

import com.example.flow_manager.config.KafkaTopicsProperties;
import com.example.flow_manager.messaging.event.ToConvertEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class ToConvertProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;
    private final KafkaTopicsProperties topics;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void send(ToConvertEvent event) {
        try {
            String payload = jsonMapper.writeValueAsString(event);
            kafkaTemplate.send(topics.toConvertTopic(), event.eventId().toString(), payload)
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            log.error("Не удалось отправить событие to-convert для файла {}", event.eventId(), error);
                        } else {
                            log.info("Событие to-convert отправлено: файл {}, партиция {}, смещение {}",
                                    event.eventId(),
                                    result.getRecordMetadata().partition(),
                                    result.getRecordMetadata().offset());
                        }
                    });
        } catch (RuntimeException e) {
            log.error("Не удалось подготовить событие to-convert для файла {}", event.eventId(), e);
        }
    }
}
package com.example.realtime.kafka;

import com.example.realtime.service.FormulaEngineService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collections;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class KafkaEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(KafkaEventConsumer.class);

    private final FormulaEngineService formulaEngineService;
    private final ObjectMapper objectMapper;

    public KafkaEventConsumer(FormulaEngineService formulaEngineService, ObjectMapper objectMapper) {
        this.formulaEngineService = formulaEngineService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = "${app.kafka.topic:realtime-events}",
            groupId = "${app.kafka.group-id:realtime-formula-engine}"
    )
    public void onMessage(String payload) {
        KafkaEventMessage event = parse(payload);
        long timestamp = event.timestampMs() != null ? event.timestampMs() : System.currentTimeMillis();
        Map<String, Double> values = event.values() != null ? event.values() : Collections.emptyMap();

        Map<String, Double> result = formulaEngineService.processValues(timestamp, values);
        if (log.isDebugEnabled()) {
            log.debug("Processed Kafka event at ts={}, results={}", timestamp, result);
        }
    }

    private KafkaEventMessage parse(String payload) {
        try {
            return objectMapper.readValue(payload, KafkaEventMessage.class);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid Kafka payload", ex);
        }
    }
}

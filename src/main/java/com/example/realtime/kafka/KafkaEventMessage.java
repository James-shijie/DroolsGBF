package com.example.realtime.kafka;

import java.util.Map;

public record KafkaEventMessage(Long timestampMs, Map<String, Double> values) {
}

package com.example.realtime.kafka;

import com.example.realtime.service.FormulaEngineService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class KafkaEventConsumerTest {

    @Test
    void consumeKafkaPayloadAndInvokeFormulaService() {
        FormulaEngineService service = Mockito.mock(FormulaEngineService.class);
        Mockito.when(service.processValues(Mockito.anyLong(), Mockito.anyMap())).thenReturn(Map.of());

        KafkaEventConsumer consumer = new KafkaEventConsumer(service, new ObjectMapper());

        consumer.onMessage("""
                {
                  \"timestampMs\": 1710000000000,
                  \"values\": { \"A1\": 12.3, \"A2\": 20.1 }
                }
                """);

        Mockito.verify(service).processValues(
                Mockito.eq(1710000000000L),
                Mockito.argThat(values -> values.containsKey("A1") && values.containsKey("A2"))
        );
    }
}

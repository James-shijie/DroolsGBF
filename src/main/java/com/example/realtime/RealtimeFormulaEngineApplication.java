package com.example.realtime;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.EnableKafka;

@SpringBootApplication
@EnableKafka
public class RealtimeFormulaEngineApplication {
    public static void main(String[] args) {
        SpringApplication.run(RealtimeFormulaEngineApplication.class, args);
    }
}

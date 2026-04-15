package com.example.realtime.api;

import jakarta.validation.constraints.NotEmpty;
import java.util.Map;

public record EventRequest(long timestampMs, @NotEmpty Map<String, Double> values) {
}

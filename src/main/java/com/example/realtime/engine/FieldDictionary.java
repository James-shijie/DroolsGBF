package com.example.realtime.engine;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class FieldDictionary {
    private final AtomicInteger nextIndex = new AtomicInteger();
    private final Map<String, Integer> nameToIndex = new ConcurrentHashMap<>();

    public int getOrCreateIndex(String fieldName) {
        return nameToIndex.computeIfAbsent(fieldName, ignored -> nextIndex.getAndIncrement());
    }

    public int size() {
        return nextIndex.get();
    }
}

package com.example.realtime.engine;

import java.util.ArrayDeque;
import java.util.Deque;

public class RangeWindowOperator implements Operator {
    private final int fieldIndex;
    private final long windowMs;
    private final Deque<Sample> maxDeque = new ArrayDeque<>();
    private final Deque<Sample> minDeque = new ArrayDeque<>();

    public RangeWindowOperator(int fieldIndex, long windowMs) {
        this.fieldIndex = fieldIndex;
        this.windowMs = windowMs;
    }

    @Override
    public void onEvent(long timestampMs, double[] values) {
        if (fieldIndex >= values.length) {
            evictExpired(timestampMs);
            return;
        }

        double v = values[fieldIndex];
        while (!maxDeque.isEmpty() && maxDeque.peekLast().value <= v) {
            maxDeque.removeLast();
        }
        maxDeque.addLast(new Sample(timestampMs, v));

        while (!minDeque.isEmpty() && minDeque.peekLast().value >= v) {
            minDeque.removeLast();
        }
        minDeque.addLast(new Sample(timestampMs, v));

        evictExpired(timestampMs);
    }

    private void evictExpired(long nowMs) {
        long threshold = nowMs - windowMs;
        while (!maxDeque.isEmpty() && maxDeque.peekFirst().timestampMs < threshold) {
            maxDeque.removeFirst();
        }
        while (!minDeque.isEmpty() && minDeque.peekFirst().timestampMs < threshold) {
            minDeque.removeFirst();
        }
    }

    @Override
    public double current() {
        if (maxDeque.isEmpty() || minDeque.isEmpty()) {
            return Double.NaN;
        }
        return maxDeque.peekFirst().value - minDeque.peekFirst().value;
    }

    private record Sample(long timestampMs, double value) {}
}

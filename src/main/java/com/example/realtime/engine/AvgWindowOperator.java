package com.example.realtime.engine;

import java.util.ArrayDeque;
import java.util.Deque;

public class AvgWindowOperator implements Operator {
    private final int fieldIndex;
    private final long windowMs;
    private final Deque<Sample> deque = new ArrayDeque<>();
    private double sum;

    public AvgWindowOperator(int fieldIndex, long windowMs) {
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
        deque.addLast(new Sample(timestampMs, v));
        sum += v;
        evictExpired(timestampMs);
    }

    private void evictExpired(long nowMs) {
        long threshold = nowMs - windowMs;
        while (!deque.isEmpty() && deque.peekFirst().timestampMs < threshold) {
            sum -= deque.removeFirst().value;
        }
    }

    @Override
    public double current() {
        if (deque.isEmpty()) {
            return Double.NaN;
        }
        return sum / deque.size();
    }

    private record Sample(long timestampMs, double value) {}
}

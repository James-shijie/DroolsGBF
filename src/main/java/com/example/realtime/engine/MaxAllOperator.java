package com.example.realtime.engine;

public class MaxAllOperator implements Operator {
    private final int fieldIndex;
    private double max = Double.NEGATIVE_INFINITY;

    public MaxAllOperator(int fieldIndex) {
        this.fieldIndex = fieldIndex;
    }

    @Override
    public void onEvent(long timestampMs, double[] values) {
        if (fieldIndex >= values.length) {
            return;
        }
        max = Math.max(max, values[fieldIndex]);
    }

    @Override
    public double current() {
        return max;
    }
}

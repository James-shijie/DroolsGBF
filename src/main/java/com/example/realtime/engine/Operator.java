package com.example.realtime.engine;

public interface Operator {
    void onEvent(long timestampMs, double[] values);

    double current();
}

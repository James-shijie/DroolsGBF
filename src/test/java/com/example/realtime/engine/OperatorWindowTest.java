package com.example.realtime.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OperatorWindowTest {

    @Test
    void avgWindowEvictsExpiredSamples() {
        AvgWindowOperator operator = new AvgWindowOperator(0, 1000);

        operator.onEvent(0, new double[]{10});
        operator.onEvent(500, new double[]{20});
        operator.onEvent(1600, new double[]{30});

        assertEquals(25.0, operator.current(), 0.0001);
    }

    @Test
    void rangeWindowUsesMonotonicQueues() {
        RangeWindowOperator operator = new RangeWindowOperator(0, 1000);

        operator.onEvent(0, new double[]{2});
        operator.onEvent(400, new double[]{10});
        operator.onEvent(800, new double[]{5});
        assertEquals(8.0, operator.current(), 0.0001);

        operator.onEvent(1600, new double[]{7});
        assertEquals(2.0, operator.current(), 0.0001);
    }

    @Test
    void maxAllTracksGlobalMaximum() {
        MaxAllOperator operator = new MaxAllOperator(0);

        operator.onEvent(1, new double[]{1});
        operator.onEvent(2, new double[]{7});
        operator.onEvent(3, new double[]{3});

        assertEquals(7.0, operator.current(), 0.0001);
    }
}

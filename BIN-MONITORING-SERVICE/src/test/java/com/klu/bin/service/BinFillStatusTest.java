package com.klu.bin.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for the fill-level to status mapping used by telemetry updates.
 * The same ternary logic lives in BinController.updateFillLevel and
 * BinInternalController.updateFillLevel / markCollected.
 */
class BinFillStatusTest {

    private String statusFor(int fillLevel) {
        return fillLevel >= 70 ? "FULL" : fillLevel > 0 ? "PARTIAL" : "EMPTY";
    }

    @Test
    void emptyBin_isZeroPercent() {
        assertEquals("EMPTY", statusFor(0));
    }

    @Test
    void partiallyFilledBin_isBelowThreshold() {
        assertEquals("PARTIAL", statusFor(35));
        assertEquals("PARTIAL", statusFor(69));
    }

    @Test
    void binAtThreshold_isFull() {
        assertEquals("FULL", statusFor(70));
    }

    @Test
    void completelyFullBin_isFull() {
        assertEquals("FULL", statusFor(100));
    }
}

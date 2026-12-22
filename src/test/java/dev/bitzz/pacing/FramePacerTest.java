package dev.bitzz.pacing;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FramePacerTest {
    private final FramePacer clock = new FramePacer();

    @Test
    void explicitLimitRespectsMonitorAndWorksWithoutDisplayInfo() {
        assertEquals(60f, FramePacer.target(144, 60));
        assertEquals(59.94f, FramePacer.target(59.94f, 120));
        assertEquals(90f, FramePacer.target(Float.NaN, 90));
        assertEquals(144f, FramePacer.target(144, 0));
        assertEquals(0f, FramePacer.target(144, -1));
    }

    @Test
    void separatesLoopRateFromRenderRate() {
        for (float hz : new float[]{59.94f, 60, 144, 240}) {
            clock.reset();
            int renders = 0;
            for (long ms = 0; ms < 10_000; ms++) {
                if (clock.shouldRender(ms * 1_000_000, hz)) renders++;
            }
            assertEquals(hz * 10, renders, 1);
            assertEquals(1000, clock.loopFps());
        }
    }

    @Test
    void aManualRenderCapDoesNotCapTheMeasuredLoopRate() {
        int renders = 0;
        float target = FramePacer.target(144, 60);
        for (long iteration = 0; iteration < 480; iteration++) {
            if (clock.shouldRender(iteration * 1_000_000_000L / 120, target)) renders++;
        }
        assertEquals(240, renders, 1);
        assertEquals(120, clock.loopFps());
    }

    @Test
    void changesMonitorAndDiscardsMissedFrames() {
        assertTrue(clock.shouldRender(0, 60));
        assertFalse(clock.shouldRender(1, 60));
        assertTrue(clock.shouldRender(2, 144));
        assertTrue(clock.shouldRender(500_000_000, 144));
        assertFalse(clock.shouldRender(500_000_001, 144));
        clock.reset();
        assertTrue(clock.shouldRender(500_000_002, 144));
    }

    @Test
    void invalidModesAndSlowLoopsRenderEveryTime() {
        for (float hz : new float[]{0, -1, Float.NaN, Float.POSITIVE_INFINITY, 144}) {
            for (int i = 0; i < 30; i++) assertTrue(clock.shouldRender(i * 20_000_000L, hz));
        }
    }
}

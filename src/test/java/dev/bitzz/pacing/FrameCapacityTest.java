package dev.bitzz.pacing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FrameCapacityTest {
    @Test
    void estimatesThroughputFromTheSlowerRenderStage() {
        FrameCapacity gpuLimited = readyCapacity(4_000_000, 8_000_000);
        FrameCapacity cpuLimited = readyCapacity(8_000_000, 4_000_000);
        assertEquals(125, gpuLimited.estimate(33_333_332));
        assertEquals(125, cpuLimited.estimate(33_333_332));
    }

    @Test
    void requiresRecentCpuAndWarmedUpGpuMeasurements() {
        FrameCapacity stats = new FrameCapacity();
        stats.sampleCpu(4_000_000, 0);
        stats.sampleGpu(8_000_000, 0);
        assertEquals(0, stats.estimate(0));

        stats = readyCapacity(4_000_000, 8_000_000);
        assertEquals(0, stats.estimate(2_000_000_000));
        stats.reset();
        assertEquals(0, stats.estimate(33_333_332));
    }

    private static FrameCapacity readyCapacity(long cpu, long gpu) {
        FrameCapacity stats = new FrameCapacity();
        for (int i = 0; i < 3; i++) {
            long now = i * 16_666_666L;
            stats.sampleCpu(cpu, now);
            stats.sampleGpu(gpu, now);
        }
        return stats;
    }
}

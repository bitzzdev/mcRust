package dev.bitzz.pacing;

/** Estimates pipelined frame throughput from recent CPU and GPU render timings. */
public final class FrameCapacity {
    private static final long SECOND = 1_000_000_000L;
    private static final int GPU_WARMUP_SAMPLES = 3;
    private double cpuAverageNs;
    private long gpuAverageNs;
    private long lastCpuSample;
    private long lastGpuSample;
    private int gpuSamples;

    public void reset() {
        cpuAverageNs = 0;
        gpuAverageNs = 0;
        gpuSamples = 0;
    }

    public void sampleCpu(long nanos, long now) {
        if (nanos <= 0) return;
        if (cpuAverageNs == 0 || now - lastCpuSample > SECOND) cpuAverageNs = nanos;
        else cpuAverageNs += (nanos - cpuAverageNs) / 8;
        lastCpuSample = now;
    }

    public void sampleGpu(long nanos, long now) {
        if (nanos <= 0) {
            gpuSamples = 0;
            return;
        }
        if (now - lastGpuSample > SECOND) gpuSamples = 0;
        if (gpuSamples < GPU_WARMUP_SAMPLES) gpuSamples++;
        gpuAverageNs = nanos;
        lastGpuSample = now;
    }

    public int estimate(long now) {
        if (cpuAverageNs <= 0 || gpuSamples < GPU_WARMUP_SAMPLES
                || now - lastCpuSample > SECOND || now - lastGpuSample > SECOND) return 0;
        return (int) Math.max(1, Math.round(SECOND / Math.max(cpuAverageNs, gpuAverageNs)));
    }
}

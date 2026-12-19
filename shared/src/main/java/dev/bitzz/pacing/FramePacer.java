package dev.bitzz.pacing;

/** Main-thread clock. No sleeps or changes to Minecraft's tick timer. */
public final class FramePacer {
    private static final long SECOND = 1_000_000_000L;
    private long period, deadline, sampleStart;
    private int loops, loopFps;

    public void reset() {
        period = loops = loopFps = 0;
    }

    public int loopFps() {
        return loopFps;
    }

    public static float target(float hz, int cap) {
        if (cap < 0) return 0;
        if (cap == 0) return hz;
        return Float.isFinite(hz) && hz >= 1 ? Math.min(hz, cap) : cap;
    }

    public boolean shouldRender(long now, float hz) {
        if (!Float.isFinite(hz) || hz < 1 || hz > 1000) {
            reset();
            return true;
        }
        long interval = Math.round(SECOND / (double) hz);
        if (interval != period) {
            reset();
            period = interval;
            deadline = sampleStart = now;
        }
        long elapsed = now - sampleStart;
        if (elapsed >= SECOND) {
            loopFps = (int) Math.round(loops * (double) SECOND / elapsed);
            loops = 0;
            sampleStart = now;
        }
        loops++;
        long late = now - deadline;
        if (late < 0) return false;
        // Preserve phase through jitter, discard missed frames after a stall.
        deadline = late >= period ? now + period : deadline + period;
        return true;
    }
}

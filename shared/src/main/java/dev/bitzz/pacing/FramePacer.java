package dev.bitzz.pacing;

/** Main-thread clock. No sleeps or changes to Minecraft's tick timer. */
public final class FramePacer {
    private static final long SECOND = 1_000_000_000L;
    private long period, deadline;

    public void reset() {
        period = 0;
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
            period = interval;
            deadline = now;
        }
        long late = now - deadline;
        if (late < 0) return false;
        // Preserve phase through jitter, discard missed frames after a stall.
        deadline = late >= period ? now + period : deadline + period;
        return true;
    }
}

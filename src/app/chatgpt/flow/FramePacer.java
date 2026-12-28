package app.chatgpt.flow;

/**
 * Pure-Java VSync pacing & zero-latency preemption policy for FlowModule's Choreographer loop.
 *
 * Eliminates 120Hz busy-waiting during 33fps (AI rim / cursor breathing / power-save scroll watch)
 * and 16fps (slow Flow) animations by sleeping via Choreographer.postFrameCallbackDelayed, while
 * guaranteeing 0ms preemption latency whenever a 120Hz burst (tab-bar drag, typing burst, or
 * high-refresh interaction) arrives mid-sleep.
 */
final class FramePacer {
    static final long PACED_INTERVAL_MS = 30L;
    static final long SLOW_FLOW_INTERVAL_MS = 60L;
    static final long EARLY_WAKE_TOLERANCE_MS = 3L;
    static final long PREEMPT_MARGIN_MS = 4L;

    private FramePacer() {}

    /**
     * Returns:
     * -1L when no animation is active (true 0fps sleep),
     *  0L when a frame should run on the very next VSync (immediate 120Hz),
     * >0L delay in milliseconds for Choreographer.postFrameCallbackDelayed.
     */
    static long computeDelayMs(boolean fullRate, boolean pacedInteractive, boolean slowFlow,
                               long nowMs, long lastFrameMs) {
        if (!fullRate && !pacedInteractive && !slowFlow) return -1L;
        if (fullRate) return 0L;
        long minInterval = pacedInteractive ? PACED_INTERVAL_MS : SLOW_FLOW_INTERVAL_MS;
        if (lastFrameMs <= 0L) return 0L;
        long elapsed = nowMs - lastFrameMs;
        if (elapsed < 0L || elapsed + EARLY_WAKE_TOLERANCE_MS >= minInterval) return 0L;
        return Math.max(1L, minInterval - elapsed);
    }

    /** True if a delayed VSync callback woke up genuinely too early and should be re-delayed. */
    static boolean shouldDeferFrame(boolean fullRate, boolean pacedInteractive, boolean slowFlow,
                                    long nowMs, long lastFrameMs) {
        if (fullRate || (!pacedInteractive && !slowFlow) || lastFrameMs <= 0L) return false;
        long minInterval = pacedInteractive ? PACED_INTERVAL_MS : SLOW_FLOW_INTERVAL_MS;
        long elapsed = nowMs - lastFrameMs;
        return elapsed >= 0L && (elapsed + EARLY_WAKE_TOLERANCE_MS) < minInterval;
    }

    /**
     * True when an already-scheduled delayed callback must be cancelled and re-posted sooner
     * (always true when upgrading from delayed sleep to immediate 120Hz fullRate).
     */
    static boolean shouldPreempt(boolean scheduled, boolean scheduledDelayed, long scheduledDueAtMs,
                                 long newDelayMs, long nowMs) {
        if (!scheduled || !scheduledDelayed || newDelayMs < 0L) return false;
        if (newDelayMs == 0L) return true;
        return (nowMs + newDelayMs + PREEMPT_MARGIN_MS) < scheduledDueAtMs;
    }
}

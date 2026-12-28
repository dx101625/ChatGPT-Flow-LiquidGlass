package app.chatgpt.flow;

public final class FramePacerTest {
    private static void ok(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        // 1. Idle returns -1L (true 0fps sleep)
        ok(FramePacer.computeDelayMs(false, false, false, 5000L, 4000L) == -1L,
                "Idle state must return -1 (0fps)");

        // 2. Full-rate 120Hz (tab drag / typing burst) ALWAYS returns 0ms immediately
        ok(FramePacer.computeDelayMs(true, false, false, 5000L, 5000L) == 0L,
                "Full-rate burst must never add delay");
        ok(!FramePacer.shouldDeferFrame(true, false, false, 5002L, 5000L),
                "Full-rate burst must never defer frames");

        // 3. First frame after long idle fires immediately (0ms latency), then paces cleanly at 30ms
        ok(FramePacer.computeDelayMs(false, true, false, 5000L, 1000L) == 0L,
                "First paced frame after idle must fire immediately with 0ms latency");
        ok(FramePacer.computeDelayMs(false, true, false, 5000L, 5000L) == 30L,
                "Subsequent paced frame sleeps exact 30ms");

        // 4. 1-second 120Hz Choreographer simulation: paced 33fps vs slowFlow 16fps wakeup counts & 0 wasted spins
        int pacedWakeups = 0;
        int pacedWasted = 0;
        long lastFrame = 0L;
        long simTime = 1000L;
        while (simTime < 2000L) {
            long delay = FramePacer.computeDelayMs(false, true, false, simTime, lastFrame);
            ok(delay >= 0L, "Paced loop must stay scheduled");
            // Quantize Choreographer wakeup to next 120Hz VSync (~8.33ms)
            long target = simTime + delay;
            simTime = Math.max(simTime + 8L, ((target + 7L) / 8L) * 8L);
            pacedWakeups++;
            if (FramePacer.shouldDeferFrame(false, true, false, simTime, lastFrame)) {
                pacedWasted++;
            } else {
                lastFrame = simTime;
            }
        }
        ok(pacedWakeups >= 28 && pacedWakeups <= 36,
                "1s paced animation should wake ~30-34 times (vs 120 before), got " + pacedWakeups);
        ok(pacedWasted == 0, "Delayed pacing should have 0 wasted spin wakeups, got " + pacedWasted);

        int slowWakeups = 0;
        int slowWasted = 0;
        lastFrame = 0L;
        simTime = 3000L;
        while (simTime < 4000L) {
            long delay = FramePacer.computeDelayMs(false, false, true, simTime, lastFrame);
            long target = simTime + delay;
            simTime = Math.max(simTime + 8L, ((target + 7L) / 8L) * 8L);
            slowWakeups++;
            if (FramePacer.shouldDeferFrame(false, false, true, simTime, lastFrame)) {
                slowWasted++;
            } else {
                lastFrame = simTime;
            }
        }
        ok(slowWakeups >= 14 && slowWakeups <= 19,
                "1s slowFlow should wake ~16 times (vs 120 before), got " + slowWakeups);
        ok(slowWasted == 0, "SlowFlow delayed pacing should have 0 wasted spin wakeups, got " + slowWasted);

        // 5. VSync early-wake tolerance: waking 2ms early (28ms vs 30ms) executes cleanly without double wakeup
        ok(!FramePacer.shouldDeferFrame(false, true, false, 5028L, 5000L),
                "Early VSync wakeup within 3ms tolerance should execute without deferring");
        ok(FramePacer.shouldDeferFrame(false, true, false, 5015L, 5000L),
                "Genuinely early wakeup (15ms < 27ms) should defer");

        // 6. Zero-latency 120Hz preemption: mid-sleep 30ms delayed callback immediately preempted when fullRate arrives
        ok(FramePacer.shouldPreempt(true, true, 5030L, 0L, 5005L),
                "Immediate 120Hz burst must preempt pending 30ms delayed callback");
        ok(!FramePacer.shouldPreempt(true, false, 5005L, 0L, 5005L),
                "Already-immediate callback must not be redundantly removed/re-posted");

        // 7. Upgrade preemption: 60ms slowFlow sleep preempted when 30ms paced interaction starts
        ok(FramePacer.shouldPreempt(true, true, 5060L, 25L, 5005L),
                "Faster 30ms interaction must preempt slower 60ms delayed sleep");
        ok(!FramePacer.shouldPreempt(true, true, 5030L, 28L, 5005L),
                "Nearly identical due time within 4ms margin should not churn Choreographer");

        System.out.println("PASS: FramePacer delayed sleep (" + pacedWakeups + "/s paced, "
                + slowWakeups + "/s slowFlow, 0 wasted spins) & 0ms 120Hz preemption");
    }
}

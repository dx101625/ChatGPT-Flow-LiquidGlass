package app.chatgpt.flow;

public final class ComposerTypingEffectsTest {
    public static void main(String[] args) {
        ComposerTypingEffects fx = new ComposerTypingEffects();
        float d = 3f;
        long t = 1000L;

        // 1. First cursor observation initializes cleanly without false particles or jelly
        fx.observeCursor(100f, 40f, 96f, d, false, t);
        check(fx.activeParticleCount(t) == 0, "fresh cursor should not burst particles");
        check(fx.activeJellyCount(t) == 0, "fresh cursor should not create jelly span");
        check(Math.abs(fx.currentCursorX() - 100f) < 0.01f, "initial cursor should snap to x");

        // 2. Typing rightward spawns a jelly span and glides cursor smoothly
        t += 120L;
        fx.observeCursor(142f, 40f, 96f, d, false, t);
        check(fx.activeJellyCount(t) == 1, "rightward typing should spawn 1 jelly span");
        check(fx.activeParticleCount(t) == 0, "typing should not spawn delete particles");
        check(fx.isBurstAnimating(t), "typing should trigger high-rate animation");
        fx.step(t + 16L);
        check(fx.currentCursorX() > 100f && fx.currentCursorX() < 142f,
                "spring cursor should smoothly glide between 100 and 142, got " + fx.currentCursorX());

        // 3. Composing overlap merges instead of stacking duplicate jelly spans
        t += 40L;
        fx.observeCursor(156f, 40f, 96f, d, false, t);
        check(fx.activeJellyCount(t) <= 2, "sequential typing keeps bounded jelly spans");
        fx.observeCursor(156f, 40f, 96f, d, false, t + 10L);
        check(fx.activeJellyCount(t + 10L) <= 2, "stationary redraw should not add jelly spans");

        // 4. Backspace deletion spawns energy particles and clears overlapping jelly
        t += 80L;
        fx.observeCursor(114f, 40f, 96f, d, false, t);
        int burst = fx.activeParticleCount(t);
        check(burst >= 9 && burst <= 14, "backspace deletion should spawn 9..14 particles, got " + burst);
        check(fx.isBurstAnimating(t), "active particles should request burst frames");

        // 5. Touch-suppressed caret tap does NOT falsely burst particles or jelly
        t += 600L;
        fx.step(t);
        check(fx.activeParticleCount(t) == 0, "particles should expire cleanly after ~470ms");
        fx.noteTouchInteraction(t);
        fx.observeCursor(60f, 40f, 96f, d, false, t + 50L);
        check(fx.activeParticleCount(t + 50L) == 0, "tapping to move caret must not spawn delete particles");
        fx.observeCursor(100f, 40f, 96f, d, false, t + 100L);
        check(fx.activeJellyCount(t + 100L) == 0, "tapping to move caret must not spawn jelly text");

        // 6. Idle blur/dismissal fades out cursor and returns to 0fps sleep
        long idleEnd = t + 2000L;
        fx.step(idleEnd);
        check(!fx.needsFrame(idleEnd), "idle cursor after timeout must return to 0fps");

        System.out.println("PASS: composer energy cursor spring, delete particles, jelly text dedup, touch suppression and 0fps idle");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}

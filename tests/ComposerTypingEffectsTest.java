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

        // 6. Multiline forward wrap snaps cleanly without diagonal slash and clears old-line jelly
        t += 200L;
        fx.observeCursor(300f, 40f, 96f, d, false, t);
        fx.observeCursor(330f, 40f, 96f, d, false, t + 60L);
        check(fx.activeJellyCount(t + 60L) == 1, "typing near line end spawns jelly span");
        fx.observeCursor(42f, 104f, 160f, d, false, t + 120L);
        check(Math.abs(fx.currentCursorX() - 42f) < 0.01f && Math.abs(fx.currentCursorTop() - 104f) < 0.01f,
                "forward line wrap should snap cursor cleanly to new line without diagonal drag");
        check(fx.activeJellyCount(t + 120L) == 0, "forward line wrap clears previous-line jelly spans");

        // 7. Multiline internal scroll translates cursor/particles in lockstep and drops stale jelly
        t += 160L;
        fx.observeCursor(84f, 104f, 160f, d, false, t);
        check(fx.activeJellyCount(t) == 1, "typing on second line spawns jelly span");
        fx.onInnerScroll(0f, -64f);
        check(Math.abs(fx.targetCursorTop() - 40f) < 0.01f, "inner vertical scroll shifts cursor Y in lockstep");
        check(fx.activeJellyCount(t) == 0, "inner scroll clears stale jelly spans so adjacent lines are never mis-clipped");

        // 8. Rapid multi-character burst merges & caps jelly spans to <= 3 for smooth multiline FPS
        for (int i = 0; i < 8; i++) {
            t += 20L;
            fx.observeCursor(84f + (i + 1) * 18f, 40f, 96f, d, false, t);
        }
        check(fx.activeJellyCount(t) <= 3, "rapid typing keeps active jelly spans bounded to <= 3");

        // 9. Pure mid-text caret tap & teardrop handle drag (textChanged=false, no Activity touch needed):
        //    must NEVER spawn delete particles or jelly spans, glides briskly within <= 96ms, and snaps on drag.
        t += 500L;
        for (int i = 0; i < 20; i++) fx.step(t - 320L + i * 16L);
        fx.step(t);
        float beforeTapX = fx.currentCursorX();
        fx.observeCursor(120f, 40f, 96f, d, false, t, false, 0);
        check(fx.activeParticleCount(t) == 0, "pure caret tap left must not spawn delete particles");
        check(fx.activeJellyCount(t) == 0, "pure caret tap must clear/suppress jelly spans");
        // Immediate same-frame step should not leap from stale dt after idle
        fx.step(t);
        check(Math.abs(fx.currentCursorX() - beforeTapX) < 0.01f, "first-frame draw must not jump on stale dt");
        // Crisp 120Hz glide settles almost completely within 96ms (no 380ms stall)
        for (int i = 1; i <= 12; i++) fx.step(t + i * 8L);
        check(Math.abs(fx.currentCursorX() - 120f) < 6f,
                "fast caret glide should converge within 96ms, got " + fx.currentCursorX());
        // Continuous cursor-handle drag snaps 1:1 with zero particles/jelly even moving rightward or leftward
        t += 120L;
        fx.observeCursor(168f, 40f, 96f, d, false, t, false, 0);
        check(Math.abs(fx.currentCursorX() - 168f) < 0.01f, "continuous handle drag should snap 1:1 to handle");
        check(fx.activeJellyCount(t) == 0 && fx.activeParticleCount(t) == 0,
                "dragging cursor handle must not trigger jelly or delete particles");

        // 10. Real insertion in the middle of text (textChanged=true, textDelta=+1) still triggers jelly cleanly
        t += 220L;
        fx.observeCursor(210f, 40f, 96f, d, false, t, true, 1);
        check(fx.activeJellyCount(t) == 1, "inserting text in middle should still spawn jelly span");

        // 11. Simulated dictation waveform rolling leftward without verified text edit must NEVER spawn particles
        t += 400L;
        fx.observeCursor(500f, 40f, 96f, d, false, t, false, 0);
        for (int i = 1; i <= 6; i++) {
            t += 24L;
            fx.observeCursor(500f - i * 18f, 40f, 96f, d, false, t, false, 0);
            check(fx.activeParticleCount(t) == 0 && fx.activeJellyCount(t) == 0,
                    "leftward non-edit bar motion must never emit delete particles or jelly");
        }

        // 12. Instant 0ms reset on soft-keyboard dismissal / composer collapse clears cursor immediately
        fx.reset();
        check(fx.cursorVisibility(t) == 0f && !fx.needsFrame(t),
                "reset() on IME dismiss must clear cursor immediately with zero linger");

        // 13. Idle blur/dismissal fades out cursor and returns to 0fps sleep
        t += 100L;
        fx.observeCursor(180f, 40f, 96f, d, false, t, false, 0);
        long idleEnd = t + 1800L;
        fx.step(idleEnd);
        check(!fx.needsFrame(idleEnd), "idle cursor after timeout must return to 0fps");

        System.out.println("PASS: composer energy cursor spring, multiline wrap/scroll alignment, delete particles, jelly dedup and 0fps idle");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}

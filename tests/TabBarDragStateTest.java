package app.chatgpt.flow;

import android.view.MotionEvent;

public final class TabBarDragStateTest {
    private static void ok(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        float d = 3f;
        long t = 1000L;

        // 1. Bottom 4-tab dock: low 6dp slop, 14dp vertical tolerance, 1:1 spring follow, crossing haptic & release snap
        TabBarDragState dock = new TabBarDragState(false);
        dock.updateDockBounds(60f, 2500f, 1212f, 2650f);
        dock.updateSlots(
                new float[]{72f, 354f, 636f, 918f},
                new float[]{342f, 624f, 906f, 1188f},
                4);
        dock.observeNativePill(207f, 2575f, 240f, 126f, d, t);

        // Press slightly above the dock (within 14dp comfort zone) on tab 0
        ok(dock.observePointer(MotionEvent.ACTION_DOWN, 207f, 2465f, d, t) == 0,
                "Press within 14dp vertical tolerance should engage dock");
        ok(dock.isPressedOrDragging(), "Dock should be pressed");

        // Move 7dp horizontally (> 6dp slop) starts drag cleanly
        t += 16L;
        ok(dock.observePointer(MotionEvent.ACTION_MOVE, 207f + 21f, 2468f, d, t) == 1,
                "Moving > 6dp horizontally should enter drag and cancel native press");
        ok(dock.isDragging(), "Dock should be dragging");

        // Drag into slot 1 -> triggers crossing haptic once
        t += 16L;
        ok(dock.observePointer(MotionEvent.ACTION_MOVE, 480f, 2575f, d, t) == 2, "Drag move consumed");
        ok(dock.consumeCrossHaptic(), "Crossing from slot 0 to slot 1 should trigger cross haptic");
        ok(!dock.consumeCrossHaptic(), "Cross haptic should be one-shot");

        // Spring tracks finger briskly with velocity stretch & squash
        float xMid = dock.currentDropletScreenX(207f, t + 16L);
        float wMid = dock.currentDropletWidth(240f, d, t + 16L);
        float sqMid = dock.currentVerticalSquash(d);
        ok(xMid > 260f, "Spring droplet should chase finger briskly, got " + xMid);
        ok(wMid > 240f, "High-speed horizontal glide should gently stretch width, got " + wMid);
        ok(sqMid < 1f && sqMid >= 0.94f, "High-speed glide should gently tuck height, got " + sqMid);

        // Drag past right edge -> rubber-band damping (exceeds last slot center softly, never shoots off-screen)
        t += 32L;
        dock.observePointer(MotionEvent.ACTION_MOVE, 1380f, 2575f, d, t);
        ok(dock.consumeCrossHaptic(), "Crossing to last slot triggers cross haptic");
        for (int i = 1; i <= 14; i++) dock.currentDropletScreenX(207f, t + i * 8L);
        float edgeX = dock.currentDropletScreenX(207f, t + 120L);
        float lastCenter = (918f + 1188f) * 0.5f; // 1053
        ok(edgeX > lastCenter && edgeX < lastCenter + 22f * d,
                "Rubber-band overshoot should soften beyond last slot center, got " + edgeX);

        // Release on slot 3 -> returns 3, targets exact slot center (1053), triggers confirm haptic
        t += 128L;
        ok(dock.observePointer(MotionEvent.ACTION_UP, 1020f, 2575f, d, t) == 3,
                "Releasing on different slot should switch tab");
        ok(dock.consumeConfirmHaptic(), "Release switch should trigger confirm haptic");
        ok(Math.abs(dock.pendingTapX() - lastCenter) < 0.01f,
                "Synthesized tap must hit exact slot 3 center 1053, got " + dock.pendingTapX());
        ok(Math.abs(dock.pendingTapY() - 2575f) < 0.01f, "Synthesized tap Y matches calibrated pill center");

        // Spring settles cleanly and returns to 0fps idle
        for (int i = 1; i <= 60; i++) dock.currentDropletScreenX(lastCenter, t + i * 8L);
        ok(!dock.animating(t + 500L), "Settled dock droplet must return to 0fps idle");

        // 2. No quick-flick switch: short fast swipe staying inside startSlot cancels cleanly without switching
        t += 600L;
        dock.observeNativePill(207f, 2575f, 240f, 126f, d, t);
        dock.observePointer(MotionEvent.ACTION_DOWN, 140f, 2575f, d, t);
        t += 8L;
        ok(dock.observePointer(MotionEvent.ACTION_MOVE, 280f, 2575f, d, t) == 1, "Starts drag inside slot 0");
        t += 8L;
        ok(dock.observePointer(MotionEvent.ACTION_UP, 310f, 2575f, d, t) == 2,
                "Fast release still inside start slot must NOT quick-flick switch");
        ok(!dock.consumeConfirmHaptic(), "Cancelled-back drag must not trigger confirm haptic");

        // 3. Codex unequal-width top host selector ("全部" | "Cloud" | "LAPTOP-70S08A0N"):
        //    compact shuttle during drag + releasing in gap snaps to nearest real slot center + morphs to true width
        TabBarDragState top = new TabBarDragState(true);
        top.updateDockBounds(40f, 320f, 1040f, 440f);
        top.updateSlots(
                new float[]{40f, 220f, 480f},
                new float[]{200f, 460f, 1040f},
                3);
        t += 600L;
        top.observeNativePill(120f, 380f, 160f, 110f, d, t);
        top.observePointer(MotionEvent.ACTION_DOWN, 120f, 380f, d, t);
        t += 16L;
        ok(top.observePointer(MotionEvent.ACTION_MOVE, 240f, 380f, d, t) == 1, "Top bar enters drag");
        ok(top.consumeCrossHaptic(), "Crossing into Cloud triggers cross haptic");

        // Drag onto wide "LAPTOP-70S08A0N" slot (560px wide): shuttle stays compact (<= 104dp + stretch) while dragging
        t += 16L;
        top.observePointer(MotionEvent.ACTION_MOVE, 700f, 380f, d, t);
        ok(top.consumeCrossHaptic(), "Crossing into LAPTOP triggers cross haptic");
        for (int i = 1; i <= 10; i++) top.currentDropletWidth(160f, d, t + i * 8L);
        float shuttleW = top.currentDropletWidth(160f, d, t + 88L);
        ok(shuttleW <= 104f * d * 1.15f, "Top bar shuttle stays compact during drag, got " + shuttleW);

        // Release right in the gap (x=475, closer to LAPTOP [480..1040] than Cloud [220..460])
        t += 96L;
        ok(top.observePointer(MotionEvent.ACTION_UP, 475f, 380f, d, t) == 3,
                "Release in gap between Cloud and LAPTOP still selects nearest slot cleanly");
        float laptopCenter = (480f + 1040f) * 0.5f; // 760
        ok(Math.abs(top.pendingTapX() - laptopCenter) < 0.01f,
                "Gap release must target exact LAPTOP slot center 760, got " + top.pendingTapX());

        // After release, droplet width elastically morphs up to LAPTOP's real slot width (560px)
        for (int i = 1; i <= 50; i++) top.currentDropletWidth(160f, d, t + i * 8L);
        float settledW = top.currentDropletWidth(560f, d, t + 408L);
        ok(settledW > 500f && settledW <= 580f,
                "Post-release width should morph to LAPTOP real width ~560, got " + settledW);

        System.out.println("PASS: iOS 26 tab-bar & variable-width top-bar spring physics, slot snapping, rubber-band and haptics");
    }
}

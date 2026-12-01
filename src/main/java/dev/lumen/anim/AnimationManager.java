package dev.lumen.anim;

/**
 * Central frame clock. Every animation reads its delta from here, so one frame is measured exactly once
 * and animations stay frame-rate independent without allocating anything per frame.
 */
public final class AnimationManager {
    private static long lastNanos = System.nanoTime();
    private static final long START = System.nanoTime();
    private static float rawDelta = 0.016f;
    private static float speed = 1f;

    private AnimationManager() {}

    /** Advances the clock. Call once at the start of a rendered frame. */
    public static void frame() {
        long now = System.nanoTime();
        float d = (now - lastNanos) / 1_000_000_000f;
        lastNanos = now;
        if (d < 0) d = 0;
        if (d > 0.1f) d = 0.1f; // avoid jumps after a hitch or when the GUI was closed
        rawDelta = d;
    }

    /** Delta in seconds scaled by the user's animation speed. */
    public static float delta() { return rawDelta * speed; }

    /** Unscaled delta in seconds. */
    public static float rawDelta() { return rawDelta; }

    /** Seconds since the mod was loaded. */
    public static float time() { return (System.nanoTime() - START) / 1_000_000_000f; }

    public static long millis() { return System.currentTimeMillis(); }

    public static void setSpeed(float s) { speed = Math.max(0.1f, s); }

    public static float speed() { return speed; }
}

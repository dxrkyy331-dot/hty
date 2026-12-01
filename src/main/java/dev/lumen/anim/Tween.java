package dev.lumen.anim;

/** Duration based animation from 0 to 1 (or back) with an easing curve. */
public final class Tween {
    private float progress;
    private boolean forward = true;
    private float duration;
    private Easing easing;

    public Tween(float durationSeconds, Easing easing) {
        this.duration = durationSeconds;
        this.easing = easing;
    }

    public float update() {
        float step = duration <= 0 ? 1f : AnimationManager.delta() / duration;
        progress += forward ? step : -step;
        if (progress > 1f) progress = 1f;
        if (progress < 0f) progress = 0f;
        return value();
    }

    /** Eased value without advancing. */
    public float value() { return easing.apply(progress); }

    public float linear() { return progress; }

    public void setDirection(boolean forward) { this.forward = forward; }

    public boolean forward() { return forward; }

    public void reset(float p) { this.progress = p; }

    public void setEasing(Easing e) { this.easing = e; }

    public void setDuration(float d) { this.duration = d; }

    public boolean done() { return forward ? progress >= 1f : progress <= 0f; }
}

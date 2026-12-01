package dev.lumen.anim;

/**
 * Critically-damped style smoothing toward a target. Frame-rate independent:
 * value += (target - value) * (1 - e^(-speed * dt)).
 */
public final class Animation {
    private float value;
    private float target;
    private final float speed;

    public Animation(float initial, float speed) {
        this.value = initial;
        this.target = initial;
        this.speed = speed;
    }

    public Animation(float speed) {
        this(0f, speed);
    }

    public float update() {
        float diff = target - value;
        if (diff == 0f) return value;
        float k = 1f - (float) Math.exp(-speed * AnimationManager.delta());
        value += diff * k;
        if (Math.abs(target - value) < 0.0005f) value = target;
        return value;
    }

    /** Sets the target and advances one frame. */
    public float animate(float target) {
        this.target = target;
        return update();
    }

    public float animate(boolean on) {
        return animate(on ? 1f : 0f);
    }

    public void setTarget(float t) { this.target = t; }

    public void set(float v) {
        this.value = v;
        this.target = v;
    }

    public float get() { return value; }

    public float target() { return target; }

    public boolean finished() { return value == target; }
}

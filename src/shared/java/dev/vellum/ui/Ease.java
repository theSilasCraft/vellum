package dev.vellum.ui;

/** Small easing kit. All inputs are seconds or 0..1 progress. */
public final class Ease {

    private Ease() {
    }

    public static float clamp01(float value) {
        return value < 0 ? 0 : Math.min(value, 1);
    }

    public static float smooth(float t) {
        t = clamp01(t);
        return t * t * (3 - 2 * t);
    }

    public static float outCubic(float t) {
        t = clamp01(t);
        float inv = 1 - t;
        return 1 - inv * inv * inv;
    }

    public static float inOutCubic(float t) {
        t = clamp01(t);
        return t < 0.5f ? 4 * t * t * t : 1 - (float) Math.pow(-2 * t + 2, 3) / 2;
    }

    /** Overshoots once, then settles: the drop of a wax seal. */
    public static float outBack(float t) {
        t = clamp01(t);
        float c1 = 1.70158f;
        float c3 = c1 + 1;
        float inv = t - 1;
        return 1 + c3 * inv * inv * inv + c1 * inv * inv;
    }

    /** 0 -> 1 -> 0 triangle for a pulse. */
    public static float pulse(float t) {
        t = clamp01(t);
        return (float) Math.sin(t * Math.PI);
    }

    /** Frame-rate independent approach toward a target. */
    public static float approach(float current, float target, float speed, float deltaSeconds) {
        float factor = 1 - (float) Math.exp(-speed * deltaSeconds);
        return current + (target - current) * factor;
    }
}

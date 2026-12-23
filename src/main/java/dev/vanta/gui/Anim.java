package dev.vanta.gui;

public final class Anim {
    /** Frame-rate independent glide towards a target. */
    public static float approach(float v, float target, float speed, float dt) {
        float n = v + (target - v) * (1 - (float) Math.exp(-speed * dt));
        return Math.abs(target - n) < 0.001f ? target : n;
    }
    /** Eased progress of the slice [from, to] of a 0..1 timeline. */
    public static float stage(float p, float from, float to) {
        float t = Math.max(0, Math.min(1, (p - from) / (to - from)));
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }
}

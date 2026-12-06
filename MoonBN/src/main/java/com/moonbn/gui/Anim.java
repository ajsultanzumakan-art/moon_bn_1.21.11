package com.moonbn.gui;

import java.util.HashMap;
import java.util.Map;

/** Плавные анимации: значение по ключу плавно приближается к цели. Вызывай frame() раз за кадр. */
public final class Anim {
    private static final Map<String, Float> VALUES = new HashMap<>();
    private static long last = System.nanoTime();
    private static float dt = 0.016f;

    private Anim() {}

    public static void frame() {
        long now = System.nanoTime();
        dt = Math.min(0.1f, (now - last) / 1.0e9f);
        last = now;
    }

    /** Плавно ведёт значение ключа к цели (0..1). Первый раз сразу равно цели, без разгона. */
    public static float to(String key, float target, float speed) {
        float cur = VALUES.getOrDefault(key, target);
        cur += (target - cur) * Math.min(1.0f, dt * speed);
        if (Math.abs(target - cur) < 0.003f) cur = target;
        VALUES.put(key, cur);
        return cur;
    }
}

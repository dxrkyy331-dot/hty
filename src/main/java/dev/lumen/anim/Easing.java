package dev.lumen.anim;

/** Common easing curves. All map 0..1 to roughly 0..1. */
public enum Easing {
    LINEAR {
        public float apply(float t) { return t; }
    },
    OUT_CUBIC {
        public float apply(float t) { float u = 1 - t; return 1 - u * u * u; }
    },
    IN_OUT_CUBIC {
        public float apply(float t) { return t < 0.5f ? 4 * t * t * t : 1 - (float) Math.pow(-2 * t + 2, 3) / 2; }
    },
    OUT_QUINT {
        public float apply(float t) { float u = 1 - t; return 1 - u * u * u * u * u; }
    },
    OUT_BACK {
        public float apply(float t) {
            float c1 = 1.50158f, c3 = c1 + 1;
            float u = t - 1;
            return 1 + c3 * u * u * u + c1 * u * u;
        }
    },
    OUT_EXPO {
        public float apply(float t) { return t >= 1 ? 1 : 1 - (float) Math.pow(2, -10 * t); }
    };

    public abstract float apply(float t);
}

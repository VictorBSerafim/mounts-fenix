package fenix.mounts;

/** Converts between the jump strength attribute and the height, in blocks, of a fully charged jump. */
final class Jump {
    private static final double GRAVITY = 0.08;
    private static final double AIR_DRAG = 0.98;
    private static final int BISECTIONS = 40;

    private Jump() {}

    static double height(double strength) {
        double height = 0;
        for (double speed = strength; speed > 0; speed = (speed - GRAVITY) * AIR_DRAG) {
            height += speed;
        }
        return height;
    }

    /** What must be added to the strength to jump that much higher. The height grows faster than the strength. */
    static double extraStrength(double strength, double heightFactor) {
        if (heightFactor <= 1 || strength <= 0) {
            return 0;
        }
        double target = height(strength) * heightFactor;
        double low = strength;
        double high = strength * heightFactor;
        for (int i = 0; i < BISECTIONS; i++) {
            double middle = (low + high) / 2;
            if (height(middle) < target) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return high - strength;
    }
}

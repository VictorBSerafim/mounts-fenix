package fenix.mounts;

import org.bukkit.Fluid;

/**
 * The rider's client moves the mount, and it knows the gravity attribute. Changing the gravity lets the client do the
 * floating by itself, so it stays smooth. In water, a mount ends up moving 0.3125 x gravity blocks per tick.
 */
enum Buoyancy {
    /** The gravity of the game, on land or standing on the bottom of shallow water. */
    NONE(Double.NaN),
    HOLD(0),
    RISE(-0.16),
    SURGE(-0.48);

    /** Part of the body under the surface while floating. The rider's head stays well above it. */
    private static final double SUBMERGED = 0.6;
    private static final double SLOW_RISE_FROM = 1;
    /** Wider than what a mount still moves before a new order reaches a client with a slow connection. */
    private static final double HOLD_ABOVE = 0.3;
    private static final double HOLD_BELOW = 0.1;

    /** Lava slows a mount down more than water, but the same gravity moves it 1.6 times faster: 0.5 x gravity. */
    private static final double LAVA_GRAVITY = 0.3125 / 0.5;

    private final double gravity;

    Buoyancy(double gravity) {
        this.gravity = gravity;
    }

    /** NaN for the gravity of the game. */
    double gravityIn(Fluid fluid) {
        return fluid == Fluid.LAVA ? gravity * LAVA_GRAVITY : gravity;
    }

    /** Depth is measured from the surface to the feet. */
    static Buoyancy of(double depth, double bodyHeight, boolean standing) {
        double excess = depth - bodyHeight * SUBMERGED;
        if (excess > SLOW_RISE_FROM) {
            return SURGE;
        }
        if (standing && excess <= HOLD_ABOVE) {
            return NONE;
        }
        if (excess > HOLD_BELOW) {
            return RISE;
        }
        return excess >= -HOLD_ABOVE ? HOLD : NONE;
    }
}

package fenix.mounts;

import org.bukkit.Fluid;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Llama;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** One mount with a player on it, from getting on to getting off. */
final class Ride {
    private static final int SADDLE_CHECK_TICKS = 10;
    private static final int SAVE_TICKS = 100;
    private static final int ICE_RENEW_TICKS = 20;
    /** Longer steps are teleports. */
    private static final double MAX_STEP = 3;
    private static final int DEPTH_LIMIT = 5;
    /** How far below a jumping mount the water starts to freeze, so that the ice is there when it lands. */
    private static final int LANDING_REACH = 4;
    private static final double LEAP_DEPTH = 0.6;
    private static final double LEAP_SPEED = 0.42;
    /** Lava takes away half of the speed in each tick. */
    private static final double LAVA_LEAP_SPEED = 0.8;
    private static final int LEAP_WAIT_TICKS = 12;
    /** A second leap this soon means that the first found no ice to land on, so the mount goes back to floating for a while. */
    private static final int FAILED_LEAP_TICKS = 40;
    private static final int LEAP_PAUSE_TICKS = 200;
    private static final int TICK_MILLISECONDS = 50;
    /** Time to notice the mount and to tell the client about the ice, besides the ping. */
    private static final int ICE_LEAD_TICKS = 3;
    private static final double MAX_ICE_LEAD = 8;
    private static final double SPEED_SMOOTHING = 0.3;
    /** Time for an order to take effect, besides the ping. */
    private static final int ORDER_TICKS = 2;
    private static final double SHORE_DISTANCE = 0.4;

    final AbstractHorse mount;
    private final Mounts mounts;
    private final boolean swims;
    private Saddle saddle;
    private boolean saddled;
    private boolean savedFromVoid;
    /** NaN while the mount has the gravity of the game. */
    private double gravity = Double.NaN;
    private Location last;
    private Block lastIce;
    private int lastLeap = -FAILED_LEAP_TICKS;
    private int leapsPausedUntil;
    /** Blocks per tick. Positions sent by a client arrive unevenly, so it is an average. */
    private final Vector speed = new Vector();
    private int jumpCountsAt;
    private double points;
    private int age;

    Ride(AbstractHorse mount, Mounts mounts) {
        this.mount = mount;
        this.mounts = mounts;
        swims = mounts.settings.swimming() && !(mount instanceof Llama) && mount.getType() != EntityType.SKELETON_HORSE;
        last = mount.getLocation();
    }

    /** Returns false when there is no player on the mount anymore. */
    boolean tick() {
        Player rider = rider();
        if (rider == null || mount.isDead()) {
            return false;
        }
        if (!mount.isValid()) {
            // Someone has just joined the server on it, and the chunk is not ready yet.
            return true;
        }
        Location now = mount.getLocation();
        if (age % SADDLE_CHECK_TICKS == 0) {
            readSaddle();
            savedFromVoid = mounts.rescue.protects(mount);
            if (savedFromVoid) {
                mounts.rescue.rememberGround(mount, now);
            }
        }
        age++;
        if (savedFromVoid && VoidRescue.isFallingOut(now)) {
            mounts.rescue.rescue(mount);
            now = mount.getLocation();
        }
        boolean wet = mount.isInWater();
        boolean freezes = saddle == Saddle.ICE && mount.getType() != EntityType.SKELETON_HORSE;
        Vector step = stepTo(now);
        speed.multiply(1 - SPEED_SMOOTHING).add(step.clone().multiply(SPEED_SMOOTHING));
        Block surface = freezes && wet && age >= leapsPausedUntil ? leapTarget(now, rider) : null;
        if (surface != null) {
            leaveWater(surface, now, step);
        } else {
            swim(wet, now, step, rider);
        }
        if (freezes) {
            freeze(now, rider);
        }
        train(rider, step);
        last = now;
        return true;
    }

    /** The server does not know the speed of a mount moved by a client, only where it has been. Teleports count as standing still. */
    private Vector stepTo(Location now) {
        if (!now.getWorld().equals(last.getWorld()) || now.distanceSquared(last) > MAX_STEP * MAX_STEP) {
            return new Vector();
        }
        return now.toVector().subtract(last.toVector());
    }

    private Player rider() {
        for (var passenger : mount.getPassengers()) {
            if (passenger instanceof Player player) {
                return player;
            }
        }
        return null;
    }

    /** Covers every way of changing the saddle, including commands and other plugins. */
    private void readSaddle() {
        var item = mount.getInventory().getSaddle();
        Saddle current = mounts.items.saddleOf(item);
        saddled = item != null && !item.isEmpty();
        if (current != saddle || age == 0) {
            saddle = current;
            mounts.bonuses.refresh(mount);
        }
    }

    boolean swims() {
        return swims;
    }

    private void swim(boolean wet, Location now, Vector step, Player rider) {
        // The Ember saddle is a bonus of the saddle, so it also works on the skeleton horse, which sinks in water.
        Fluid fluid = wet && swims ? Fluid.WATER : saddle == Saddle.EMBER && mount.isInLava() ? Fluid.LAVA : null;
        if (fluid == null) {
            endBuoyancy();
            return;
        }
        double depth = depth(now, fluid);
        if (rider.getCurrentInput().isForward() && depth < mount.getHeight() && isAtShore(now, depth)) {
            leap(step, fluid == Fluid.LAVA ? LAVA_LEAP_SPEED : LEAP_SPEED);
            return;
        }
        // Where the mount will be when its client gets the order. Without this, slow connections make it jump out of the water.
        double rising = Math.max(0, step.getY()) * (ORDER_TICKS + pingTicks(rider));
        setGravity(Buoyancy.of(depth - rising, mount.getHeight(), isStanding(now)).gravityIn(fluid));
    }

    /** The game only helps an animal up a bank when its feet are close to the top, and a floating one is lower than that. */
    private boolean isAtShore(Location now, double depth) {
        double reach = mount.getWidth() / 2 + SHORE_DISTANCE;
        double angle = Math.toRadians(now.getYaw());
        Block bank = now.clone().add(-Math.sin(angle) * reach, depth, Math.cos(angle) * reach).getBlock();
        return bank.isCollidable() && bank.getRelative(0, 1, 0).isPassable() && bank.getRelative(0, 2, 0).isPassable();
    }

    private void leap(Vector step, double speed) {
        endBuoyancy();
        if (age - lastLeap >= LEAP_WAIT_TICKS) {
            lastLeap = age;
            mount.setVelocity(new Vector(step.getX(), speed, step.getZ()));
        }
    }

    private static int pingTicks(Player rider) {
        return rider.getPing() / TICK_MILLISECONDS;
    }

    /** From the surface to the feet. Deeper water than the limit makes no difference. */
    private static double depth(Location feet, Fluid fluid) {
        World world = feet.getWorld();
        int x = feet.getBlockX();
        int y = feet.getBlockY();
        int z = feet.getBlockZ();
        if (!isFluid(world, x, y, z, fluid)) {
            return 0;
        }
        int top = y;
        while (top - y < DEPTH_LIMIT && isFluid(world, x, top + 1, z, fluid)) {
            top++;
        }
        return top + world.getFluidData(x, top, z).computeHeight(new Location(world, x, top, z)) - feet.getY();
    }

    static boolean isWater(Location place) {
        return isWater(place.getWorld(), place.getBlockX(), place.getBlockY(), place.getBlockZ());
    }

    private static boolean isWater(World world, int x, int y, int z) {
        return isFluid(world, x, y, z, Fluid.WATER);
    }

    /** Also true for the flowing kind of the fluid. */
    private static boolean isFluid(World world, int x, int y, int z, Fluid fluid) {
        Fluid found = world.getFluidData(x, y, z).getFluidType();
        return found == fluid || found == (fluid == Fluid.LAVA ? Fluid.FLOWING_LAVA : Fluid.FLOWING_WATER);
    }

    private static boolean isStanding(Location feet) {
        return feet.clone().subtract(0, 0.3, 0).getBlock().isSolid();
    }

    private void endBuoyancy() {
        setGravity(Double.NaN);
    }

    private void setGravity(double wanted) {
        if (Double.compare(wanted, gravity) == 0) {
            return;
        }
        gravity = wanted;
        AttributeInstance attribute = mount.getAttribute(Attribute.GRAVITY);
        NamespacedKey key = mounts.buoyancyKey;
        attribute.removeModifier(key);
        if (!Double.isNaN(wanted)) {
            // Never saved: after a crash the animal comes back with its normal weight.
            attribute.addTransientModifier(new AttributeModifier(key, wanted - attribute.getValue(), AttributeModifier.Operation.ADD_NUMBER));
        }
    }

    /** The water block on top of the mount's column, when there is room above it and it may be frozen. */
    private Block leapTarget(Location now, Player rider) {
        Block top = now.getBlock();
        for (int i = 0; i < DEPTH_LIMIT && isWater(top.getWorld(), top.getX(), top.getY() + 1, top.getZ()); i++) {
            top = top.getRelative(0, 1, 0);
        }
        // The rider's head is about three blocks above the feet.
        for (int i = 1; i <= 4; i++) {
            if (!top.getRelative(0, i, 0).isPassable()) {
                return null;
            }
        }
        return mounts.ice.mayFreeze(rider, top) ? top : null;
    }

    /** With the Ice saddle, a floating mount leaps out of the water. The ice appears while it is in the air. */
    private void leaveWater(Block surface, Location now, Vector step) {
        double depth = surface.getY() + 1 - now.getY();
        if (depth > LEAP_DEPTH) {
            setGravity((depth > LEAP_DEPTH + 1.5 ? Buoyancy.SURGE : Buoyancy.RISE).gravityIn(Fluid.WATER));
            return;
        }
        int sinceLastLeap = age - lastLeap;
        if (sinceLastLeap >= LEAP_WAIT_TICKS && sinceLastLeap < FAILED_LEAP_TICKS) {
            leapsPausedUntil = age + LEAP_PAUSE_TICKS;
        }
        leap(step, LEAP_SPEED);
    }

    private void freeze(Location now, Player rider) {
        // A fall that would hurt has to end in water, not on ice.
        if (mount.getFallDistance() > mount.getAttribute(Attribute.SAFE_FALL_DISTANCE).getValue()) {
            lastIce = null;
            return;
        }
        Block below = now.clone().add(0, 0.01, 0).getBlock().getRelative(0, -1, 0);
        int reach = mount.isOnGround() ? 1 : LANDING_REACH;
        for (int i = 1; i < reach && below.getType().isAir(); i++) {
            below = below.getRelative(0, -1, 0);
        }
        if (below.equals(lastIce) && age % ICE_RENEW_TICKS != 0) {
            return;
        }
        lastIce = below;
        mounts.ice.freezeAround(below, mount, rider);
        // A fast mount would reach the edge before its client hears about the new ice.
        Vector lead = speed.clone().setY(0).multiply(ICE_LEAD_TICKS + pingTicks(rider));
        if (lead.lengthSquared() > MAX_ICE_LEAD * MAX_ICE_LEAD) {
            lead.normalize().multiply(MAX_ICE_LEAD);
        }
        if (lead.lengthSquared() >= 1) {
            mounts.ice.freezeAround(below.getLocation().add(lead).getBlock(), mount, rider);
        }
    }

    private void train(Player rider, Vector step) {
        if (isDriven(rider)) {
            points += Math.hypot(step.getX(), step.getZ()) * mounts.settings.training().pointsPerBlock();
        }
        if (age % SAVE_TICKS == 0) {
            save();
        }
    }

    /** Being carried by water, a boat or an animal that walks by itself is not training. */
    private boolean isDriven(Player rider) {
        if (!saddled || mount.isInsideVehicle()) {
            return false;
        }
        Input input = rider.getCurrentInput();
        return input.isForward() || input.isBackward() || input.isLeft() || input.isRight();
    }

    void jumped() {
        if (saddled && age >= jumpCountsAt) {
            jumpCountsAt = age + mounts.settings.training().ticksBetweenJumps();
            points += mounts.settings.training().pointsPerJump();
        }
    }

    private void save() {
        int whole = (int) points;
        points -= whole;
        mounts.train(mount, whole);
    }

    void end() {
        if (mount.isDead()) {
            return;
        }
        endBuoyancy();
        save();
    }
}

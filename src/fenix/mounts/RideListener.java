package fenix.mounts;

import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.HorseJumpEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Follows who gets on and off. */
final class RideListener implements Listener {
    /** A tap on the key gives 0.4 and a full bar gives 1. */
    private static final float CHARGED_JUMP = 0.7f;

    private final Mounts mounts;

    RideListener(Mounts mounts) {
        this.mounts = mounts;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMount(EntityMountEvent event) {
        if (event.getEntity() instanceof Player && event.getMount() instanceof AbstractHorse mount) {
            mounts.start(mount);
        }
    }

    /** Someone who left the server while riding comes back on the same animal. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (event.getPlayer().getVehicle() instanceof AbstractHorse mount) {
            mounts.start(mount);
        }
    }

    /** The animal is saved together with the player, right after this. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        if (event.getPlayer().getVehicle() instanceof AbstractHorse mount) {
            mounts.stop(mount);
        }
    }

    /**
     * The game takes riders off when their eyes go under water, which a fall into it does before the mount comes up.
     * Player.isUnderWater() is still false at that moment.
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDismount(EntityDismountEvent event) {
        if (event.isCancellable() && event.getEntity() instanceof Player player && event.getDismounted() instanceof AbstractHorse mount
            && Ride.isWater(player.getEyeLocation()) && !player.isSneaking() && !player.isDead() && mount.isValid()) {
            Ride ride = mounts.rideOf(mount);
            if (ride != null && ride.swims()) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onJump(HorseJumpEvent event) {
        Ride ride = mounts.rideOf(event.getEntity());
        if (ride != null && event.getPower() >= CHARGED_JUMP) {
            ride.jumped();
        }
    }
}

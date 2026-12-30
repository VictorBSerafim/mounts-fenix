package fenix.mounts;

import io.papermc.paper.entity.TeleportFlag;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/** A horse in Enderite armor that falls into the void goes back, with its riders, to the last safe ground it was ridden on. */
final class VoidRescue implements Listener {
    /**
     * Blocks below the world. The void starts to hurt at 64, and a player in full Enderite armor would then be taken away
     * alone by that armor.
     */
    private static final int DEPTH = 24;
    private static final long MILLISECONDS_PER_MINUTE = 60_000;

    private final Plugin plugin;
    private final HorseArmors armors;
    private final MountPlaces places;
    private final int waitMinutes;
    private final NamespacedKey groundKey;
    private final NamespacedKey groundWorldKey;
    private final NamespacedKey lastRescueKey;

    VoidRescue(Plugin plugin, HorseArmors armors, MountPlaces places, int waitMinutes) {
        this.plugin = plugin;
        this.armors = armors;
        this.places = places;
        this.waitMinutes = waitMinutes;
        groundKey = new NamespacedKey(plugin, "safe_ground");
        groundWorldKey = new NamespacedKey(plugin, "safe_ground_world");
        lastRescueKey = new NamespacedKey(plugin, "last_void_rescue");
    }

    boolean protects(AbstractHorse mount) {
        return armors.isWearing(mount, HorseArmor.ENDERITE);
    }

    static boolean isFallingOut(Location place) {
        return place.getY() < place.getWorld().getMinHeight() - DEPTH;
    }

    /** Kept in the animal, so it also works when it falls alone or after a restart. */
    void rememberGround(AbstractHorse mount, Location now) {
        if (SafeSpot.at(now, mount.getWidth(), mount.getHeight()) == null) {
            return;
        }
        PersistentDataContainer data = mount.getPersistentDataContainer();
        data.set(groundKey, PersistentDataType.INTEGER_ARRAY, new int[] {now.getBlockX(), now.getBlockY(), now.getBlockZ()});
        data.set(groundWorldKey, PersistentDataType.STRING, now.getWorld().getKey().toString());
    }

    void rescue(AbstractHorse mount) {
        Location ground = availableGround(mount);
        if (ground != null) {
            move(mount, ground);
        }
    }

    /** For a horse that nobody is riding. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.VOID || !(event.getEntity() instanceof AbstractHorse mount) || !protects(mount)) {
            return;
        }
        Location ground = availableGround(mount);
        if (ground != null) {
            event.setCancelled(true);
            // The game is still handling the damage, so the horse moves on the next tick.
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (mount.isValid()) {
                    move(mount, ground);
                }
            });
        }
    }

    /** Null during the wait, or when there is no known ground in this world. */
    private Location availableGround(AbstractHorse mount) {
        PersistentDataContainer data = mount.getPersistentDataContainer();
        Long last = data.get(lastRescueKey, PersistentDataType.LONG);
        int[] ground = data.get(groundKey, PersistentDataType.INTEGER_ARRAY);
        World world = mount.getWorld();
        if (last != null && System.currentTimeMillis() - last < waitMinutes * MILLISECONDS_PER_MINUTE
            || ground == null || !world.getKey().toString().equals(data.get(groundWorldKey, PersistentDataType.STRING))) {
            return null;
        }
        // Usually still loaded, since the horse has just fallen from there.
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                world.getChunkAt((ground[0] + x) >> 4, (ground[2] + z) >> 4);
            }
        }
        Location place = new Location(world, ground[0] + 0.5, ground[1], ground[2] + 0.5, mount.getYaw(), 0);
        Location spot = SafeSpot.at(place, mount.getWidth(), mount.getHeight());
        return spot != null ? spot : SafeSpot.near(place, mount.getWidth(), mount.getHeight());
    }

    private void move(AbstractHorse mount, Location ground) {
        if (!mount.teleport(ground, TeleportCause.PLUGIN, TeleportFlag.EntityState.RETAIN_PASSENGERS)) {
            return;
        }
        mount.getPersistentDataContainer().set(lastRescueKey, PersistentDataType.LONG, System.currentTimeMillis());
        mount.setVelocity(new Vector());
        mount.setFallDistance(0);
        places.moved(mount);
        ground.getWorld().playSound(ground, Sound.ITEM_TOTEM_USE, SoundCategory.NEUTRAL, 0.6f, 1.4f);
        ground.getWorld().spawnParticle(Particle.PORTAL, ground.clone().add(0, 1, 0), 80, 0.6, 0.8, 0.6);
        for (Entity passenger : mount.getPassengers()) {
            passenger.setFallDistance(0);
            if (passenger instanceof Player player) {
                player.sendActionBar(Component.text("A Enderite salvou você e o cavalo do vazio. Ela volta a funcionar em "
                    + waitMinutes + " min.", HorseArmor.ENDERITE.color));
            }
        }
    }
}

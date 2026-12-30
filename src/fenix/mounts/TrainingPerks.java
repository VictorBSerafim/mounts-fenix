package fenix.mounts;

import org.bukkit.Bukkit;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Enemy;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason;
import org.bukkit.plugin.Plugin;
import org.bukkit.tag.DamageTypeTags;

/** What training gives besides health and jump. It only acts when the animal heals or gets hurt. */
final class TrainingPerks implements Listener {
    private final Plugin plugin;
    private final Training training;

    TrainingPerks(Plugin plugin, Training training) {
        this.plugin = plugin;
        this.training = training;
    }

    /** The game heals one point at random times. More points at the same times heal faster, with no task of our own. */
    @EventHandler(ignoreCancelled = true)
    public void onHeal(EntityRegainHealthEvent event) {
        if (event.getRegainReason() == RegainReason.REGEN && event.getEntity() instanceof AbstractHorse mount) {
            event.setAmount(event.getAmount() * training.healing(mount));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMonsterHit(EntityDamageEvent event) {
        if (event.getEntity() instanceof AbstractHorse mount && event.getDamageSource().getCausingEntity() instanceof Enemy
            && !DamageTypeTags.IS_FIRE.isTagged(event.getDamageSource().getDamageType())) {
            double less = training.monsterProtection(mount);
            if (less > 0) {
                event.setDamage(event.getDamage() * (1 - less));
            }
        }
    }

    /**
     * The game makes one in three hits rear the animal, right after this event, and a rearing animal stands still.
     * Players are only told about it in the next tick, after the task below has already undone it.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent event) {
        if (event.getEntity() instanceof AbstractHorse mount && !mount.isRearing() && training.hasCourage(mount)) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (mount.isRearing()) {
                    mount.setRearing(false);
                }
            });
        }
    }
}

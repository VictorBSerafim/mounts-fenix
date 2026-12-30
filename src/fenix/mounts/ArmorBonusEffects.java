package fenix.mounts;

import java.util.EnumSet;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.EntityEffect;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** What the bonuses of horse armors do. Everything happens when somebody gets hurt; no task runs. */
final class ArmorBonusEffects implements Listener {
    /** Fractions of the damage, and the wait of the last chance. */
    record Strength(double thorns, double wall, double guardian, int lastChanceMinutes) {}

    private static final Set<DamageCause> MELEE = EnumSet.of(DamageCause.ENTITY_ATTACK, DamageCause.ENTITY_SWEEP_ATTACK);
    private static final Set<DamageCause> EXPLOSIONS = EnumSet.of(DamageCause.BLOCK_EXPLOSION, DamageCause.ENTITY_EXPLOSION);
    /** Nothing saves from these in the game either. */
    private static final Set<DamageCause> UNAVOIDABLE = EnumSet.of(DamageCause.VOID, DamageCause.KILL, DamageCause.SUICIDE, DamageCause.WORLD_BORDER);
    /** Four hearts. The guardian stops helping before the help kills the horse. */
    private static final double GUARDIAN_MIN_HEALTH = 8;
    private static final double SAVED_HEALTH = 0.3;
    private static final int SAFE_TICKS = 200;
    private static final long MILLISECONDS_PER_MINUTE = 60_000;

    private final HorseArmors armors;
    private final Strength strength;
    private final NamespacedKey lastChanceKey;

    ArmorBonusEffects(Plugin plugin, HorseArmors armors, Strength strength) {
        this.armors = armors;
        this.strength = strength;
        lastChanceKey = new NamespacedKey(plugin, "last_chance");
    }

    @EventHandler(ignoreCancelled = true)
    public void onDistantHit(EntityDamageEvent event) {
        if ((event.getCause() == DamageCause.PROJECTILE || EXPLOSIONS.contains(event.getCause()))
            && event.getEntity() instanceof AbstractHorse mount && armors.bonusOf(mount) == ArmorBonus.WALL) {
            event.setDamage(event.getDamage() * (1 - strength.wall()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMelee(EntityDamageByEntityEvent event) {
        if (MELEE.contains(event.getCause()) && event.getDamager() instanceof LivingEntity attacker
            && event.getEntity() instanceof AbstractHorse mount && armors.bonusOf(mount) == ArmorBonus.THORNS && strength.thorns() > 0) {
            // The thorns are a cause of their own, so two horses with thorns do not hurt each other forever.
            attacker.damage(event.getDamage() * strength.thorns(), DamageSource.builder(DamageType.THORNS).withCausingEntity(mount).withDirectEntity(mount).build());
            mount.getWorld().playSound(mount, Sound.ENCHANT_THORNS_HIT, SoundCategory.NEUTRAL, 1, 1);
        }
    }

    /** Falls, hunger, drowning and the like stay with the player, and a hit stopped by a shield is not shared. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onRiderHurt(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player rider) || !(rider.getVehicle() instanceof AbstractHorse mount)
            || !(event instanceof EntityDamageByEntityEvent) && !EXPLOSIONS.contains(event.getCause())
            || event.getFinalDamage() <= 0 || armors.bonusOf(mount) != ArmorBonus.GUARDIAN) {
            return;
        }
        double share = event.getDamage() * strength.guardian();
        if (share <= 0 || mount.getHealth() - share < GUARDIAN_MIN_HEALTH) {
            return;
        }
        event.setDamage(event.getDamage() - share);
        // The same explosion may have just hit the horse too, and the game ignores a second hit that comes too soon.
        mount.setNoDamageTicks(0);
        mount.damage(share, event.getDamageSource());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeadlyHit(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof AbstractHorse mount) || event.getFinalDamage() < mount.getHealth()
            || UNAVOIDABLE.contains(event.getCause()) || armors.bonusOf(mount) != ArmorBonus.LAST_CHANCE) {
            return;
        }
        // Kept in the horse, so that swapping armors does not skip the wait.
        Long last = mount.getPersistentDataContainer().get(lastChanceKey, PersistentDataType.LONG);
        long now = System.currentTimeMillis();
        if (last != null && now - last < strength.lastChanceMinutes() * MILLISECONDS_PER_MINUTE) {
            return;
        }
        event.setCancelled(true);
        mount.getPersistentDataContainer().set(lastChanceKey, PersistentDataType.LONG, now);
        mount.setHealth(mount.getAttribute(Attribute.MAX_HEALTH).getValue() * SAVED_HEALTH);
        // A cancelled hit gives no protection from the ones that come with it, such as the arrows of a volley.
        mount.setNoDamageTicks(mount.getMaximumNoDamageTicks());
        mount.setLastDamage(event.getDamage());
        mount.setFireTicks(0);
        mount.setFallDistance(0);
        // Enough to walk out of lava or away from the fight.
        mount.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, SAFE_TICKS, 0));
        mount.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, SAFE_TICKS, 1));
        mount.playEffect(EntityEffect.PROTECTED_FROM_DEATH);
        tell(mount);
    }

    private void tell(AbstractHorse mount) {
        Component message = Component.text("A Última Chance salvou ", ArmorBonus.LAST_CHANCE.color).append(mount.name())
            .append(Component.text(". Ela volta a funcionar em " + strength.lastChanceMinutes() + " min."));
        boolean ridden = false;
        for (var passenger : mount.getPassengers()) {
            if (passenger instanceof Player rider) {
                rider.sendMessage(message);
                ridden = true;
            }
        }
        Player owner = mount.getOwnerUniqueId() == null ? null : Bukkit.getPlayer(mount.getOwnerUniqueId());
        if (!ridden && owner != null) {
            owner.sendMessage(message);
        }
    }
}

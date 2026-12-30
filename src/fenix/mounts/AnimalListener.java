package fenix.mounts;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Player;
import org.bukkit.entity.Steerable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.tag.DamageTypeTags;
import org.bukkit.util.BoundingBox;

/** What players do to the animals: saddles, paper and feed. */
final class AnimalListener implements Listener {
    private final Plugin plugin;
    private final Mounts mounts;
    private final MountItems items;
    private final Bonuses bonuses;
    private final Training training;
    private final MountSheet sheet;
    private final int pointsPerFeed;

    AnimalListener(Plugin plugin, Mounts mounts, MountSheet sheet) {
        this.plugin = plugin;
        this.mounts = mounts;
        this.sheet = sheet;
        items = mounts.items;
        bonuses = mounts.bonuses;
        training = mounts.training;
        pointsPerFeed = mounts.settings.training().pointsPerFeed();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        ItemStack held = player.getInventory().getItem(event.getHand());
        if (event.getRightClicked() instanceof Steerable) {
            if (items.saddleOf(held) != null) {
                // The game would turn it into a common saddle.
                event.setCancelled(true);
                tell(player, "Esta sela só serve em cavalos, burros, mulas e camelos.");
            }
            return;
        }
        if (!(event.getRightClicked() instanceof AbstractHorse mount)) {
            return;
        }
        if (items.isFeed(held)) {
            event.setCancelled(true);
            feed(player, mount, held);
        } else if (event.getHand() == EquipmentSlot.HAND && held.getType() == Material.PAPER && !held.hasItemMeta()) {
            event.setCancelled(true);
            sheet.show(player, mount);
        } else if (held.getType() == Material.SADDLE) {
            refreshSoon(mount);
        }
    }

    private void feed(Player player, AbstractHorse mount, ItemStack feed) {
        if (!training.canTrain(mount)) {
            tell(player, "Esta montaria não pode treinar. Ela precisa ser adulta e domada.");
        } else if (training.isComplete(mount)) {
            tell(player, "Esta montaria já está no nível máximo de treino.");
        } else {
            if (player.getGameMode() != GameMode.CREATIVE) {
                feed.subtract();
            }
            mount.getWorld().playSound(mount, Sound.ENTITY_HORSE_EAT, SoundCategory.NEUTRAL, 1, 1);
            mount.getWorld().spawnParticle(Particle.HEART, mount.getLocation().add(0, mount.getHeight(), 0), 3, 0.4, 0.2, 0.4);
            mounts.train(mount, pointsPerFeed);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        onInventoryUse(event);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        onInventoryUse(event);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        onInventoryUse(event);
    }

    private void onInventoryUse(InventoryEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof AbstractHorse mount) {
            refreshSoon(mount);
        }
    }

    /** These events come before the saddle changes place. */
    private void refreshSoon(AbstractHorse mount) {
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTask(plugin, () -> bonuses.refresh(mount));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        if (items.saddleOf(event.getItem()) == null || !(event.getBlock().getBlockData() instanceof Directional dispenser)) {
            return;
        }
        Block target = event.getBlock().getRelative(dispenser.getFacing());
        BoundingBox box = BoundingBox.of(target);
        if (!target.getWorld().getNearbyEntities(box, Steerable.class::isInstance).isEmpty()) {
            event.setCancelled(true);
            return;
        }
        target.getWorld().getNearbyEntities(box, AbstractHorse.class::isInstance).forEach(entity -> refreshSoon((AbstractHorse) entity));
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof AbstractHorse mount && DamageTypeTags.IS_FIRE.isTagged(event.getDamageSource().getDamageType())
            && items.saddleOf(mount.getInventory().getSaddle()) == Saddle.EMBER) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        if (event.getEntity() instanceof AbstractHorse) {
            bonuses.removeBoots(event.getDrops());
        }
    }

    private static void tell(Player player, String message) {
        player.sendMessage(Component.text(message, NamedTextColor.RED));
    }
}

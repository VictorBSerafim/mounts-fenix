package fenix.mounts;

import io.papermc.paper.entity.TeleportFlag;
import io.papermc.paper.event.player.PlayerItemCooldownEvent;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Leashable;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.MusicInstrument;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.entity.CraftAbstractHorse;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LeashHitch;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.MusicInstrumentMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * Links a trumpet to a fully trained mount and brings the mount when it is played. The animal is always moved, never
 * created again, so it keeps everything it carries and cannot be duplicated.
 */
final class Trumpets implements Listener {
    /** The size of a horse, used before the mount is loaded and its own size is known. */
    private static final double USUAL_WIDTH = 1.4;
    private static final double USUAL_HEIGHT = 1.6;
    private static final double PASSENGER_HEIGHT = 1.95;
    private static final int PAUSE_AFTER_LINK_TICKS = 20;
    private static final double LEAD_LENGTH = 12;

    private final Plugin plugin;
    private final MountItems items;
    private final Training training;
    private final MountPlaces places;
    private final MountFinder finder;
    private final int waitTicks;
    private final Set<UUID> coming = new HashSet<>();
    private boolean settingWait;

    Trumpets(Plugin plugin, MountItems items, Training training, MountPlaces places, MountFinder finder, int waitTicks) {
        this.plugin = plugin;
        this.items = items;
        this.training = training;
        this.places = places;
        this.finder = finder;
        this.waitTicks = waitTicks;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof AbstractHorse mount)) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack trumpet = player.getInventory().getItem(event.getHand());
        if (items.isTrumpet(trumpet)) {
            event.setCancelled(true);
            link(player, mount, trumpet);
        }
    }

    private void link(Player player, AbstractHorse mount, ItemStack trumpet) {
        if (!training.canTrain(mount) || !training.isComplete(mount)) {
            tell(player, "A trombeta só pode ser vinculada a uma montaria no nível " + training.maxLevel() + " de treino.");
        } else if (!isOwner(player, mount)) {
            tell(player, "Esta montaria é de outro jogador.");
        } else {
            places.link(mount, player);
            items.linkTrumpet(trumpet, mount, player);
            setWait(player, PAUSE_AFTER_LINK_TICKS);
            player.playSound(mount, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.PLAYERS, 1, 1);
            player.sendMessage(Component.text("Trombeta vinculada: ", NamedTextColor.GREEN).append(mount.name()));
        }
    }

    /** Camels have no owner in the game, so theirs is whoever linked the first trumpet. */
    private boolean isOwner(Player player, AbstractHorse mount) {
        UUID owner = mount.getOwnerUniqueId() != null ? mount.getOwnerUniqueId() : places.linker(mount);
        return owner == null || owner.equals(player.getUniqueId());
    }

    /**
     * The game starts this wait exactly when a horn is played, unlike the click events, which also come when the player
     * opens a door with the trumpet in hand.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlay(PlayerItemCooldownEvent event) {
        if (settingWait || event.getType() != Material.GOAT_HORN || !event.getCooldownGroup().equals(items.trumpetWaitGroup())) {
            return;
        }
        if (event.getCooldown() <= MountItems.HELD_TO_THE_END_TICKS) {
            // The player held the button until the horn ended. That would replace the longer wait already running.
            event.setCancelled(true);
            return;
        }
        // The wait of the horn itself starts right after this event and would replace the one set by a successful call.
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            PlayerInventory inventory = player.getInventory();
            ItemStack trumpet = items.isTrumpet(inventory.getItemInMainHand()) ? inventory.getItemInMainHand() : inventory.getItemInOffHand();
            if (player.isOnline() && items.isTrumpet(trumpet)) {
                call(player, trumpet);
            }
        });
    }

    private void call(Player player, ItemStack trumpet) {
        MountItems.TrumpetLink link = items.trumpetLink(trumpet);
        if (link == null) {
            tell(player, "Esta trombeta não está vinculada. Clique com ela em uma montaria sua no nível " + training.maxLevel() + ".");
            return;
        }
        if (!link.player().equals(player.getUniqueId())) {
            tell(player, "Esta trombeta foi vinculada por outro jogador e não atende você.");
            return;
        }
        MountPlaces.Place place = places.of(link.mount());
        if (place == null) {
            items.unlinkTrumpet(trumpet);
            tell(player, "Esta montaria morreu. A trombeta está livre para outro vínculo.");
            return;
        }
        AbstractHorse mount = MountFinder.loaded(link.mount());
        if (mount != null) {
            bring(player, mount);
            return;
        }
        World world = player.getWorld();
        if (!place.world().equals(world.getKey())) {
            tellOtherDimension(player);
        } else if (place.rider() != null && player.getServer().getPlayer(place.rider()) == null) {
            tell(player, "Outro jogador saiu do jogo montado na sua montaria. Ela volta quando ele entrar.");
        } else if (SafeSpot.near(player.getLocation(), USUAL_WIDTH, USUAL_HEIGHT) == null) {
            tellNoRoom(player);
        } else if (coming.add(link.mount())) {
            finder.find(link.mount(), place, world, found -> {
                coming.remove(link.mount());
                if (!player.isOnline() || player.isDead()) {
                    return;
                }
                if (found == null) {
                    tell(player, "A montaria não foi encontrada. Ela foi vista por último perto de x "
                        + (place.chunkX() * 16 + 8) + ", z " + (place.chunkZ() * 16 + 8) + ".");
                } else {
                    bring(player, found);
                }
            });
        }
    }

    private void bring(Player player, AbstractHorse mount) {
        if (!mount.getWorld().equals(player.getWorld())) {
            tellOtherDimension(player);
            return;
        }
        if (!isOwner(player, mount)) {
            tell(player, "Esta montaria agora é de outro jogador.");
            return;
        }
        if (mount.getPassengers().contains(player)) {
            tell(player, "Você já está nesta montaria.");
            return;
        }
        if (mount.getPassengers().stream().anyMatch(Player.class::isInstance)) {
            tell(player, "Outro jogador está usando a sua montaria.");
            return;
        }
        Location from = mount.getLocation();
        Location spot = SafeSpot.near(player.getLocation(), mount.getWidth(),
            mount.getHeight() + (mount.isEmpty() ? 0 : PASSENGER_HEIGHT));
        if (spot == null) {
            tellNoRoom(player);
            return;
        }
        // Villagers and other passengers come along. A boat or minecart carrying the mount stays.
        if (!mount.teleport(spot, TeleportCause.PLUGIN, TeleportFlag.EntityState.RETAIN_PASSENGERS)) {
            tell(player, "A montaria não conseguiu vir.");
            return;
        }
        mount.setVelocity(new Vector());
        mount.setFallDistance(0);
        mount.getPathfinder().stopPathfinding();
        dropLead(mount);
        save(from, spot);
        places.moved(mount);
        setWait(player, waitTicks);
        spot.getWorld().spawnParticle(Particle.CLOUD, spot.clone().add(0, 0.5, 0), 20, 0.6, 0.4, 0.6, 0.02);
    }

    /** The lead falls next to the mount. Left alone, a mount tied to a fence would load that fence's chunk to look for it. */
    private static void dropLead(AbstractHorse mount) {
        Leashable animal = ((CraftAbstractHorse) mount).getHandle();
        if (animal.getLeashData() == null) {
            return;
        }
        if (!animal.isLeashed()) {
            // Just loaded: the game has not looked for the other end yet.
            animal.setLeashData(null);
            mount.getWorld().dropItem(mount.getLocation(), new ItemStack(Material.LEAD));
            return;
        }
        Entity holder = mount.getLeashHolder();
        animal.dropLeash();
        if (holder instanceof LeashHitch knot && knot.getNearbyEntities(LEAD_LENGTH, LEAD_LENGTH, LEAD_LENGTH).stream()
            .noneMatch(other -> other instanceof LivingEntity tied && tied.isLeashed() && knot.equals(tied.getLeashHolder()))) {
            knot.remove();
        }
    }

    /**
     * The game saves each chunk at its own time, up to minutes apart. A crash in between would lose the animal, or leave it
     * in both places. Saving the new place first and the old one right after leaves no such gap.
     */
    private static void save(Location from, Location to) {
        ServerLevel level = ((CraftWorld) to.getWorld()).getHandle();
        for (Location place : new Location[] {to, from}) {
            var chunk = level.moonrise$getChunkTaskScheduler().chunkHolderManager.getChunkHolder(place.getBlockX() >> 4, place.getBlockZ() >> 4);
            if (chunk != null) {
                chunk.save(false);
            }
        }
    }

    /** All trumpets of a player share the same wait. */
    private void setWait(Player player, int ticks) {
        settingWait = true;
        try {
            player.setCooldown(items.createTrumpet(null), ticks);
        } finally {
            settingWait = false;
        }
    }

    /** Each horn has its own call, and the trumpet keeps the one of the horn it was made from. */
    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        if (!(event.getRecipe() instanceof Keyed recipe) || !recipe.getKey().equals(items.trumpetKey())) {
            return;
        }
        for (ItemStack ingredient : event.getInventory().getMatrix()) {
            if (items.isTrumpet(ingredient)) {
                event.getInventory().setResult(null);
                return;
            }
            if (ingredient != null && ingredient.getItemMeta() instanceof MusicInstrumentMeta horn && horn.getInstrument() != null) {
                MusicInstrument instrument = horn.getInstrument();
                event.getInventory().setResult(items.createTrumpet(instrument));
            }
        }
    }

    private static void tellOtherDimension(Player player) {
        tell(player, "A sua montaria está em outra dimensão.");
    }

    private static void tellNoRoom(Player player) {
        tell(player, "Não há um lugar livre e seguro para a montaria perto de você.");
    }

    private static void tell(Player player, String message) {
        player.sendMessage(Component.text(message, NamedTextColor.RED));
    }
}

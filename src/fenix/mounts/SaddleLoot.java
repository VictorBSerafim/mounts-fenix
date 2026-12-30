package fenix.mounts;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Container;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.Minecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.InventoryHolder;

/** Adds saddles on top of what a chest already has. No loot table is replaced. */
final class SaddleLoot implements Listener {
    private final Settings settings;
    private final MountItems items;

    SaddleLoot(Settings settings, MountItems items) {
        this.settings = settings;
        this.items = items;
    }

    @EventHandler(ignoreCancelled = true)
    public void onLoot(LootGenerateEvent event) {
        NamespacedKey table = event.getLootTable().getKey();
        Random random = ThreadLocalRandom.current();
        boolean listed = false;
        for (Saddle saddle : Saddle.values()) {
            Double chance = settings.loot().get(saddle).get(table);
            if (chance != null) {
                listed = true;
                if (random.nextDouble() < chance) {
                    event.getLoot().add(items.createSaddle(saddle));
                }
            }
        }
        if (!listed && !table.getNamespace().equals(NamespacedKey.MINECRAFT) && isChest(event.getInventoryHolder())
            && random.nextDouble() < settings.otherLoot()) {
            event.getLoot().add(items.createSaddle(Saddle.values()[random.nextInt(Saddle.values().length)]));
        }
    }

    private static boolean isChest(InventoryHolder holder) {
        return holder instanceof Container || holder instanceof DoubleChest || holder instanceof Minecart;
    }
}

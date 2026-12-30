package fenix.mounts;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Container;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.Minecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/** Adds saddles and armor templates on top of what a chest already has. No loot table is replaced. */
final class ChestLoot implements Listener {
    private final Settings settings;
    private final MountItems items;
    private final HorseArmors armors;

    ChestLoot(Settings settings, MountItems items, HorseArmors armors) {
        this.settings = settings;
        this.items = items;
        this.armors = armors;
    }

    @EventHandler(ignoreCancelled = true)
    public void onLoot(LootGenerateEvent event) {
        add(event, Saddle.values(), settings.loot(), settings.otherLoot(), items::createSaddle);
        add(event, ArmorBonus.values(), settings.templateLoot(), settings.otherTemplateLoot(), armors::createTemplate);
    }

    private static <T> void add(LootGenerateEvent event, T[] kinds, Map<T, Map<NamespacedKey, Double>> chances, double otherChance,
                                Function<T, ItemStack> maker) {
        NamespacedKey table = event.getLootTable().getKey();
        Random random = ThreadLocalRandom.current();
        boolean listed = false;
        for (T kind : kinds) {
            Double chance = chances.get(kind).get(table);
            if (chance != null) {
                listed = true;
                if (random.nextDouble() < chance) {
                    event.getLoot().add(maker.apply(kind));
                }
            }
        }
        if (!listed && !table.getNamespace().equals(NamespacedKey.MINECRAFT) && isChest(event.getInventoryHolder())
            && random.nextDouble() < otherChance) {
            event.getLoot().add(maker.apply(kinds[random.nextInt(kinds.length)]));
        }
    }

    private static boolean isChest(InventoryHolder holder) {
        return holder instanceof Container || holder instanceof DoubleChest || holder instanceof Minecart;
    }
}

package fenix.mounts;

import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.MusicInstrument;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.MusicInstrumentMeta;
import org.bukkit.inventory.meta.components.UseCooldownComponent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** The saddles, the feed and the trumpet. They look like items of the game, so they need no textures. */
final class MountItems {
    /** The mount a trumpet calls and the player it answers to. */
    record TrumpetLink(UUID mount, UUID player) {}

    /** The shortest wait the game accepts. It only tells apart a horn held until the end from one that starts to play. */
    static final int HELD_TO_THE_END_TICKS = 1;
    private static final TextColor FEED_COLOR = TextColor.color(0xF2C14E);
    private static final TextColor TRUMPET_COLOR = TextColor.color(0xFFD65C);
    private static final float TICKS_PER_SECOND = 20;

    private final NamespacedKey saddleKey;
    private final NamespacedKey feedKey;
    private final NamespacedKey trumpetKey;
    private final NamespacedKey calledMountKey;
    private final NamespacedKey callerKey;

    MountItems(Plugin plugin) {
        saddleKey = new NamespacedKey(plugin, "saddle");
        feedKey = new NamespacedKey(plugin, "feed");
        trumpetKey = new NamespacedKey(plugin, "trumpet");
        calledMountKey = new NamespacedKey(plugin, "called_mount");
        callerKey = new NamespacedKey(plugin, "caller");
    }

    ItemStack createSaddle(Saddle saddle) {
        ItemStack item = new ItemStack(Material.SADDLE);
        item.editMeta(meta -> {
            meta.itemName(Component.text(saddle.title, saddle.color));
            meta.lore(lore(saddle.description));
            meta.setRarity(ItemRarity.EPIC);
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(saddleKey, PersistentDataType.STRING, saddle.id);
        });
        return item;
    }

    /** Null for an empty slot, a common saddle or any other item. */
    Saddle saddleOf(ItemStack item) {
        if (item == null || item.getType() != Material.SADDLE) {
            return null;
        }
        String id = item.getPersistentDataContainer().get(saddleKey, PersistentDataType.STRING);
        return id == null ? null : Saddle.byId(id);
    }

    ItemStack createFeed(int amount) {
        // The game has no recipe, trade or animal that takes a poisonous potato, so nothing consumes the feed by mistake.
        ItemStack item = new ItemStack(Material.POISONOUS_POTATO, amount);
        item.editMeta(meta -> {
            meta.itemName(Component.text("Ração de Treino", FEED_COLOR));
            meta.lore(lore("Dê a uma montaria domada", "para ela ganhar treino."));
            meta.setItemModel(NamespacedKey.minecraft("hay_block"));
            meta.getPersistentDataContainer().set(feedKey, PersistentDataType.BOOLEAN, true);
        });
        item.unsetData(DataComponentTypes.FOOD);
        item.unsetData(DataComponentTypes.CONSUMABLE);
        return item;
    }

    boolean isFeed(ItemStack item) {
        return item.getType() == Material.POISONOUS_POTATO && item.getPersistentDataContainer().has(feedKey);
    }

    ShapelessRecipe feedRecipe(List<Material> ingredients, int amount) {
        return recipe(feedKey, createFeed(amount), ingredients);
    }

    private static ShapelessRecipe recipe(NamespacedKey key, ItemStack result, List<Material> ingredients) {
        ShapelessRecipe recipe = new ShapelessRecipe(key, result);
        ingredients.forEach(recipe::addIngredient);
        return recipe;
    }

    /** A goat horn, which has its own sound and gesture in every client. Without an instrument, it plays the first of the game. */
    ItemStack createTrumpet(MusicInstrument instrument) {
        ItemStack item = new ItemStack(Material.GOAT_HORN);
        item.editMeta(MusicInstrumentMeta.class, meta -> {
            meta.setInstrument(instrument == null ? MusicInstrument.PONDER_GOAT_HORN : instrument);
            meta.itemName(Component.text("Trombeta", TRUMPET_COLOR));
            meta.getPersistentDataContainer().set(trumpetKey, PersistentDataType.BOOLEAN, true);
            // Common goat horns do not wait together with trumpets.
            UseCooldownComponent wait = meta.getUseCooldown();
            wait.setCooldownSeconds(HELD_TO_THE_END_TICKS / TICKS_PER_SECOND);
            wait.setCooldownGroup(trumpetKey);
            meta.setUseCooldown(wait);
            describeFree(meta);
        });
        return item;
    }

    private static void describeFree(ItemMeta meta) {
        meta.lore(lore("Clique com ela em uma montaria sua", "no nível máximo de treino.", "Depois, toque para chamá-la."));
        meta.setEnchantmentGlintOverride(null);
    }

    boolean isTrumpet(ItemStack item) {
        return item != null && item.getType() == Material.GOAT_HORN && item.getPersistentDataContainer().has(trumpetKey);
    }

    NamespacedKey trumpetKey() {
        return trumpetKey;
    }

    NamespacedKey trumpetWaitGroup() {
        return trumpetKey;
    }

    ShapelessRecipe trumpetRecipe(List<Material> ingredients) {
        return recipe(trumpetKey, createTrumpet(null), ingredients);
    }

    void linkTrumpet(ItemStack trumpet, AbstractHorse mount, Player player) {
        trumpet.editMeta(meta -> {
            PersistentDataContainer data = meta.getPersistentDataContainer();
            data.set(calledMountKey, PersistentDataType.STRING, mount.getUniqueId().toString());
            data.set(callerKey, PersistentDataType.STRING, player.getUniqueId().toString());
            meta.lore(List.of(
                plain(Component.text("Chama: ", NamedTextColor.GRAY).append(mount.name().colorIfAbsent(NamedTextColor.WHITE))),
                plain(Component.text("Atende só: ", NamedTextColor.GRAY).append(Component.text(player.getName(), NamedTextColor.WHITE)))));
            meta.setEnchantmentGlintOverride(true);
        });
    }

    void unlinkTrumpet(ItemStack trumpet) {
        trumpet.editMeta(meta -> {
            meta.getPersistentDataContainer().remove(calledMountKey);
            meta.getPersistentDataContainer().remove(callerKey);
            describeFree(meta);
        });
    }

    /** Null when the trumpet is free. */
    TrumpetLink trumpetLink(ItemStack trumpet) {
        String mount = trumpet.getPersistentDataContainer().get(calledMountKey, PersistentDataType.STRING);
        String player = trumpet.getPersistentDataContainer().get(callerKey, PersistentDataType.STRING);
        return mount == null || player == null ? null : new TrumpetLink(UUID.fromString(mount), UUID.fromString(player));
    }

    static List<Component> lore(String... lines) {
        List<Component> lore = new ArrayList<>();
        for (String line : lines) {
            lore.add(plain(Component.text(line, NamedTextColor.GRAY)));
        }
        return lore;
    }

    private static Component plain(Component line) {
        return line.decoration(TextDecoration.ITALIC, false);
    }
}

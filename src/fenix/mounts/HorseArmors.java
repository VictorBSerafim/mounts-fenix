package fenix.mounts;

import com.google.common.collect.ImmutableMultimap;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice.MaterialChoice;
import org.bukkit.inventory.SmithingInventory;
import org.bukkit.inventory.SmithingTransformRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.tag.DamageTypeTags;

/**
 * Horse armors made at the smithing table, and the bonus templates that go on any horse armor. The new armors are diamond
 * horse armors underneath, so the game lets only horses wear them.
 */
@SuppressWarnings("UnstableApiUsage")
final class HorseArmors implements Listener {
    /** Toughness makes strong hits lose less to armor. Knockback is the fraction resisted. */
    record Protection(double armor, double toughness, double knockback) {}

    private static final Material BASE = Material.DIAMOND_HORSE_ARMOR;
    /** Written by the Enderite plugin (Gear Fenix) in its items, which are all trial keys underneath. */
    private static final NamespacedKey ENDERITE_ITEM = new NamespacedKey("enderitefenix", "id");
    private static final Material ENDERITE_BASE = Material.TRIAL_KEY;
    /** Has no recipe or use of its own; vaults only take a key with nothing changed. */
    private static final Material TEMPLATE_BASE = Material.TRIAL_KEY;
    private static final Material[] ALL = {Material.LEATHER_HORSE_ARMOR, Material.IRON_HORSE_ARMOR, Material.GOLDEN_HORSE_ARMOR, BASE};

    private final Map<HorseArmor, Protection> protections;
    private final NamespacedKey armorKey;
    private final NamespacedKey netheriteRecipe;
    private final NamespacedKey enderiteRecipe;
    private final NamespacedKey templateKey;
    private final NamespacedKey bonusKey;
    private final Map<NamespacedKey, ArmorBonus> bonusRecipes = new HashMap<>();

    HorseArmors(Plugin plugin, Map<HorseArmor, Protection> protections) {
        this.protections = protections;
        armorKey = new NamespacedKey(plugin, "horse_armor");
        netheriteRecipe = new NamespacedKey(plugin, "netherite_horse_armor");
        enderiteRecipe = new NamespacedKey(plugin, "enderite_horse_armor");
        templateKey = new NamespacedKey(plugin, "armor_template");
        bonusKey = new NamespacedKey(plugin, "armor_bonus");
        for (ArmorBonus bonus : ArmorBonus.values()) {
            bonusRecipes.put(new NamespacedKey(plugin, "horse_armor_" + bonus.id), bonus);
        }
    }

    /** The recipes only open the slots of the table. What comes out is decided in onSmithing. */
    void register(boolean enderite) {
        Bukkit.addRecipe(new SmithingTransformRecipe(netheriteRecipe, create(HorseArmor.NETHERITE),
            new MaterialChoice(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE), new MaterialChoice(BASE), new MaterialChoice(Material.NETHERITE_INGOT)), true);
        if (enderite) {
            Bukkit.addRecipe(new SmithingTransformRecipe(enderiteRecipe, create(HorseArmor.ENDERITE),
                new MaterialChoice(ENDERITE_BASE), new MaterialChoice(BASE), new MaterialChoice(ENDERITE_BASE)), true);
        }
        bonusRecipes.forEach((key, bonus) -> Bukkit.addRecipe(new SmithingTransformRecipe(key, withBonus(new ItemStack(BASE), bonus),
            new MaterialChoice(TEMPLATE_BASE), new MaterialChoice(ALL), new MaterialChoice(bonus.material)), true));
    }

    ItemStack createTemplate(ArmorBonus bonus) {
        ItemStack item = new ItemStack(TEMPLATE_BASE);
        item.editMeta(meta -> {
            meta.itemName(Component.text("Molde: " + bonus.title, bonus.color));
            List<Component> lore = MountItems.lore(bonus.description);
            lore.addAll(MountItems.lore("", "Na mesa de ferraria, com uma", "armadura de cavalo e:"));
            lore.add(Component.translatable(bonus.material, bonus.color).decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);
            meta.setItemModel(NamespacedKey.minecraft(bonus.trim + "_armor_trim_smithing_template"));
            setLook(meta, bonus.look());
            meta.setRarity(ItemRarity.EPIC);
            meta.getPersistentDataContainer().set(templateKey, PersistentDataType.STRING, bonus.id);
        });
        return item;
    }

    /** A copy of the armor with the bonus in place of the one it had. */
    private ItemStack withBonus(ItemStack piece, ArmorBonus bonus) {
        ArmorBonus old = bonusOf(piece);
        ItemStack changed = piece.asOne();
        changed.editMeta(meta -> {
            List<Component> lore = new ArrayList<>(meta.hasLore() ? meta.lore() : List.of());
            if (old != null) {
                Set<String> oldLines = bonusLore(old).stream().map(HorseArmors::plain).collect(Collectors.toSet());
                lore.removeIf(line -> oldLines.contains(plain(line)));
            }
            lore.addAll(bonusLore(bonus));
            meta.lore(lore);
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(bonusKey, PersistentDataType.STRING, bonus.id);
        });
        return changed;
    }

    private static List<Component> bonusLore(ArmorBonus bonus) {
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text(bonus.title, bonus.color).decoration(TextDecoration.ITALIC, false));
        lore.addAll(MountItems.lore(bonus.description));
        return lore;
    }

    private static String plain(Component line) {
        return PlainTextComponentSerializer.plainText().serialize(line);
    }

    /** Null when the armor has none, or when there is no armor. */
    ArmorBonus bonusOf(ItemStack armor) {
        String id = armor == null || armor.isEmpty() ? null : armor.getPersistentDataContainer().get(bonusKey, PersistentDataType.STRING);
        return id == null ? null : ArmorBonus.byId(id);
    }

    ArmorBonus bonusOf(AbstractHorse mount) {
        return bonusOf(mount.getEquipment().getItem(EquipmentSlot.BODY));
    }

    ItemStack create(HorseArmor armor) {
        return upgrade(new ItemStack(BASE), armor);
    }

    /** A copy of the piece. Its name, enchantments and other plugins' data stay. */
    private ItemStack upgrade(ItemStack piece, HorseArmor armor) {
        ItemStack upgraded = piece.asOne();
        Protection protection = protections.get(armor);
        upgraded.editMeta(meta -> {
            meta.itemName(Component.text(armor.title, armor.color));
            meta.setAttributeModifiers(ImmutableMultimap.of(
                Attribute.ARMOR, modifier(protection.armor()),
                Attribute.ARMOR_TOUGHNESS, modifier(protection.toughness()),
                Attribute.KNOCKBACK_RESISTANCE, modifier(protection.knockback())));
            meta.setDamageResistant(DamageTypeTags.IS_FIRE);
            List<Component> lore = new ArrayList<>(meta.hasLore() ? meta.lore() : List.of());
            lore.addAll(MountItems.lore(armor.description));
            meta.lore(lore);
            setLook(meta, armor.look());
            meta.getPersistentDataContainer().set(armorKey, PersistentDataType.STRING, armor.id);
        });
        Equippable equippable = upgraded.getData(DataComponentTypes.EQUIPPABLE);
        upgraded.setData(DataComponentTypes.EQUIPPABLE, equippable.toBuilder().assetId(armor.asset()).build());
        return upgraded;
    }

    private static AttributeModifier modifier(double amount) {
        return new AttributeModifier(NamespacedKey.minecraft("armor.body"), amount, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.BODY);
    }

    private static void setLook(ItemMeta meta, String look) {
        CustomModelDataComponent data = meta.getCustomModelDataComponent();
        List<String> names = new ArrayList<>(data.getStrings());
        if (names.isEmpty()) {
            names.add(look);
        } else {
            names.set(0, look);
        }
        data.setStrings(names);
        meta.setCustomModelDataComponent(data);
    }

    /** Null for an empty slot, an armor of the game or any other item. */
    HorseArmor of(ItemStack item) {
        if (item == null || item.getType() != BASE) {
            return null;
        }
        String id = item.getPersistentDataContainer().get(armorKey, PersistentDataType.STRING);
        return id == null ? null : HorseArmor.byId(id);
    }

    boolean isWearing(AbstractHorse mount, HorseArmor armor) {
        return of(mount.getEquipment().getItem(EquipmentSlot.BODY)) == armor;
    }

    /** Runs after the Enderite plugin, which empties the result when its template meets a piece it does not know. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onSmithing(PrepareSmithingEvent event) {
        SmithingInventory table = event.getInventory();
        if (!(table.getRecipe() instanceof Keyed recipe)) {
            return;
        }
        ItemStack piece = table.getInputEquipment();
        if (recipe.getKey().equals(netheriteRecipe)) {
            event.setResult(of(piece) == null ? upgrade(piece, HorseArmor.NETHERITE) : null);
        } else if (recipe.getKey().equals(enderiteRecipe)) {
            boolean complete = of(piece) == HorseArmor.NETHERITE && isEnderite(table.getInputTemplate(), "template")
                && isEnderite(table.getInputMineral(), "ingot");
            event.setResult(complete ? upgrade(piece, HorseArmor.ENDERITE) : null);
        } else if (bonusRecipes.containsKey(recipe.getKey())) {
            ArmorBonus bonus = bonusRecipes.get(recipe.getKey());
            String template = table.getInputTemplate().getPersistentDataContainer().get(templateKey, PersistentDataType.STRING);
            event.setResult(bonus.id.equals(template) && bonusOf(piece) != bonus ? withBonus(piece, bonus) : null);
        }
    }

    private static boolean isEnderite(ItemStack item, String id) {
        return item != null && id.equals(item.getPersistentDataContainer().get(ENDERITE_ITEM, PersistentDataType.STRING));
    }
}

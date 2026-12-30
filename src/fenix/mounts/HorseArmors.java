package fenix.mounts;

import com.google.common.collect.ImmutableMultimap;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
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
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice.MaterialChoice;
import org.bukkit.inventory.SmithingInventory;
import org.bukkit.inventory.SmithingTransformRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.tag.DamageTypeTags;

/** Horse armors made at the smithing table. Both are diamond horse armors underneath, so the game lets only horses wear them. */
@SuppressWarnings("UnstableApiUsage")
final class HorseArmors implements Listener {
    /** Toughness makes strong hits lose less to armor. Knockback is the fraction resisted. */
    record Protection(double armor, double toughness, double knockback) {}

    private static final Material BASE = Material.DIAMOND_HORSE_ARMOR;
    /** Written by the Enderite plugin (Gear Fenix) in its items, which are all trial keys underneath. */
    private static final NamespacedKey ENDERITE_ITEM = new NamespacedKey("enderitefenix", "id");
    private static final Material ENDERITE_BASE = Material.TRIAL_KEY;

    private final Map<HorseArmor, Protection> protections;
    private final NamespacedKey armorKey;
    private final NamespacedKey netheriteRecipe;
    private final NamespacedKey enderiteRecipe;

    HorseArmors(Plugin plugin, Map<HorseArmor, Protection> protections) {
        this.protections = protections;
        armorKey = new NamespacedKey(plugin, "horse_armor");
        netheriteRecipe = new NamespacedKey(plugin, "netherite_horse_armor");
        enderiteRecipe = new NamespacedKey(plugin, "enderite_horse_armor");
    }

    /** The recipes only open the slots of the table. What comes out is decided in onSmithing. */
    void register(boolean enderite) {
        Bukkit.addRecipe(new SmithingTransformRecipe(netheriteRecipe, create(HorseArmor.NETHERITE),
            new MaterialChoice(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE), new MaterialChoice(BASE), new MaterialChoice(Material.NETHERITE_INGOT)), true);
        if (enderite) {
            Bukkit.addRecipe(new SmithingTransformRecipe(enderiteRecipe, create(HorseArmor.ENDERITE),
                new MaterialChoice(ENDERITE_BASE), new MaterialChoice(BASE), new MaterialChoice(ENDERITE_BASE)), true);
        }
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
        }
    }

    private static boolean isEnderite(ItemStack item, String id) {
        return item != null && id.equals(item.getPersistentDataContainer().get(ENDERITE_ITEM, PersistentDataType.STRING));
    }
}

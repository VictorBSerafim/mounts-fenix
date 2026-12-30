package fenix.mounts;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/** The horse armors the game does not have. The id is stored in items and used by the textures: never rename it. */
enum HorseArmor {
    NETHERITE("netherite", "Armadura de Netherite para Cavalo", NamedTextColor.WHITE),
    ENDERITE("enderite", "Armadura de Enderite para Cavalo", TextColor.color(0xB79CFF), "Salva o cavalo e quem está nele do vazio.");

    final String id;
    final String title;
    final TextColor color;
    final String[] description;

    HorseArmor(String id, String title, TextColor color, String... description) {
        this.id = id;
        this.title = title;
        this.color = color;
        this.description = description;
    }

    /** How the armor looks on the animal. */
    Key asset() {
        return Key.key("mountsfenix", id);
    }

    /** The name by which the textures pick the icon. */
    String look() {
        return "mountsfenix:" + id + "_horse_armor";
    }

    /** Null when no armor has that id. */
    static HorseArmor byId(String id) {
        for (HorseArmor armor : values()) {
            if (armor.id.equals(id)) {
                return armor;
            }
        }
        return null;
    }
}

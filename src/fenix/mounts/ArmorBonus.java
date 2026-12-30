package fenix.mounts;

import java.util.Locale;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;

/** A horse armor holds one of these. The id is stored in items: never rename it. */
enum ArmorBonus {
    THORNS("espinhos", "Espinhos", 0x7FC96B, Material.PRISMARINE_SHARD, "wild",
        "Quem bate no cavalo de perto", "recebe parte do dano de volta."),
    WALL("muralha", "Muralha", 0xC9B79C, Material.OBSIDIAN, "ward",
        "O cavalo sofre menos com flechas,", "outros projéteis e explosões."),
    GUARDIAN("guardia", "Guardiã", 0x7FD8FF, Material.GOLDEN_APPLE, "host",
        "O cavalo recebe parte do dano", "de quem está montado nele."),
    LAST_CHANCE("ultima-chance", "Última Chance", 0xFFD65C, Material.TOTEM_OF_UNDYING, "spire",
        "Salva o cavalo da morte.", "Depois, precisa de um tempo", "para funcionar de novo.");

    final String id;
    final String title;
    final TextColor color;
    /** Goes to the smithing table together with the template. */
    final Material material;
    /** The armor trim of the game that the template looks like for players without the texture pack. */
    final String trim;
    final String[] description;

    ArmorBonus(String id, String title, int color, Material material, String trim, String... description) {
        this.id = id;
        this.title = title;
        this.color = TextColor.color(color);
        this.material = material;
        this.trim = trim;
        this.description = description;
    }

    String look() {
        return "mountsfenix:" + name().toLowerCase(Locale.ROOT) + "_template";
    }

    /** Null when no bonus has that id. */
    static ArmorBonus byId(String id) {
        for (ArmorBonus bonus : values()) {
            if (bonus.id.equals(id)) {
                return bonus;
            }
        }
        return null;
    }
}

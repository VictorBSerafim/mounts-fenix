package fenix.mounts;

import net.kyori.adventure.text.format.TextColor;

/** Each saddle gives a single bonus. The id is stored in items: never rename it. */
enum Saddle {
    VIGOR("vigor", "Sela do Vigor", 0xFF5C6C, "A montaria ganha mais corações."),
    FEATHER("pena", "Sela da Pena", 0xE8F1FF, "A montaria pula mais alto e", "sofre menos com quedas."),
    EMBER("brasa", "Sela da Brasa", 0xFF9A3C, "A montaria resiste ao fogo", "e boia na lava.", "Quem monta, não."),
    ICE("gelo", "Sela do Gelo", 0x7FD8FF, "A água congela sob a montaria.", "Não funciona no cavalo esqueleto."),
    SNOW("neve", "Sela da Neve", 0xFFFFFF, "A montaria não afunda na neve fofa.");

    final String id;
    final String title;
    final TextColor color;
    final String[] description;

    Saddle(String id, String title, int color, String... description) {
        this.id = id;
        this.title = title;
        this.color = TextColor.color(color);
        this.description = description;
    }

    /** Null when no saddle has that id. */
    static Saddle byId(String id) {
        for (Saddle saddle : values()) {
            if (saddle.id.equals(id)) {
                return saddle;
            }
        }
        return null;
    }
}

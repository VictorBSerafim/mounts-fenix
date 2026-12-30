package fenix.mounts;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/** Offered on top of other server packs: a pack with its own id does not replace the others. */
record TexturePack(UUID id, String url, byte[] sha1, String prompt, boolean required) implements Listener {
    private static final int SHA1_BYTES = 20;

    static TexturePack from(ConfigurationSection config) {
        // Without a second argument, options missing from an older config.yml use the values shipped with the plugin.
        String sha1 = Objects.requireNonNullElse(config.getString("sha1"), "");
        byte[] hash = HexFormat.of().parseHex(sha1);
        if (hash.length != SHA1_BYTES) {
            throw new IllegalArgumentException("sha1 must have 40 hexadecimal digits");
        }
        return new TexturePack(UUID.nameUUIDFromBytes(("mounts-fenix:" + sha1).getBytes(StandardCharsets.UTF_8)),
            Objects.requireNonNullElse(config.getString("url"), ""), hash, Objects.requireNonNullElse(config.getString("aviso"), ""), config.getBoolean("obrigatorio"));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        event.getPlayer().addResourcePack(id, url, sha1, prompt, required);
    }
}

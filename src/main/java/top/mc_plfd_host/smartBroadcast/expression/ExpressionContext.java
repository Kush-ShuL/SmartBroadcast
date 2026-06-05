package top.mc_plfd_host.smartBroadcast.expression;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import top.mc_plfd_host.smartBroadcast.placeholder.PlaceholderService;

import java.util.HashMap;
import java.util.Map;

public final class ExpressionContext {
    private final JavaPlugin plugin;
    private final PlaceholderService placeholderService;
    private final int advertisedPort;

    public ExpressionContext(JavaPlugin plugin, PlaceholderService placeholderService, int advertisedPort) {
        this.plugin = plugin;
        this.placeholderService = placeholderService;
        this.advertisedPort = advertisedPort;
    }

    public Map<String, Object> values() {
        Map<String, Object> values = new HashMap<>();
        values.put("online", Bukkit.getOnlinePlayers().size());
        values.put("max_players", Bukkit.getMaxPlayers());
        values.put("port", advertisedPort);
        values.put("whitelist", Bukkit.hasWhitelist());
        values.put("motd", PlainTextComponentSerializer.plainText().serialize(Bukkit.motd()));
        return values;
    }

    public Object resolve(String name) {
        if (name.startsWith("%") && name.endsWith("%")) {
            String value = placeholderService.apply(name);
            return parseValue(value);
        }
        Object value = values().get(name);
        if (value != null) {
            return value;
        }
        plugin.getLogger().warning("Unknown expression variable: " + name);
        return "";
    }

    private Object parseValue(String value) {
        if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) {
            return Boolean.parseBoolean(value);
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException ignored) {
            return value;
        }
    }
}

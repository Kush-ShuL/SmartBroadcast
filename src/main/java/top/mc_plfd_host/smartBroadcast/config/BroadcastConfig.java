package top.mc_plfd_host.smartBroadcast.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record BroadcastConfig(
        boolean enabled,
        String address,
        int port,
        long intervalMillis,
        int advertisedPort,
        List<BroadcastRule> rules
) {
    public static BroadcastConfig load(JavaPlugin plugin, FileConfiguration config) {
        boolean enabled = config.getBoolean("broadcast.enabled", true);
        String address = config.getString("broadcast.address", "224.0.2.60");
        int port = config.getInt("broadcast.port", 4445);
        long intervalMillis = Math.max(50L, config.getLong("broadcast.interval-millis", 1500L));
        int advertisedPort = config.getInt("broadcast.advertised-port", -1);
        List<BroadcastRule> rules = new ArrayList<>();

        for (ConfigurationSection section : config.getMapList("rules").stream()
                .filter(Objects::nonNull)
                .map(map -> {
                    org.bukkit.configuration.MemoryConfiguration memory = new org.bukkit.configuration.MemoryConfiguration();
                    for (java.util.Map.Entry<?, ?> entry : map.entrySet()) {
                        memory.set(String.valueOf(entry.getKey()), entry.getValue());
                    }
                    return memory;
                })
                .toList()) {
            String name = section.getString("name", "unnamed");
            String expression = section.getString("expression", "false");
            boolean broadcast = section.getBoolean("broadcast", true);
            String motd = section.getString("motd", "<aqua>SmartBroadcast</aqua>");
            rules.add(new BroadcastRule(name, expression, broadcast, motd));
        }

        if (rules.isEmpty()) {
            plugin.getLogger().warning("No broadcast rules configured. Nothing will be broadcast.");
        }
        return new BroadcastConfig(enabled, address, port, intervalMillis, advertisedPort, List.copyOf(rules));
    }
}

package top.mc_plfd_host.smartBroadcast.lan;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import top.mc_plfd_host.smartBroadcast.config.BroadcastConfig;
import top.mc_plfd_host.smartBroadcast.config.BroadcastRule;
import top.mc_plfd_host.smartBroadcast.expression.ExpressionContext;
import top.mc_plfd_host.smartBroadcast.expression.ExpressionEvaluator;
import top.mc_plfd_host.smartBroadcast.placeholder.PlaceholderService;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public final class LanBroadcastService {
    private final JavaPlugin plugin;
    private final BroadcastConfig config;
    private final MiniMessage miniMessage;
    private final PlaceholderService placeholderService;
    private final ExpressionEvaluator expressionEvaluator;
    private volatile boolean running;

    public LanBroadcastService(JavaPlugin plugin, BroadcastConfig config, MiniMessage miniMessage) {
        this.plugin = plugin;
        this.config = config;
        this.miniMessage = miniMessage;
        placeholderService = new PlaceholderService();
        expressionEvaluator = new ExpressionEvaluator(plugin);
    }

    public void start() {
        running = true;
        long periodTicks = Math.max(1L, config.intervalMillis() / 50L);
        Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
            if (!running) {
                task.cancel();
                return;
            }
            broadcastOnce();
        }, 1L, periodTicks);
    }

    public void stop() {
        running = false;
    }

    private void broadcastOnce() {
        try {
            int advertisedPort = config.advertisedPort() > 0 ? config.advertisedPort() : Bukkit.getPort();
            ExpressionContext context = new ExpressionContext(plugin, placeholderService, advertisedPort);
            Optional<BroadcastRule> selectedRule = selectRule(context);
            if (selectedRule.isEmpty() || !selectedRule.get().broadcast()) {
                return;
            }
            String motd = renderMotd(selectedRule.get().motd());
            String payload = "[MOTD]" + motd + "[/MOTD][AD]" + advertisedPort + "[/AD]";
            sendPacket(payload);
        } catch (RuntimeException exception) {
            plugin.getLogger().warning("LAN broadcast failed: " + exception.getMessage());
        }
    }

    private Optional<BroadcastRule> selectRule(ExpressionContext context) {
        for (BroadcastRule rule : config.rules()) {
            if (expressionEvaluator.evaluate(rule.expression(), context)) {
                return Optional.of(rule);
            }
        }
        return Optional.empty();
    }

    private String renderMotd(String configuredMotd) {
        if (configuredMotd.equalsIgnoreCase("{server_motd}")) {
            return LegacyComponentSerializer.legacySection().serialize(Bukkit.motd());
        }
        String withPlaceholders = placeholderService.apply(configuredMotd);
        return LegacyComponentSerializer.legacySection().serialize(miniMessage.deserialize(withPlaceholders));
    }

    private void sendPacket(String payload) {
        Bukkit.getAsyncScheduler().runNow(plugin, task -> {
            try (MulticastSocket socket = new MulticastSocket()) {
                byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
                InetAddress address = InetAddress.getByName(config.address());
                DatagramPacket packet = new DatagramPacket(bytes, bytes.length, address, config.port());
                socket.send(packet);
            } catch (IOException exception) {
                plugin.getLogger().warning("Failed to send LAN discovery packet: " + exception.getMessage());
            }
        });
    }
}

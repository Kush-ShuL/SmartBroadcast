package top.mc_plfd_host.smartBroadcast;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import top.mc_plfd_host.smartBroadcast.config.BroadcastConfig;
import top.mc_plfd_host.smartBroadcast.lan.LanBroadcastService;
import top.mc_plfd_host.smartBroadcast.message.MessageService;

public final class SmartBroadcast extends JavaPlugin {
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private MessageService messageService;
    private LanBroadcastService broadcastService;
    private BroadcastConfig broadcastConfig;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        messageService = new MessageService(this, miniMessage);
        try {
            reloadPlugin();
            getLogger().info("SmartBroadcast enabled.");
        } catch (RuntimeException exception) {
            getLogger().severe("Failed to enable SmartBroadcast: " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (broadcastService != null) {
            broadcastService.stop();
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!command.getName().equalsIgnoreCase("smartbroadcast")) {
            return false;
        }
        if (args.length != 1 || !args[0].equalsIgnoreCase("reload")) {
            return false;
        }
        if (!sender.hasPermission("smartbroadcast.admin")) {
            messageService.send(sender, "messages.no-permission");
            return true;
        }
        try {
            reloadConfig();
            reloadPlugin();
            messageService.send(sender, "messages.reload-success");
        } catch (RuntimeException exception) {
            getLogger().severe("Reload failed: " + exception.getMessage());
            messageService.send(sender, "messages.reload-failure", exception.getMessage());
        }
        return true;
    }

    private void reloadPlugin() {
        FileConfiguration config = getConfig();
        BroadcastConfig loadedConfig = BroadcastConfig.load(this, config);
        if (broadcastService != null) {
            broadcastService.stop();
        }
        broadcastConfig = loadedConfig;
        broadcastService = new LanBroadcastService(this, broadcastConfig, miniMessage);
        if (broadcastConfig.enabled()) {
            broadcastService.start();
        }
    }
}

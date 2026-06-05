package top.mc_plfd_host.smartBroadcast.message;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class MessageService {
    private final JavaPlugin plugin;
    private final MiniMessage miniMessage;

    public MessageService(JavaPlugin plugin, MiniMessage miniMessage) {
        this.plugin = plugin;
        this.miniMessage = miniMessage;
    }

    public void send(CommandSender sender, String path) {
        send(sender, path, "");
    }

    public void send(CommandSender sender, String path, String error) {
        String message = plugin.getConfig().getString(path, "<red>Missing message: " + path + "</red>");
        sender.sendMessage(miniMessage.deserialize(message.replace("<error>", escape(error))));
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("<", "&lt;").replace(">", "&gt;");
    }
}

package top.mc_plfd_host.smartBroadcast.placeholder;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;

public final class PlaceholderService {
    private final boolean placeholderApiEnabled;

    public PlaceholderService() {
        placeholderApiEnabled = Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");
    }

    public String apply(String input) {
        if (!placeholderApiEnabled) {
            return input;
        }
        try {
            return PlaceholderAPI.setPlaceholders(null, input);
        } catch (RuntimeException exception) {
            return input;
        }
    }
}

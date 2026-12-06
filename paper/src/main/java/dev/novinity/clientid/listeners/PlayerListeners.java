package dev.novinity.clientid.listeners;

import dev.novinity.clientid.ClientID;
import dev.novinity.clientid.utils.Settings;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;

public final class PlayerListeners implements Listener {
    private final ClientID plugin;

    public PlayerListeners(ClientID plugin) {
        this.plugin = plugin;
    }

    // The pie chart setting goes to every player whose game can receive it, including bypassed
    // players. Paper only delivers it after the game has announced the channel, which the mod does
    // right after joining, so both moments are covered.
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (player.getListeningPluginChannels().contains(ClientID.CHARTS_CHANNEL)) {
            sendChartsSetting(player);
        }
    }

    @EventHandler
    public void onRegisterChannel(PlayerRegisterChannelEvent event) {
        if (ClientID.CHARTS_CHANNEL.equals(event.getChannel())) {
            sendChartsSetting(event.getPlayer());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.clientData.remove(event.getPlayer().getUniqueId());
    }

    private void sendChartsSetting(Player player) {
        Settings settings = plugin.settings();
        if (settings == null) return;
        player.sendPluginMessage(plugin, ClientID.CHARTS_CHANNEL, new byte[]{(byte) (settings.disablePieChart() ? 1 : 0)});
    }
}

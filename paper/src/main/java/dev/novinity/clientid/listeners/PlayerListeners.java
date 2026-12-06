package dev.novinity.clientid.listeners;

import dev.novinity.clientid.ClientID;
import dev.novinity.clientid.utils.Notifications;
import dev.novinity.clientid.utils.Settings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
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

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // The pie chart setting goes to every player whose game can receive it, including bypassed
        // players. Paper only delivers it after the game has announced the channel, which the mod does
        // right after joining, so both moments are covered.
        if (player.getListeningPluginChannels().contains(ClientID.CHARTS_CHANNEL)) {
            sendChartsSetting(player);
        }

        ClientID.ClientData data = plugin.clientData.get(player.getUniqueId());
        if (data != null && !data.flagged().isEmpty()) {
            Notifications.playerFlagged(plugin, player.getName(), data.flagged());
        }

        // Admins who join later are told about players already online with flagged mods.
        if (player.hasPermission(Notifications.PERMISSION)) {
            long count = plugin.getServer().getOnlinePlayers().stream()
                    .filter(other -> other != player)
                    .map(other -> plugin.clientData.get(other.getUniqueId()))
                    .filter(other -> other != null && !other.flagged().isEmpty())
                    .count();
            if (count > 0) {
                player.sendMessage(Component.text("[ClientID] " + count + (count == 1 ? " player" : " players")
                                + " online with mods that aren't on Modrinth. Click to see them.", NamedTextColor.GOLD)
                        .clickEvent(ClickEvent.runCommand("/clientid flagged")));
            }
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

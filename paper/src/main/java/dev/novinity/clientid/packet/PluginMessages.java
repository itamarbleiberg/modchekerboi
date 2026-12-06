package dev.novinity.clientid.packet;

import dev.novinity.clientid.ClientID;
import dev.novinity.clientid.listeners.JoinCheckListener;
import dev.novinity.clientid.utils.CheckUtils;
import dev.novinity.clientid.utils.GeyserUtils;
import dev.novinity.clientid.utils.KickMessages;
import dev.novinity.clientid.utils.Settings;
import io.papermc.paper.connection.PlayerConfigurationConnection;
import io.papermc.paper.connection.PlayerConnection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class PluginMessages implements PluginMessageListener {
    private final ClientID plugin;
    private final JoinCheckListener joinCheck;

    public PluginMessages(ClientID plugin, JoinCheckListener joinCheck) {
        this.plugin = plugin;
        this.joinCheck = joinCheck;
    }

    /** Reports sent while the player is on the loading screen. */
    @Override
    public void onPluginMessageReceived(@NotNull String channel, @NotNull PlayerConnection connection, byte @NotNull [] message) {
        if (ClientID.CHECK_RESPONSE_CHANNEL.equals(channel) && connection instanceof PlayerConfigurationConnection) {
            joinCheck.receiveReport(connection, message);
        }
    }

    /** Resource pack changes while playing. */
    @Override
    public void onPluginMessageReceived(@NotNull String channel, @NotNull Player player, byte @NotNull [] message) {
        if (!ClientID.PACKS_CHANNEL.equals(channel)) return;
        Settings settings = plugin.settings();
        if (settings == null) return;
        boolean enforce = !CheckUtils.isBypassed(player.getName(), player.getUniqueId(), settings)
                && !GeyserUtils.isBedrockPlayer(player.getUniqueId());

        List<String> packs;
        try {
            packs = ClientReport.decodePackList(message);
        } catch (PayloadReader.MalformedPayloadException e) {
            if (enforce) {
                plugin.getLogger().warning(player.getName() + " sent an invalid resource pack list (" + e.getMessage() + ")");
                player.kick(KickMessages.modifiedJar(plugin.clientInfo(), settings));
            }
            return;
        }
        plugin.clientData.computeIfPresent(player.getUniqueId(), (uuid, data) -> data.withPacks(packs));
        if (!enforce) return;

        boolean log = settings.logModsOnJoin();
        if (log) plugin.getLogger().info(player.getName() + "'s Enabled Packs:");
        List<String> banned = CheckUtils.findBanned(packs, settings, plugin.getLogger(), log);
        if (!banned.isEmpty()) {
            player.kick(KickMessages.bannedContent(List.of(), banned));
        }
    }
}

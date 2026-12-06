package dev.novinity.clientid;

import dev.novinity.clientid.commands.CommandManager;
import dev.novinity.clientid.listeners.JoinCheckListener;
import dev.novinity.clientid.listeners.PlayerListeners;
import dev.novinity.clientid.packet.PluginMessages;
import dev.novinity.clientid.utils.ClientInfo;
import dev.novinity.clientid.utils.ConfigManager;
import dev.novinity.clientid.utils.FlaggedMod;
import dev.novinity.clientid.utils.ModrinthLookup;
import dev.novinity.clientid.utils.Settings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientID extends JavaPlugin {
    public static final String NAMESPACE = "clientid";
    public static final String CHECK_RESPONSE_CHANNEL = NAMESPACE + ":check_response";
    public static final String PACKS_CHANNEL = NAMESPACE + ":packs";
    public static final String CHARTS_CHANNEL = NAMESPACE + ":charts";
    /** Cookie key the ClientID mod treats as "send your report". */
    public static final NamespacedKey CHECK_REQUEST_KEY = new NamespacedKey(NAMESPACE, "check");

    /** What each checked player's game reported, keyed by UUID. Used by the view, flagged, kick and trust commands. */
    public final Map<UUID, ClientData> clientData = new ConcurrentHashMap<>();

    private ClientInfo clientInfo;
    private ModrinthLookup modrinth;
    /** Null while config.yml has an error: then every join is refused instead of running with unknown rules. */
    private volatile Settings settings;

    /** @param flagged mod files not found on Modrinth and not trusted, shown to admins */
    public record ClientData(String version, List<String> mods, List<String> packs, List<FlaggedMod> flagged) {
        public ClientData withPacks(List<String> newPacks) {
            return new ClientData(version, mods, newPacks, flagged);
        }

        public ClientData withFlagged(List<FlaggedMod> newFlagged) {
            return new ClientData(version, mods, packs, newFlagged);
        }
    }

    @Override
    public void onEnable() {
        clientInfo = ClientInfo.load(this);
        modrinth = new ModrinthLookup(getPluginMeta().getVersion());
        try {
            settings = ConfigManager.load(this);
        } catch (Exception e) {
            getLogger().severe("plugins/ClientID/config.yml has an error: " + e.getMessage());
            getLogger().severe("Every player will be refused until it is fixed and /clientid reload is run.");
        }

        JoinCheckListener joinCheck = new JoinCheckListener(this);
        getServer().getPluginManager().registerEvents(joinCheck, this);
        getServer().getPluginManager().registerEvents(new PlayerListeners(this), this);

        PluginMessages messages = new PluginMessages(this, joinCheck);
        getServer().getMessenger().registerIncomingPluginChannel(this, CHECK_RESPONSE_CHANNEL, messages);
        getServer().getMessenger().registerIncomingPluginChannel(this, PACKS_CHANNEL, messages);
        getServer().getMessenger().registerOutgoingPluginChannel(this, CHARTS_CHANNEL);

        CommandManager commands = new CommandManager(this);
        PluginCommand command = getCommand("clientid");
        if (command != null) {
            command.setExecutor(commands);
            command.setTabCompleter(commands);
        }

        // Players who are already online (after a plugin reload) were never checked.
        for (Player player : getServer().getOnlinePlayers()) {
            player.kick(Component.text("Server reload, please rejoin.", NamedTextColor.RED));
        }

        getLogger().info("Players must have exactly ClientID " + clientInfo.version() + " (" + clientInfo.fileName() + ")");
        getLogger().info("ClientID JAR SHA-256: " + clientInfo.sha256());
    }

    @Override
    public void onDisable() {
        getServer().getMessenger().unregisterIncomingPluginChannel(this);
        getServer().getMessenger().unregisterOutgoingPluginChannel(this);
    }

    public ClientInfo clientInfo() {
        return clientInfo;
    }

    public ModrinthLookup modrinth() {
        return modrinth;
    }

    public Settings settings() {
        return settings;
    }

    public void setSettings(Settings settings) {
        this.settings = settings;
    }
}

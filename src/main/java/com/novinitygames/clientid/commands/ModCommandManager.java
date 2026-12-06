package com.novinitygames.clientid.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.novinitygames.clientid.ClientID;
import com.novinitygames.clientid.config.ConfigManager;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.List;
import java.util.function.Function;

public class ModCommandManager {
    public void Init() {
        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("clientid").executes(context -> {
                context.getSource().sendMessage(Text.literal("[ClientID] Version " + ClientID.VERSION).withColor(0x55FF55));
                if (ClientID.JAR_SHA256 != null) {
                    context.getSource().sendMessage(Text.literal("[ClientID] JAR SHA-256 " + ClientID.JAR_SHA256).withColor(0x55FF55));
                }
                return 1;
            })
                    .then(CommandManager.literal("reload").executes(ModCommandManager::ReloadSubCommand).requires(CommandManager.requirePermissionLevel(CommandManager.OWNERS_CHECK)))
                    .then(CommandManager.literal("viewmods")
                            .then(CommandManager.argument("player", StringArgumentType.string()).executes(ModCommandManager::ViewModsSubCommand))
                        .requires(CommandManager.requirePermissionLevel(CommandManager.OWNERS_CHECK)))
                    .then(CommandManager.literal("viewpacks")
                            .then(CommandManager.argument("player", StringArgumentType.string()).executes(ModCommandManager::ViewPacksSubCommand))
                            .requires(CommandManager.requirePermissionLevel(CommandManager.OWNERS_CHECK))));
                });
    }

    private static int ReloadSubCommand(CommandContext<ServerCommandSource> ctx) {
        if (!ConfigManager.reload()) {
            ctx.getSource().sendMessage(Text.literal("[ClientID] config/clientid.json has an error (see the server log). The previous config is still active.").withColor(0xFF5555));
            return 0;
        }
        for (ServerPlayerEntity player : ctx.getSource().getServer().getPlayerManager().getPlayerList()) {
            player.networkHandler.disconnect(Text.literal("Config reloaded. Please rejoin.").withColor(0xFF5555));
        }
        ClientID.LOGGER.info("Reloaded config!");

        return 1;
    }

    private static int ViewModsSubCommand(CommandContext<ServerCommandSource> ctx) {
        return viewList(ctx, "mod list", ClientID.ClientData::mods);
    }

    private static int ViewPacksSubCommand(CommandContext<ServerCommandSource> ctx) {
        return viewList(ctx, "pack list", ClientID.ClientData::packs);
    }

    private static int viewList(CommandContext<ServerCommandSource> ctx, String label, Function<ClientID.ClientData, List<String>> getter) {
        String plrName = StringArgumentType.getString(ctx, "player");
        ServerPlayerEntity target = ctx.getSource().getServer().getPlayerManager().getPlayer(plrName);

        if (target == null) {
            ctx.getSource().sendMessage(Text.literal("Player not found.").withColor(0xFF5555));
            return 0;
        }

        // Missing for players who joined without ClientID (bypassed, or requireMod is false).
        ClientID.ClientData data = ClientID.clientData.get(target.getUuid());
        if (data == null) {
            ctx.getSource().sendMessage(Text.literal(target.getName().getString() + " did not send a " + label + " (they joined without ClientID).").withColor(0xFF5555));
            return 0;
        }

        ctx.getSource().sendMessage(Text.literal(target.getName().getString() + "'s " + label + ":").withColor(0xFFAA00));
        ctx.getSource().sendMessage(Text.literal(String.join(", ", getter.apply(data))).withColor(0x55FF55));

        return 1;
    }
}

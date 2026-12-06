package com.novinitygames.clientid.client.util;

import com.novinitygames.clientid.client.records.CheckResponseC2SPayload;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourcePackProfile;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Collection;

public class ListerUtil {
    public static ArrayList<String> getMods() {
        Collection<ModContainer> mods = FabricLoader.getInstance().getAllMods();
        ArrayList<String> list = new ArrayList<>();
        mods.forEach(mod -> {
            ModMetadata meta = mod.getMetadata();
            String id = meta.getId();
            list.add(id);
        });
        return list;
    }

    public static ArrayList<String> getEnabledPacks() {
        ArrayList<String> list = new ArrayList<>();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return list;

        ResourcePackManager rpm = client.getResourcePackManager();
        Collection<ResourcePackProfile> enabled = rpm.getEnabledProfiles();

        for (ResourcePackProfile profile : enabled) {
            Text display = profile.getDisplayName();
            // getString() instead of getLiteralString(): packs with translated names (built-in and
            // mod-provided packs) returned null before and were left out of the list.
            String name = display == null ? profile.getId() : display.getString();
            if (name.length() > CheckResponseC2SPayload.MAX_NAME_LENGTH) {
                name = name.substring(0, CheckResponseC2SPayload.MAX_NAME_LENGTH);
            }
            list.add(name);
        }

        return list;
    }
}

package com.novinitygames.clientid.config;

import java.util.ArrayList;

public class ModConfig {
    /** Kick players who don't have ClientID installed. */
    public boolean requireMod = true;
    /** Also require the player's ClientID JAR to be byte-for-byte the same file as the server's. */
    public boolean requireIdenticalJar = true;
    /** Optional link shown in kick messages that tell players to download ClientID. */
    public String downloadLink = "";
    public ArrayList<String> keywordBans = new ArrayList<>() {{
        add("xray");
        add("x-ray");
        add("freecam");
    }};
    public ArrayList<String> blacklist = new ArrayList<>() {{
        add("wurst");
    }};
    public ArrayList<String> whitelist = new ArrayList<>() {{
        add("legacy-freecam");
    }};
    /** Player names or UUIDs that skip every check. Empty by default: the old defaults were real accounts. */
    public ArrayList<String> playerBypass = new ArrayList<>();
    public boolean reversePlayerBypass = false;
    public boolean disablePieChart = false;
    public boolean logModsOnJoin = true;

    /** Replaces values that were written as null in the JSON file with empty ones. */
    void fillMissing() {
        if (downloadLink == null) downloadLink = "";
        if (keywordBans == null) keywordBans = new ArrayList<>();
        if (blacklist == null) blacklist = new ArrayList<>();
        if (whitelist == null) whitelist = new ArrayList<>();
        if (playerBypass == null) playerBypass = new ArrayList<>();
    }
}

package com.zvortxic.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ZVortxicConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("zvortxic-client.json");

    public boolean classicMode = false;
    public boolean showParticles = true;
    public boolean showPlayerSkin = true;
    public boolean showWingsAndHalo = true;
    public boolean interactiveDrag = true;
    public boolean galaxySky = true;
    public boolean auroraBorealis = true;
    public boolean relaxingSnow = true;
    public int accentIndex = 0;
    public String customName = "";

    public static final int[] ACCENT_COLORS = {
            0xFFA78BFA, // Lavender Purple (default, matches screenshot)
            0xFF9333EA, // Deep Violet
            0xFFEC4899, // Neon Pink
            0xFF38BDF8, // Sky Cyan
            0xFF60A5FA  // Electric Blue
    };

    public static final String[] ACCENT_NAMES = {
            "Lavender",
            "Violet",
            "Pink",
            "Cyan",
            "Blue"
    };

    public int getAccentColor() {
        int idx = Math.floorMod(accentIndex, ACCENT_COLORS.length);
        return ACCENT_COLORS[idx];
    }

    public String getAccentName() {
        int idx = Math.floorMod(accentIndex, ACCENT_NAMES.length);
        return ACCENT_NAMES[idx];
    }

    public void cycleAccent() {
        accentIndex = (accentIndex + 1) % ACCENT_COLORS.length;
    }

    public static ZVortxicConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                ZVortxicConfig cfg = GSON.fromJson(json, ZVortxicConfig.class);
                if (cfg != null) {
                    return cfg;
                }
            } catch (Exception ignored) {
            }
        }
        ZVortxicConfig cfg = new ZVortxicConfig();
        cfg.save();
        return cfg;
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(this));
        } catch (IOException ignored) {
        }
    }
}

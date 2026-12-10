package com.example;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class FindCommandConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("findcommand.json");
    private static FindCommandConfig instance;

    public static final List<ChatFormatting> ALLOWED_COLORS = List.of(
        ChatFormatting.AQUA,
        ChatFormatting.GREEN,
        ChatFormatting.YELLOW,
        ChatFormatting.GOLD,
        ChatFormatting.WHITE,
        ChatFormatting.GRAY,
        ChatFormatting.RED,
        ChatFormatting.LIGHT_PURPLE,
        ChatFormatting.BLUE,
        ChatFormatting.DARK_AQUA,
        ChatFormatting.DARK_GREEN
    );

    public static final List<Integer> MAX_BLOCK_PRESETS = List.of(
        1_000_000,
        10_000_000,
        50_000_000,
        250_000_000,
        0
    );

    public int prefixChars = 5;
    public int suffixChars = 5;
    public String headerColor = "AQUA";
    public String coordColor = "GREEN";
    public String matchColor = "YELLOW";
    public String snippetColor = "WHITE";
    public boolean caseSensitive = false;
    public int maxBlocks = 50_000_000;

    public static FindCommandConfig get() {
        if (instance == null) {
            load();
        }
        return instance;
    }

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                FindCommandConfig loaded = GSON.fromJson(json, FindCommandConfig.class);
                if (loaded != null) {
                    instance = loaded;
                    return;
                }
            } catch (Exception ignored) {
            }
        }
        instance = new FindCommandConfig();
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(get()));
        } catch (IOException ignored) {
        }
    }

    public void resetToDefaults() {
        this.prefixChars = 5;
        this.suffixChars = 5;
        this.headerColor = "AQUA";
        this.coordColor = "GREEN";
        this.matchColor = "YELLOW";
        this.snippetColor = "WHITE";
        this.caseSensitive = false;
        this.maxBlocks = 50_000_000;
        save();
    }

    public ChatFormatting getHeaderFormatting() {
        return parseColor(headerColor, ChatFormatting.AQUA);
    }

    public ChatFormatting getCoordFormatting() {
        return parseColor(coordColor, ChatFormatting.GREEN);
    }

    public ChatFormatting getMatchFormatting() {
        return parseColor(matchColor, ChatFormatting.YELLOW);
    }

    public ChatFormatting getSnippetFormatting() {
        return parseColor(snippetColor, ChatFormatting.WHITE);
    }

    private static ChatFormatting parseColor(String name, ChatFormatting fallback) {
        if (name == null) return fallback;
        for (ChatFormatting fmt : ALLOWED_COLORS) {
            if (fmt.name().equalsIgnoreCase(name)) {
                return fmt;
            }
        }
        return fallback;
    }
}

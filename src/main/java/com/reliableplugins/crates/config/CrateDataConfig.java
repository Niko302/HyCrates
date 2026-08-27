package com.reliableplugins.crates.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.reliableplugins.crates.model.Crate;
import com.reliableplugins.crates.util.BlockPosition;
import com.reliableplugins.crates.util.BlockPositionAdapter;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

// crates.json
public class CrateDataConfig {

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .registerTypeAdapter(BlockPosition.class, new BlockPositionAdapter()) // Register custom adapter
            .create();

    private Map<String, Crate> crates = new HashMap<>();

    public Map<String, Crate> getCrates() {
        if (crates == null) crates = new HashMap<>();
        return crates;
    }

    public void setCrates(Map<String, Crate> crates) {
        this.crates = crates;
    }

    public static CrateDataConfig loadOrCreate(Path path) {
        try {
            if (Files.exists(path)) {
                String json = Files.readString(path);
                Type type = new TypeToken<CrateDataConfig>() {}.getType();

                CrateDataConfig config = GSON.fromJson(json, type);
                if (config == null) config = new CrateDataConfig();

                config.postLoadFixup();
                return config;
            } else {
                CrateDataConfig config = new CrateDataConfig();
                save(path, config);
                return config;
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to load or create CrateDataConfig", e);
        }
    }

    public void postLoadFixup() {
        if (crates == null) {
            crates = new HashMap<>();
            return;
        }

        for (Crate crate : crates.values()) {
            if (crate == null) continue;

            crate.getItems();
            crate.getPositions();
            crate.ensureDefaultItems();

            // New: ensure particle settings exists + defaults to disabled/NONE
            crate.getParticleSettings();
        }
    }

    public static void save(Path configPath, CrateDataConfig config) {
        try {
            Files.createDirectories(configPath.getParent());
            Files.writeString(configPath, GSON.toJson(config));
        } catch (IOException e) {
            throw new RuntimeException("Failed to save CrateDataConfig", e);
        }
    }
}

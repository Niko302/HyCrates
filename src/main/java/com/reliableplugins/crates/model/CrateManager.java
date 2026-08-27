package com.reliableplugins.crates.model;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.reliableplugins.crates.ReliableCratesPlugin;
import com.reliableplugins.crates.config.CrateDataConfig;
import com.reliableplugins.crates.system.CrateInteractSystem;
import com.reliableplugins.crates.system.CrateParticleSystem;
import com.reliableplugins.crates.system.CratePreviewSystem;
import com.reliableplugins.crates.util.BlockPosition;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CrateManager {

    private final Map<BlockPosition, Crate> crateLocation = new ConcurrentHashMap<>();
    private final Map<String, Crate> crateMap = new ConcurrentHashMap<>();
    private Map<UUID, Map<String, Integer>> keyCache = new ConcurrentHashMap<>();

    private ComponentType<EntityStore, PlayerKeyData> playerKeyDataComponent;

    private final ReliableCratesPlugin plugin;

    private final Path crateConfigPath;
    private CrateDataConfig crateConfig;

    public CrateManager(ReliableCratesPlugin plugin) {
        this.plugin = plugin;

        this.playerKeyDataComponent = plugin.getEntityStoreRegistry().registerComponent(
                PlayerKeyData.class,
                "PlayerKeyDataComponent",
                PlayerKeyData.CODEC
        );

        plugin.getEntityStoreRegistry().registerSystem(new CrateInteractSystem(this, plugin));
        plugin.getEntityStoreRegistry().registerSystem(new CratePreviewSystem(this, plugin));
        plugin.getEntityStoreRegistry().registerSystem(new CrateParticleSystem(this));

        this.crateConfigPath = plugin.getDataDirectory().resolve("crates.json");

        reloadCrates();
    }

    public void reloadCrates() {
        this.crateConfig = CrateDataConfig.loadOrCreate(crateConfigPath);

        crateMap.clear();
        crateLocation.clear();

        for (Map.Entry<String, Crate> entry : crateConfig.getCrates().entrySet()) {
            String key = entry.getKey();
            Crate crate = entry.getValue();

            if (crate == null) continue;

            crate.ensureDefaultItems();

            crateMap.put(key, crate);

            for (BlockPosition pos : crate.getPositions()) {
                crateLocation.put(pos, crate);
            }
        }
    }

    public void saveCrates() {
        if (crateConfig == null) {
            crateConfig = new CrateDataConfig();
        }

        crateConfig.setCrates(new ConcurrentHashMap<>(crateMap));
        CrateDataConfig.save(crateConfigPath, crateConfig);
    }

    public Optional<Crate> getCrateByName(String name) {
        if (name == null) return Optional.empty();
        return Optional.ofNullable(crateMap.get(name));
    }

    public void setCrate(Crate crate, BlockPosition blockPosition) {
        crateLocation.put(blockPosition, crate);
        crate.addPosition(blockPosition); // Add position to the crate
        saveCrates(); // Save changes
    }

    public Optional<Crate> getCrateByLocation(BlockPosition blockPosition) {
        return Optional.ofNullable(crateLocation.get(blockPosition));
    }

    public void removeCrate(String name) {
        Crate crate = crateMap.remove(name);
        if (crate != null) {
            crateLocation.values().removeIf(c -> c.equals(crate));
            saveCrates();
        }
    }

    public void removeCrateByLocation(BlockPosition blockPosition) {
        Crate crate = crateLocation.remove(blockPosition);
        if (crate != null) {
            crate.removePosition(blockPosition);
            saveCrates();
        }
    }

    public void addCrate(Crate crate) {
        crate.ensureDefaultItems();
        crateMap.put(crate.getName(), crate);

        for (BlockPosition pos : crate.getPositions()) {
            crateLocation.put(pos, crate);
        }

        saveCrates(); // Save changes
    }

    public void updateKeyCount(UUID playerId, String crateName, int count) {
        keyCache.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>())
                .put(crateName, count);
    }

    public int getKeyCount(UUID playerId, String crateName) {
        return keyCache
                .computeIfAbsent(playerId, k -> new ConcurrentHashMap<>())
                .getOrDefault(crateName, 0);
    }

    public Map<String, Crate> getCrates() {
        return crateMap;
    }

    public ComponentType<EntityStore, PlayerKeyData> getPlayerKeyDataComponent() {
        return playerKeyDataComponent;
    }
}

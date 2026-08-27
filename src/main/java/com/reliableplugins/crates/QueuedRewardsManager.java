package com.reliableplugins.crates;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.reliableplugins.crates.model.PlayerKeyData;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class QueuedRewardsManager {

    private final Path filePath;
    private final Map<String, Map<String, Integer>> queuedRewards = new ConcurrentHashMap<>();

    private final ReliableCratesPlugin plugin;

    public QueuedRewardsManager(ReliableCratesPlugin plugin) {
        this.filePath = plugin.getDataDirectory().resolve("queued_keys.json");
        this.plugin = plugin;
        this.plugin.getEventRegistry().registerGlobal(PlayerReadyEvent.class, this::onPlayerReady);
        HytaleServer.SCHEDULED_EXECUTOR.scheduleAtFixedRate(this::save, 15, 15, TimeUnit.MINUTES);
    }

    private void onPlayerReady(PlayerReadyEvent event) {
        Player player = event.getPlayer();

        giveQueuedRewards(player);

        Ref<EntityStore> ref = event.getPlayerRef();
        Store<EntityStore> store = ref.getStore();

        UUIDComponent uuidComp = store.getComponent(ref, UUIDComponent.getComponentType());

        plugin.getCrateManager().getCrates().values().forEach(crate -> {
            store.getExternalData().getWorld().execute(() -> {
                try {
                    PlayerKeyData keyData = store.ensureAndGetComponent(
                            ref,
                            plugin.getCrateManager().getPlayerKeyDataComponent()
                    );

                    int keys = keyData.getKeys(crate.getName());
                    if (uuidComp != null) {
                        plugin.getCrateManager().updateKeyCount(uuidComp.getUuid(), crate.getName(), keys);
                    }
                } catch (Throwable t) {

                }
            });
        });


    }

    public void addReward(String playerName, String crateName, int amount) {
        queuedRewards
                .computeIfAbsent(playerName.toLowerCase(), k -> new ConcurrentHashMap<>())
                .merge(crateName, amount, Integer::sum);
    }


    public void giveQueuedRewards(Player player) {
        String playerName = player.getPlayerRef().getUsername().toLowerCase();

        Map<String, Integer> rewards = queuedRewards.remove(playerName);
        if (rewards == null || rewards.isEmpty()) {
            return;
        }

        assert player.getWorld() != null;
        player.getWorld().execute(() -> {
            try {
                Ref<EntityStore> ref = player.getReference();
                assert ref != null;
                Store<EntityStore> store = ref.getStore();

                var keyData = store.ensureAndGetComponent(
                        ref,
                        plugin.getCrateManager().getPlayerKeyDataComponent()
                );

                for (Map.Entry<String, Integer> entry : rewards.entrySet()) {
                    var crateOpt = plugin.getCrateManager().getCrateByName(entry.getKey());
                    if (crateOpt.isPresent()) {
                        keyData.addKeys(entry.getKey(), entry.getValue());

                        UUIDComponent uuidComp = store.getComponent(ref, UUIDComponent.getComponentType());

                        if (uuidComp != null) {
                            plugin.getCrateManager().updateKeyCount(
                                    uuidComp.getUuid(),
                                    entry.getKey(),
                                    keyData.getKeys(entry.getKey())
                            );
                        }
                    }
                }
            } catch (Throwable t) {
                t.printStackTrace(); // or plugin logger
            }
        });
    }


    public void save() {
        Map<String, Map<String, Integer>> snapshot = new HashMap<>();

        for (var entry : queuedRewards.entrySet()) {
            snapshot.put(entry.getKey(), new HashMap<>(entry.getValue()));
        }

        try (Writer writer = new FileWriter(filePath.toFile())) {
            new Gson().toJson(snapshot, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    public void load() {
        if (!filePath.toFile().exists()) return;

        try (Reader reader = new FileReader(filePath.toFile())) {
            Type type = new TypeToken<Map<String, Map<String, Integer>>>() {}.getType();
            Map<String, Map<String, Integer>> loaded = new Gson().fromJson(reader, type);

            if (loaded != null) {
                for (var entry : loaded.entrySet()) {
                    queuedRewards.put(
                            entry.getKey().toLowerCase(),
                            new ConcurrentHashMap<>(entry.getValue())
                    );
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

}

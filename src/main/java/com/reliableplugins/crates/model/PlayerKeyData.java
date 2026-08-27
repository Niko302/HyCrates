package com.reliableplugins.crates.model;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.map.MapCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.reliableplugins.crates.ReliableCratesPlugin;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

public class PlayerKeyData implements Component<EntityStore> {

    // crateName -> keyCount
    private Map<String, Integer> crateKeys;


    public static final BuilderCodec<PlayerKeyData> CODEC =
            BuilderCodec.builder(PlayerKeyData.class, PlayerKeyData::new)
                    .addField(new KeyedCodec<>("CrateKeys",
                                    new MapCodec<>(Codec.INTEGER, HashMap::new, false)),
                            (data, value) -> data.crateKeys = value,   // setter
                            data -> data.crateKeys)                    // getter
                    .build();

    // constructor (default)
    public PlayerKeyData() {
        this.crateKeys = new HashMap<>();
    }

    // copy constructor (clone support)
    public PlayerKeyData(PlayerKeyData clone) {
        this.crateKeys = new HashMap<>(clone.crateKeys);
    }

    public Map<String, Integer> getCrateKeys() {
        return crateKeys;
    }

    public int getKeys(String crateName) {
        return crateKeys.getOrDefault(crateName, 0);
    }

    public void setKeys(String crateName, int keyCount) {
        crateKeys.put(crateName, Math.max(0, keyCount));
    }

    public void addKeys(String crateName, int amount) {
        setKeys(crateName, getKeys(crateName) + amount);
    }

    public boolean takeKeys(String crateName, int amount) {
        int current = getKeys(crateName);
        if (current < amount) return false;

        setKeys(crateName, current - amount);
        return true;
    }

    public Map<String, Integer> getAllKeys() {
        return crateKeys;
    }

    @Nullable
    @Override
    public Component<EntityStore> clone() {
        return new PlayerKeyData(this);
    }

}

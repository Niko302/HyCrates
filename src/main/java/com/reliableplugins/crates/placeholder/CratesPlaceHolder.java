package com.reliableplugins.crates.placeholder;

import at.helpch.placeholderapi.expansion.PlaceholderExpansion;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.reliableplugins.crates.ReliableCratesPlugin;

import java.util.List;

public class CratesPlaceHolder extends PlaceholderExpansion {

    private final ReliableCratesPlugin plugin;

    public CratesPlaceHolder(ReliableCratesPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "reliablecrates";
    }

    @Override
    public String getAuthor() {
        return "Rages";
    }

    @Override
    public String getVersion() {
        return plugin.getManifest().getVersion().getBuild();
    }

    @Override
    public String onPlaceholderRequest(PlayerRef playerRef, String s) {

        if (playerRef == null || s == null || s.isEmpty()) {
            return "";
        }

        // Expected format: keycount_<crateName>
        String[] data = s.split("_", 2);
        if (data.length != 2) {
            return "";
        }

        if (!data[0].equalsIgnoreCase("keycount")) {
            return "";
        }

        String crateName = data[1];

        var crateOpt = plugin.getCrateManager().getCrateByName(crateName);
        if (crateOpt.isEmpty()) {
            return "0";
        }

        var crate = crateOpt.get();

        Ref<EntityStore> ref = playerRef.getReference();
        if (ref == null) {
            return "0";
        }

        return String.valueOf(plugin.getCrateManager().getKeyCount(playerRef.getUuid(), crate.getName()));
    }

    @Override
    public List<String> getPlaceholders() {
        return plugin.getCrateManager()
                .getCrates()
                .values()
                .stream()
                .map(crate -> "%reliablecrates_keycount_" + crate.getName() + "%")
                .toList();
    }

}

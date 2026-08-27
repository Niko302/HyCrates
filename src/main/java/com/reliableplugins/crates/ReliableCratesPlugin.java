package com.reliableplugins.crates;

import com.hypixel.hytale.assetstore.event.LoadedAssetsEvent;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.common.plugin.PluginIdentifier;
import com.hypixel.hytale.common.semver.SemverRange;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.reliableplugins.crates.command.CrateCommand;
import com.reliableplugins.crates.config.CrateConfig;
import com.reliableplugins.crates.model.CrateManager;
import com.reliableplugins.crates.placeholder.CratesPlaceHolder;

import javax.annotation.Nonnull;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

public class ReliableCratesPlugin extends JavaPlugin {

    public static Map<String, Item> ITEMS = new HashMap<>();

    private CrateManager crateManager;
    private CrateConfig crateConfig;
    private QueuedRewardsManager queuedRewardsManager;

    private static ReliableCratesPlugin instance;


    public ReliableCratesPlugin(@Nonnull JavaPluginInit init) {
        super(init);
        instance = this;
    }

    @Override
    protected void setup() {

        reloadConfig();

        this.crateManager = new CrateManager(this);
        this.queuedRewardsManager = new QueuedRewardsManager(this);
        this.queuedRewardsManager.load();

        getEventRegistry().register(LoadedAssetsEvent.class, Item.class, ReliableCratesPlugin::onItemAssetLoad);

        getCommandRegistry().registerCommand(new CrateCommand(this));
    }


    @Override
    protected void start() {
        if (HytaleServer.get().getPluginManager().hasPlugin(PluginIdentifier.fromString("HelpChat:PlaceholderAPI"), SemverRange.WILDCARD)) {
            new CratesPlaceHolder(this).register();
        } else {
            getLogger().at(Level.WARNING).log("Could not find PlaceholderAPI, placeholders will not work!");
        }

    }

    public CrateManager getCrateManager() {
        return crateManager;
    }

    public CrateConfig getCrateConfig() {
        return crateConfig;
    }

    public QueuedRewardsManager getQueuedRewardsManager() {
        return queuedRewardsManager;
    }

    private static void onItemAssetLoad(LoadedAssetsEvent<String, Item, DefaultAssetMap<String, Item>> event) {
        ITEMS = event.getAssetMap().getAssetMap();
    }

    @Override
    protected void shutdown() {
        super.shutdown();

        if (crateManager != null) {
            crateManager.saveCrates();
        }
        if (queuedRewardsManager != null) {
            queuedRewardsManager.save();
        }
    }

    public void reloadConfig() {
        Path configPath = getDataDirectory().resolve("config.json");
        this.crateConfig = CrateConfig.loadOrCreate(configPath);
    }

    public static ReliableCratesPlugin get() {
        return instance;
    }

}

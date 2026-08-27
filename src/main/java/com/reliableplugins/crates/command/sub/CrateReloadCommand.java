package com.reliableplugins.crates.command.sub;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.reliableplugins.crates.ReliableCratesPlugin;
import com.reliableplugins.crates.ui.CrateEditUI;
import com.reliableplugins.crates.util.TinyMsg;

import javax.annotation.Nonnull;

public class CrateReloadCommand extends AbstractPlayerCommand {

    private ReliableCratesPlugin plugin;

    public CrateReloadCommand(ReliableCratesPlugin plugin) {
        super("reload", "Reloads the crate configuration");
        this.plugin = plugin;
    }

    @Override
    protected void execute(@Nonnull CommandContext commandContext, @Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
        Player player = store.getComponent(ref, Player.getComponentType());
        plugin.getCrateManager().reloadCrates();
        plugin.reloadConfig();
        commandContext.sendMessage(TinyMsg.parse("<green>Crate configuration reloaded successfully.</green>"));
    }

}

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

import javax.annotation.Nonnull;

public class CrateEditCommand extends AbstractPlayerCommand {

    private final RequiredArg<String> crateNameArg;
    private ReliableCratesPlugin plugin;

    public CrateEditCommand(ReliableCratesPlugin plugin) {
        super("edit", "Edit an existing crate");
        this.crateNameArg = withRequiredArg("crate", "The name of the crate", ArgTypes.STRING);
        this.plugin = plugin;
    }

    @Override
    protected void execute(@Nonnull CommandContext commandContext, @Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
        Player player = store.getComponent(ref, Player.getComponentType());

        String crateName = crateNameArg.get(commandContext);
        if (crateName == null || crateName.isEmpty()) {
            commandContext.sendMessage(Message.raw("You must specify a name for the crate."));
            return;
        }

        plugin.getCrateManager().getCrateByName(crateName).ifPresent(crate -> {
            commandContext.sendMessage(Message.raw("Opening Crate Edit Menu..."));
            player.getPageManager().openCustomPage(
                    ref, store,
                    new CrateEditUI(playerRef, player, crate, plugin)
            );
        });

    }
}

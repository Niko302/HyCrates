package com.reliableplugins.crates.command.sub;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.NotificationUtil;
import com.hypixel.hytale.server.core.util.TargetUtil;
import com.reliableplugins.crates.util.BlockPosition;
import com.reliableplugins.crates.model.Crate;
import com.reliableplugins.crates.ReliableCratesPlugin;
import org.joml.Vector3i;

import javax.annotation.Nonnull;
import java.util.Optional;

public class CrateRemoveCommand extends AbstractPlayerCommand {

    private final ReliableCratesPlugin plugin;

    public CrateRemoveCommand(ReliableCratesPlugin plugin) {
        super("remove", "Remove a crate from the specified location");
        this.plugin = plugin;
    }

    @Override
    protected void execute(@Nonnull CommandContext commandContext, @Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
        Player player = store.getComponent(ref, Player.getComponentType());
        Vector3i hitBlockPos = TargetUtil.getTargetBlock(playerRef.getReference(), 5, store);

        if (hitBlockPos == null) {
            commandContext.sendMessage(Message.raw("You must be looking at a block to remove a crate."));
            return;
        }

        BlockPosition blockPos = BlockPosition.of(hitBlockPos, world.getName());
        Optional<Crate> crate = plugin.getCrateManager().getCrateByLocation(blockPos);

        if (crate.isEmpty()) {
            commandContext.sendMessage(Message.raw("No crate found at this location."));
            return;
        }

        plugin.getCrateManager().removeCrateByLocation(blockPos);
        commandContext.sendMessage(Message.raw("Crate at position " + blockPos + " has been removed."));
    }
}

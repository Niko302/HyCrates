package com.reliableplugins.crates.command.sub;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.TargetUtil;
import com.reliableplugins.crates.ReliableCratesPlugin;
import com.reliableplugins.crates.model.Crate;
import com.reliableplugins.crates.util.BlockPosition;
import org.joml.Vector3i;

import javax.annotation.Nonnull;
import java.util.Optional;

public class CrateSetCommand extends AbstractPlayerCommand {

    private final RequiredArg<String> crateNameArg;
    private final ReliableCratesPlugin plugin;

    public CrateSetCommand(ReliableCratesPlugin plugin) {
        super("set", "Set block to crate type");
        this.plugin = plugin;
        this.crateNameArg = withRequiredArg("crate", "The name of the crate", ArgTypes.STRING);
    }

    @Override
    protected void execute(@Nonnull CommandContext commandContext, @Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
        String crateName = crateNameArg.get(commandContext);
        if (crateName == null) {
            commandContext.sendMessage(Message.raw("You must specify the name of the crate."));
            return;
        }

        Optional<Crate> crate = plugin.getCrateManager().getCrateByName(crateName);
        if (crate.isEmpty()) {
            commandContext.sendMessage(Message.raw("No crate found with the name '" + crateName + "'."));
            return;
        }

        Player player = store.getComponent(ref, Player.getComponentType());
        Vector3i hitBlockPos = TargetUtil.getTargetBlock(playerRef.getReference(), 5, store);
        if (hitBlockPos != null) {
            BlockPosition blockPos = BlockPosition.of(hitBlockPos, world.getName());
            plugin.getCrateManager().setCrate(crate.get(), blockPos);
            commandContext.sendMessage(Message.raw("Set crate '" + crateName + "' at position " + blockPos));
        } else {
            commandContext.sendMessage(Message.raw("You must be looking at a block to set a crate."));
        }
    }

}

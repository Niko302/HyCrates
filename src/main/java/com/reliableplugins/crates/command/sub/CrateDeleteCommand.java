package com.reliableplugins.crates.command.sub;

import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.reliableplugins.crates.model.Crate;
import com.reliableplugins.crates.ReliableCratesPlugin;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class CrateDeleteCommand extends AbstractCommand {

    private final ReliableCratesPlugin plugin;
    private final RequiredArg<String> crateNameArg;

    public CrateDeleteCommand(ReliableCratesPlugin plugin) {
        super("delete", "Delete an existing crate", true);
        this.plugin = plugin;
        this.crateNameArg = withRequiredArg("crate", "The name of the crate", ArgTypes.STRING);
    }

    @Nullable
    @Override
    protected CompletableFuture<Void> execute(@Nonnull CommandContext commandContext) {
        String crateName = crateNameArg.get(commandContext);
        if (crateName == null || crateName.isEmpty()) {
            commandContext.sendMessage(Message.raw("You must specify the name of the crate to delete."));
            return CompletableFuture.completedFuture(null);
        }

        Optional<Crate> crate = plugin.getCrateManager().getCrateByName(crateName);
        if (crate.isEmpty()) {
            commandContext.sendMessage(Message.raw("No crate found with the name '" + crateName + "'."));
            return CompletableFuture.completedFuture(null);
        }

        plugin.getCrateManager().removeCrate(crateName);
        commandContext.sendMessage(Message.raw("Crate '" + crateName + "' has been deleted."));
        return CompletableFuture.completedFuture(null);
    }
}

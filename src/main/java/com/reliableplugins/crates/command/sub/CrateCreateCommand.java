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
import java.util.concurrent.CompletableFuture;

public class CrateCreateCommand extends AbstractCommand {

    private final ReliableCratesPlugin plugin;
    private final RequiredArg<String> crateNameArg;

    public CrateCreateCommand(ReliableCratesPlugin plugin) {
        super("create", "Create a new crate");
        this.plugin = plugin;
        this.crateNameArg = withRequiredArg("crate", "The name of the crate", ArgTypes.STRING);
    }

    @Nullable
    @Override
    protected CompletableFuture<Void> execute(@Nonnull CommandContext commandContext) {
        String crateName = crateNameArg.get(commandContext);
        if (crateName == null || crateName.isEmpty()) {
            commandContext.sendMessage(Message.raw("You must specify a name for the crate."));
            return CompletableFuture.completedFuture(null);
        }

        if (plugin.getCrateManager().getCrateByName(crateName).isPresent()) {
            commandContext.sendMessage(Message.raw("A crate with this name already exists."));
            return CompletableFuture.completedFuture(null);
        }

        Crate newCrate = new Crate(crateName);
        plugin.getCrateManager().addCrate(newCrate);
        commandContext.sendMessage(Message.raw("Crate '" + crateName + "' has been created."));
        return CompletableFuture.completedFuture(null);
    }

}

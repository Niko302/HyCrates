package com.reliableplugins.crates.command.sub;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.reliableplugins.crates.ReliableCratesPlugin;
import com.reliableplugins.crates.particle.CrateAnimationType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class CrateParticlesCommand extends AbstractCommand {

    private final ReliableCratesPlugin plugin;

    public CrateParticlesCommand(ReliableCratesPlugin plugin) {
        super("particles", "Displays all possible crate particles/animations");
        this.plugin = plugin;
    }

    @Nullable
    @Override
    protected CompletableFuture<Void> execute(@Nonnull CommandContext ctx) {


        String available = Arrays.stream(CrateAnimationType.values())
                .filter(t -> t != CrateAnimationType.NONE)
                .map(Enum::name)
                .sorted()
                .collect(Collectors.joining(", "));

        ctx.sendMessage(Message.raw("Available crate particles/animations: " + available));

        return CompletableFuture.completedFuture(null);
    }

}

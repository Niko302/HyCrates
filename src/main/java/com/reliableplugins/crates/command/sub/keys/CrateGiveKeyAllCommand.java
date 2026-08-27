package com.reliableplugins.crates.command.sub.keys;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.reliableplugins.crates.ReliableCratesPlugin;
import com.reliableplugins.crates.model.PlayerKeyData;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class CrateGiveKeyAllCommand extends AbstractCommand {

    private final ReliableCratesPlugin plugin;
    private final RequiredArg<String> crateNameArg;
    private final RequiredArg<Integer> amountArg;

    public CrateGiveKeyAllCommand(ReliableCratesPlugin plugin) {
        super("givekeyall", "Give all online players crate keys");
        this.plugin = plugin;

        this.crateNameArg = withRequiredArg("crate", "The name of the crate", ArgTypes.STRING);
        this.amountArg = withRequiredArg("amount", "The number of keys to give", ArgTypes.INTEGER);
    }

    @Override
    protected CompletableFuture<Void> execute(@Nonnull CommandContext commandContext) {
        String crateName = crateNameArg.get(commandContext);
        int amount = amountArg.get(commandContext);

        if (amount <= 0) {
            commandContext.sendMessage(Message.raw("The amount of keys must be greater than 0."));
            return CompletableFuture.completedFuture(null);
        }

        var crateOpt = plugin.getCrateManager().getCrateByName(crateName);
        if (crateOpt.isEmpty()) {
            commandContext.sendMessage(Message.raw("No crate found with the name '" + crateName + "'."));
            return CompletableFuture.completedFuture(null);
        }

        var crate = crateOpt.get();

        List<CompletableFuture<Void>> futures = new ArrayList<>();

        for (PlayerRef playerRef : Universe.get().getPlayers()) {
            Ref<EntityStore> ref = playerRef.getReference();
            Store<EntityStore> store = ref.getStore();

            CompletableFuture<Void> future = new CompletableFuture<>();

            store.getExternalData().getWorld().execute(() -> {
                try {
                    PlayerKeyData keyData = store.ensureAndGetComponent(
                            ref,
                            plugin.getCrateManager().getPlayerKeyDataComponent()
                    );

                    keyData.addKeys(crate.getName(), amount);

                    plugin.getCrateManager().updateKeyCount(
                            playerRef.getUuid(),
                            crate.getName(),
                            keyData.getKeys(crate.getName())
                    );

                    future.complete(null);
                } catch (Throwable t) {
                    future.completeExceptionally(t);
                }
            });

            futures.add(future);
        }

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenRun(() -> commandContext.sendMessage(Message.raw(
                        "Gave " + amount + " key(s) for crate '" + crate.getName() + "' to all online players."
                )));
    }

}
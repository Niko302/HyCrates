package com.reliableplugins.crates.command.sub.keys;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.reliableplugins.crates.ReliableCratesPlugin;
import com.reliableplugins.crates.model.PlayerKeyData;

import javax.annotation.Nonnull;
import java.util.concurrent.CompletableFuture;

public class CrateSetKeyCommand extends AbstractCommand {

    private final ReliableCratesPlugin plugin;
    private final RequiredArg<PlayerRef> playerArg;
    private final RequiredArg<String> crateNameArg;
    private final RequiredArg<Integer> amountArg;

    public CrateSetKeyCommand(ReliableCratesPlugin plugin) {
        super("setkey", "Set the number of crate keys a player has");
        this.plugin = plugin;

        this.playerArg = withRequiredArg("player", "The player to set keys for", ArgTypes.PLAYER_REF);
        this.crateNameArg = withRequiredArg("crate", "The name of the crate", ArgTypes.STRING);
        this.amountArg = withRequiredArg("amount", "The number of keys to set", ArgTypes.INTEGER);
    }

    @Override
    protected CompletableFuture<Void> execute(@Nonnull CommandContext commandContext) {
        PlayerRef playerRef = playerArg.get(commandContext);
        String crateName = crateNameArg.get(commandContext);
        int amount = amountArg.get(commandContext);

        if (amount < 0) {
            commandContext.sendMessage(Message.raw("The amount of keys cannot be negative."));
            return CompletableFuture.completedFuture(null);
        }

        var crateOpt = plugin.getCrateManager().getCrateByName(crateName);
        if (crateOpt.isEmpty()) {
            commandContext.sendMessage(Message.raw("No crate found with the name '" + crateName + "'."));
            return CompletableFuture.completedFuture(null);
        }

        var crate = crateOpt.get();

        Ref<EntityStore> ref = playerRef.getReference();
        Store<EntityStore> store = ref.getStore();

        CompletableFuture<Void> future = new CompletableFuture<>();

        store.getExternalData().getWorld().execute(() -> {
            try {
                PlayerKeyData keyData = store.ensureAndGetComponent(
                        ref,
                        plugin.getCrateManager().getPlayerKeyDataComponent()
                );

                keyData.setKeys(crate.getName(), amount);

                commandContext.sendMessage(Message.raw(
                        "Set " + amount + " keys for crate '" + crate.getName() + "' for " + playerRef.getUsername() + "."
                ));

                future.complete(null);
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });

        return future;
    }

}

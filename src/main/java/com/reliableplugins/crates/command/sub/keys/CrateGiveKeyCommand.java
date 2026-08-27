package com.reliableplugins.crates.command.sub.keys;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.reliableplugins.crates.ReliableCratesPlugin;
import com.reliableplugins.crates.model.PlayerKeyData;

import javax.annotation.Nonnull;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class CrateGiveKeyCommand extends AbstractCommand {

    private final ReliableCratesPlugin plugin;
    private final RequiredArg<String> playerArg;
    private final RequiredArg<String> crateNameArg;
    private final RequiredArg<Integer> amountArg;

    public CrateGiveKeyCommand(ReliableCratesPlugin plugin) {
        super("givekey", "Give a player crate keys");
        this.plugin = plugin;

        this.playerArg = withRequiredArg("player", "The player to give keys to", ArgTypes.STRING);
        this.crateNameArg = withRequiredArg("crate", "The name of the crate", ArgTypes.STRING);
        this.amountArg = withRequiredArg("amount", "The number of keys to give", ArgTypes.INTEGER);
    }

    @Override
    protected CompletableFuture<Void> execute(@Nonnull CommandContext commandContext) {
        String playerName = playerArg.get(commandContext);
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

        // Check if player is online
        Optional<PlayerRef> playerRefOpt = Universe.get().getPlayers().stream()
                .filter(p -> p.getUsername().equals(playerName))
                .findFirst();

        if (playerRefOpt.isPresent()) {
            PlayerRef playerRef = playerRefOpt.get();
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

                    commandContext.sendMessage(Message.raw(
                            "Gave " + amount + " keys for crate '" + crate.getName() + "' to " + playerName + "."
                    ));

                    future.complete(null);
                } catch (Throwable t) {
                    future.completeExceptionally(t);
                }
            });

            return future;
        } else {
            // Player is offline, queue the reward
            plugin.getQueuedRewardsManager().addReward(playerName, crate.getName(), amount);
            commandContext.sendMessage(Message.raw(
                    "Queued " + amount + " keys for crate '" + crate.getName() + "' for " + playerName + " (offline)."
            ));
            return CompletableFuture.completedFuture(null);
        }
    }
}

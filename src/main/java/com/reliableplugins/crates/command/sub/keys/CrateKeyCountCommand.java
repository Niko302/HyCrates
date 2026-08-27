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

public class CrateKeyCountCommand extends AbstractCommand {

    private final ReliableCratesPlugin plugin;
    private final RequiredArg<PlayerRef> playerArg;
    private final RequiredArg<String> crateNameArg;

    public CrateKeyCountCommand(ReliableCratesPlugin plugin) {
        super("keycount", "Check how many keys a player has for a crate");
        this.plugin = plugin;

        this.playerArg = withRequiredArg("player", "The player to check", ArgTypes.PLAYER_REF);
        this.crateNameArg = withRequiredArg("crate", "The crate name", ArgTypes.STRING);
    }

    @Override
    protected CompletableFuture<Void> execute(@Nonnull CommandContext commandContext) {
        PlayerRef playerRef = playerArg.get(commandContext);
        String crateName = crateNameArg.get(commandContext);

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

                int keys = keyData.getKeys(crate.getName());

                commandContext.sendMessage(Message.raw(
                        playerRef.getUsername() + " has " + keys + " key(s) for crate '" + crate.getName() + "'."
                ));

                future.complete(null);
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });

        return future;

    }

}

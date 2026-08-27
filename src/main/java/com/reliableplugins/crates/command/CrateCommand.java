package com.reliableplugins.crates.command;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.reliableplugins.crates.ReliableCratesPlugin;
import com.reliableplugins.crates.command.sub.*;
import com.reliableplugins.crates.command.sub.keys.CrateGiveKeyAllCommand;
import com.reliableplugins.crates.command.sub.keys.CrateGiveKeyCommand;
import com.reliableplugins.crates.command.sub.keys.CrateKeyCountCommand;
import com.reliableplugins.crates.command.sub.keys.CrateSetKeyCommand;

import javax.annotation.Nonnull;
import java.util.concurrent.CompletableFuture;

public class CrateCommand extends AbstractAsyncCommand {

    private final ReliableCratesPlugin plugin;

    public CrateCommand(ReliableCratesPlugin plugin) {
        super("crates", "temp commnd for crates");
        this.plugin = plugin;
        this.addSubCommand(new CrateEditorCommand(plugin));
        this.addSubCommand(new CrateCreateCommand(plugin));
        this.addSubCommand(new CrateDeleteCommand(plugin));
        this.addSubCommand(new CrateReloadCommand(plugin));
        this.addSubCommand(new CrateEditCommand(plugin));
        this.addSubCommand(new CrateSetCommand(plugin));
        this.addSubCommand(new CrateRemoveCommand(plugin));
        this.addSubCommand(new CrateGiveKeyCommand(plugin));
        this.addSubCommand(new CrateGiveKeyAllCommand(plugin));
        this.addSubCommand(new CrateSetKeyCommand(plugin));
        this.addSubCommand(new CrateKeyCountCommand(plugin));
        this.addSubCommand(new CrateParticlesCommand(plugin));

    }

//    @Override
//    protected void execute(@Nonnull CommandContext commandContext, @Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
//        Player player = store.getComponent(ref, Player.getComponentType());
//
//        player.sendMessage(Message.raw("Opening Crate Edit Menu..."));
//        player.getPageManager().openCustomPage(
//                ref, store,
//                new CrateEditUI(playerRef, player, plugin)
//        );

//        player.getPageManager().openCustomPage(
//                ref, store,
//                new CrateEditItemUI(playerRef, player, plugin, new CrateEditUI(playerRef, player, plugin))
//        );

//        player.getPageManager().openCustomPage(
//                ref, store,
//                new CrateOpenUI(playerRef, player, plugin)
//        );

//        player.getPageManager().openCustomPage(
//                ref, store,
//                new CratePreviewUI(playerRef, player, plugin)
//        );

//    }

    @Nonnull
    @Override
    protected CompletableFuture<Void> executeAsync(@Nonnull CommandContext commandContext) {
        commandContext.sendMessage(Message.raw("Usage: /crates <create|delete|set|remove> [args...]"));
        return CompletableFuture.completedFuture(null);
    }
}
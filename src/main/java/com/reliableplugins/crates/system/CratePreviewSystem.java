package com.reliableplugins.crates.system;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.RootDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.DamageBlockEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.reliableplugins.crates.ReliableCratesPlugin;
import com.reliableplugins.crates.model.CrateManager;
import com.reliableplugins.crates.ui.CratePreviewUI;
import com.reliableplugins.crates.util.BlockPosition;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;

public class CratePreviewSystem extends EntityEventSystem<EntityStore, DamageBlockEvent> {

    private final ReliableCratesPlugin plugin;
    private final CrateManager crateManager;

    public CratePreviewSystem(CrateManager crateManager, ReliableCratesPlugin plugin) {
        super(DamageBlockEvent.class);
        this.plugin = plugin;
        this.crateManager = crateManager;
    }

    @Override
    public void handle(
            int index,
            @Nonnull ArchetypeChunk<EntityStore> archetypeChunk,
            @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> commandBuffer,
            @Nonnull DamageBlockEvent event
    ) {

        var entityRef = archetypeChunk.getReferenceTo(index);

        var playerRef = store.getComponent(
                entityRef,
                PlayerRef.getComponentType()
        );

        var player = store.getComponent(
                entityRef,
                Player.getComponentType()
        );

        if (player == null || playerRef == null) {
            return;
        }

        if (player.getWorld() == null) {
            return;
        }

        BlockPosition blockPos = BlockPosition.of(
                event.getTargetBlock(),
                player.getWorld().getName()
        );

        crateManager.getCrateByLocation(blockPos).ifPresent(crate -> {
            event.setCancelled(true);

            var playerReference = playerRef.getReference();
            if (playerReference == null) {
                return;
            }

            player.getPageManager().openCustomPage(
                    playerReference,
                    store,
                    new CratePreviewUI(playerRef, player, plugin, crate)
            );
        });
    }

    @Nullable
    @Override
    public Query<EntityStore> getQuery() {
        return Query.any();
    }

    @NonNullDecl
    public Set<Dependency<EntityStore>> getDependencies() {
        return Collections.singleton(RootDependency.first());
    }

}

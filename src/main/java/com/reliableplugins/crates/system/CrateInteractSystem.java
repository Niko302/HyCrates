package com.reliableplugins.crates.system;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.RootDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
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

public class CrateInteractSystem extends EntityEventSystem<EntityStore, UseBlockEvent.Pre> {

    private final CrateManager crateManager;
    private final ReliableCratesPlugin plugin;

    public CrateInteractSystem(CrateManager crateManager, ReliableCratesPlugin plugin) {
        super(UseBlockEvent.Pre.class);
        this.crateManager = crateManager;
        this.plugin = plugin;
    }

    @Override
    public void handle(
            int index,
            @Nonnull ArchetypeChunk<EntityStore> archetypeChunk,
            @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> commandBuffer,
            @Nonnull UseBlockEvent.Pre event
    ) {

        var entityRef = archetypeChunk.getReferenceTo(index);

        var playerRef = store.getComponent(
                entityRef,
                PlayerRef.getComponentType()
        );

        var player = store.getComponent(
                entityRef,
                com.hypixel.hytale.server.core.entity.entities.Player.getComponentType()
        );

        BlockPosition blockPos = BlockPosition.of(
                event.getTargetBlock(),
                player.getWorld().getName()
        );

        crateManager.getCrateByLocation(blockPos).ifPresent(crate -> {
            event.setCancelled(true);

            // Cancel all block placements (for now)

            assert player != null;
            assert playerRef != null;
            player.getPageManager().openCustomPage(
                    Objects.requireNonNull(playerRef.getReference()), store,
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
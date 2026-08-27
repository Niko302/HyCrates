package com.reliableplugins.crates.system;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.spatial.SpatialResource;
import com.hypixel.hytale.component.system.tick.DelayedEntitySystem;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.EntityModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.reliableplugins.crates.model.Crate;
import com.reliableplugins.crates.model.CrateManager;
import com.reliableplugins.crates.particle.CrateAnimation;
import com.reliableplugins.crates.particle.ParticleSettings;
import com.reliableplugins.crates.util.BlockPosition;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

public class CrateParticleSystem extends DelayedEntitySystem<EntityStore> {

    private static final double MAX_DISTANCE_SQ = 64 * 64;

    private double time = 0.0;

    private final CrateManager crateManager;

    public CrateParticleSystem(CrateManager crateManager) {
        super(0.25f);
        this.crateManager = crateManager;
    }

    @Override
    public void tick(float delta, int index,
                     ArchetypeChunk<EntityStore> chunk,
                     Store<EntityStore> store,
                     CommandBuffer<EntityStore> commandBuffer) {

        time += delta;

        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        if (!ref.isValid()) return;

        PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
        Player player = store.getComponent(ref, Player.getComponentType());
        if (playerRef == null || player == null) return;

        Vector3d playerPos = playerRef.getTransform().getPosition();
        String worldName = player.getWorld().getName();

        SpatialResource<Ref<EntityStore>, EntityStore> spatial =
                store.getResource(EntityModule.get().getPlayerSpatialResourceType());

        List<Ref<EntityStore>> viewers = new ArrayList<>();
        spatial.getSpatialStructure().collect(playerPos, 75, viewers);

        for (Crate crate : crateManager.getCrates().values()) {
            for (BlockPosition bp : crate.getPositions()) {

                if (!worldName.equals(bp.getWorld())) continue;

                Vector3d base = new Vector3d(
                        bp.getX() + 0.5,
                        bp.getY() + 1.05,
                        bp.getZ() + 0.5
                );

                if (base.distanceSquared(playerPos) > MAX_DISTANCE_SQ) continue;

                ParticleSettings ps = crate.getParticleSettings();
                if (ps == null || !ps.isEnabled()) continue;

                CrateAnimation anim = ps.getOrCreateAnimation();
                if (anim == null) continue;

                Vector3d offset = ps.getPositionOffset();
                Vector3d renderBase = new Vector3d(
                        base.x + offset.x,
                        base.y + offset.y,
                        base.z + offset.z
                );

                anim.render(store, viewers, renderBase, time, playerRef);
            }
        }
    }

    @Override
    public Query<EntityStore> getQuery() {
        return PlayerRef.getComponentType();
    }

}
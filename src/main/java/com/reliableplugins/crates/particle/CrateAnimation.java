package com.reliableplugins.crates.particle;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.List;

public interface CrateAnimation {

    void render(
            Store<EntityStore> store,
            List<Ref<EntityStore>> viewers,
            Vector3d basePos,
            double time,
            PlayerRef camera
    );

}

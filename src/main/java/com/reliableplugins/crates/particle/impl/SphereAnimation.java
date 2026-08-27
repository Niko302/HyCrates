package com.reliableplugins.crates.particle.impl;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.ParticleUtil;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.protocol.Color;
import com.reliableplugins.crates.particle.CrateAnimation;
import org.joml.Vector3d;

import java.util.List;

public class SphereAnimation implements CrateAnimation {

    private final Color color ;

    public SphereAnimation(Color color) {
        this.color = color;
    }

    @Override
    public void render(
            Store<EntityStore> store,
            List<Ref<EntityStore>> viewers,
            Vector3d base,
            double time,
            PlayerRef camera
    ) {

        int rings = 3;
        int points = 18;
        double radius = 1.1;
        double spinSpeed = 1.4;

        for (int ring = 0; ring < rings; ring++) {

            // each ring is a tilted CIRCLE (not oval)
            double tilt = (Math.PI * 2 / rings) * ring;
            double spin = time * spinSpeed + ring;

            for (int i = 0; i < points; i++) {

                double a = spin + (Math.PI * 2 * i / points);

                // PERFECT CIRCLE
                Vector3d p = new Vector3d(
                        Math.cos(a) * radius,
                        (Math.sin(a) * radius),
                        0
                );

                // rotate the plane of the circle in 3D
                p.rotateX((float) tilt);
                p.rotateY((float) (time * 0.6));

                p.add(base.x, base.y - 0.25, base.z);

                ParticleUtil.spawnParticleEffect(
                        "Crate_Sphere_Streak",
                        p,
                        0f, 0f, 0f,
                        1.5f,
                        color,
                        viewers,
                        store
                );
            }
        }
    }
}
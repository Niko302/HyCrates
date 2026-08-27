package com.reliableplugins.crates.particle.impl;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.Color;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.ParticleUtil;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.reliableplugins.crates.particle.CrateAnimation;
import org.joml.Vector3d;

import java.util.List;

public class OrbitRingsAnimation implements CrateAnimation {

    private final Color color;

    public OrbitRingsAnimation(Color color) {
        this.color = color;
    }

    @Override
    public void render(Store<EntityStore> store,
                       List<Ref<EntityStore>> viewers,
                       Vector3d base,
                       double t,
                       PlayerRef camera) {

        double radius = 0.95;
        int points = 6;
        double orbitSpeed = 2.5;

        double bounceSpeed = 1.5;
        double bounceHeight = 0.5;

        double phase = hashPhase(base);

        for (int ring = 0; ring < 2; ring++) {

            double dir = ring == 0 ? 1 : -1;

            double bouncePhase = t * bounceSpeed + ring * Math.PI * 0.5;
            double bounce = Math.sin(bouncePhase) * bounceHeight;
            double bounceVel = Math.cos(bouncePhase);

            float pitch = (float) (bounceVel * 18.0);

            for (int i = 0; i < points; i++) {

                double a = (i / (double) points) * Math.PI * 2;
                a += t * orbitSpeed * dir + phase;

                double x = base.x + Math.cos(a) * radius;
                double z = base.z + Math.sin(a) * radius;

                double y = base.y - 0.25 + bounce;

                float roll = (float) (Math.sin(bouncePhase + a) * 6.0);

                ParticleUtil.spawnParticleEffect(
                        "Crate_Orbit_Ring",
                        new Vector3d(x, y, z),
                        (float) Math.toDegrees(a),
                        pitch,
                        roll,
                        1.5f,
                        color,
                        viewers,
                        store
                );
            }
        }
    }


    private double hashPhase(Vector3d base) {
        long h = 1469598103934665603L;
        h ^= Double.doubleToLongBits(base.x); h *= 1099511628211L;
        h ^= Double.doubleToLongBits(base.y); h *= 1099511628211L;
        h ^= Double.doubleToLongBits(base.z); h *= 1099511628211L;
        return ((h & 0xFFFF) / (double) 0xFFFF) * Math.PI * 2;
    }
}

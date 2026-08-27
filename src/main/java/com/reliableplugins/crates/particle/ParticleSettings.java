package com.reliableplugins.crates.particle;

import com.hypixel.hytale.protocol.Color;
import org.joml.Vector3d;

public class ParticleSettings {

    // Gson-friendly (no finals, no-args ctor, setters)
    private boolean enabled = false; // default: NO animations/particles
    private CrateAnimationType animationType = CrateAnimationType.NONE;

    // optional: particle asset/effect id used by animations (can be ignored per animation if desired)
    private String effectId = null;

    private Vector3d positionOffset = new Vector3d(0, 0, 0);
    private Color color = new Color((byte) 255, (byte) 255, (byte) 255);
    private float scale = 1.5f;

    private transient CrateAnimation cachedAnimation;

    // Required for Gson
    public ParticleSettings() {}

    public static ParticleSettings disabledDefault() {
        return new ParticleSettings(); // stays disabled + NONE
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public CrateAnimationType getAnimationType() {
        return animationType != null ? animationType : CrateAnimationType.NONE;
    }

    public void setAnimationType(CrateAnimationType animationType) {
        this.animationType = animationType;
    }

    public String getEffectId() {
        return effectId;
    }

    public void setEffectId(String effectId) {
        this.effectId = effectId;
    }

    public Vector3d getPositionOffset() {
        return positionOffset != null ? positionOffset : new Vector3d(0, 0, 0);
    }

    public void setPositionOffset(Vector3d positionOffset) {
        this.positionOffset = positionOffset;
    }

    public Color getColor() {
        return color != null ? color : new Color((byte) 255, (byte) 255, (byte) 255);
    }

    public void setColor(Color color) {
        this.color = color;
    }

    public float getScale() {
        return scale;
    }

    public void setScale(float scale) {
        this.scale = scale;
    }

    public CrateAnimation getOrCreateAnimation() {
        if (cachedAnimation == null) {
            cachedAnimation = animationType.create(this);
        }
        return cachedAnimation;
    }

    public void resetAnimation() {
        cachedAnimation = null;
    }

}

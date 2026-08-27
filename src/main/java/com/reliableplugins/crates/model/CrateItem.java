package com.reliableplugins.crates.model;

import java.util.ArrayList;
import java.util.List;

public class CrateItem {

    // IMPORTANT: do NOT serialize crate reference (prevents circular JSON)
    private transient Crate crate;

    private String name;
    private String itemId;
    private int amount;
    private float chance;
    private List<String> tooltip;
    private List<String> commands;
    private List<String> blacklistedPermissions;
    private float min, max;

    // NOTE: crate-level particle settings are now supported via Crate#particleSettings.
    // If you later want per-reward animations, add a separate optional settings object here.

    // Required for Gson
    public CrateItem() {
        this.tooltip = new ArrayList<>();
        this.commands = new ArrayList<>();
        this.blacklistedPermissions = new ArrayList<>();
        this.amount = 1;
        this.chance = 0.0f;
        this.min = 0.0f;
        this.max = 0.0f;
    }

    public CrateItem(Crate crate, String name, String itemId, int amount, float chance, List<String> tooltip, List<String> commands) {
        this.crate = crate;
        this.name = name;
        this.itemId = itemId;
        this.amount = amount;
        this.chance = chance;
        this.tooltip = tooltip != null ? tooltip : new ArrayList<>();
        this.commands = commands != null ? commands : new ArrayList<>();
        this.min = 0.0f;
        this.max = 0.0f;
    }

    public Crate getCrate() {
        return crate;
    }

    public void setCrate(Crate crate) {
        this.crate = crate;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getItemId() {
        return itemId;
    }

    public void setItemId(String itemId) {
        this.itemId = itemId;
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = amount;
    }

    public float getChance() {
        return chance;
    }

    public void setChance(float chance) {
        this.chance = chance;
    }

    public List<String> getTooltip() {
        if (tooltip == null) tooltip = new ArrayList<>();
        return tooltip;
    }

    public void setTooltip(List<String> tooltip) {
        this.tooltip = tooltip;
    }

    public List<String> getCommands() {
        if (commands == null) commands = new ArrayList<>();
        return commands;
    }

    public void setCommands(List<String> commands) {
        this.commands = commands;
    }

    public List<String> getBlacklistedPermissions() {
        return blacklistedPermissions;
    }

    public float getMin() {
        return min;
    }

    public void setMin(float min) {
        this.min = min;
    }

    public float getMax() {
        return max;
    }

    public void setMax(float max) {
        this.max = max;
    }
}

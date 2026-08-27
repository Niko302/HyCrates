package com.reliableplugins.crates.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.hypixel.hytale.server.core.Message;
import com.reliableplugins.crates.model.Crate;
import com.reliableplugins.crates.model.CrateItem;
import com.reliableplugins.crates.util.TinyMsg;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

// config.json
public class CrateConfig {

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    private Messages messages = new Messages();
    private Tooltips tooltips = new Tooltips();
    private Animation animation = new Animation();
    private CratesText cratesText = new CratesText();

    public Messages getMessages() {
        return messages;
    }

    public Tooltips getTooltips() {
        return tooltips;
    }

    public Animation getAnimation() {
        return animation;
    }

    public CratesText getCratesText() {
        return cratesText;
    }

    /* ---------------- CONFIG SECTIONS ---------------- */

    public static class Messages {
        public String crateOpenMessage = "<gold>You have opened a crate!</gold>";
        public String crateKeyGiven = "<gold>You have received a crate key!</gold>";
        public String notEnoughKeys = "<red>You do not have enough crate keys!</red>";
        public String inventoryFull = "<red>Your inventory is full! Please clear some space and try again.</red>";
        public String winningItem = "<gold>You have won: {item} x{amount}!</gold>";
    }

    public static class Tooltips {

        public boolean enabled = true;

        // Line-based tooltip (MUCH better for configs)
        public List<String> itemTooltip = List.of(
                "<bold>{reward}</bold>",
                "",
                "<gray>Item:</gray> {itemId}",
                "<gray>Amount:</gray> x{amount}",
                "<gray>Chance:</gray> <{chanceColor}>{chance}</{chanceColor}>",
                "<gray>Crate:</gray> {crate}"
        );

        public boolean colorByChanceTier = true;
    }

    public static class Animation {

        public boolean enabled = true;
        public boolean showRewardNames = true;
        public boolean showNameOnlyOnWinner = false;

        public int itemGenerationCount = 30;
        public int centerOffset = 3;
        public int itemShifts = 50;
        public int schedulerTickMs = 50;

        public String rollSound = "SFX_Coins_Walk";
        public String winSound = "SFX_Coins_Land";
        public int rollSoundEvery = 1;

        public List<DelayStage> waitTickPerProgress = List.of(
                new DelayStage(0.00, 1),
                new DelayStage(0.66, 2),
                new DelayStage(0.80, 4),
                new DelayStage(0.90, 6),
                new DelayStage(0.97, 12)
        );
    }

    public static class DelayStage {
        public double progress;
        public int waitTicks;

        public DelayStage() {
        }

        public DelayStage(double progress, int waitTicks) {
            this.progress = progress;
            this.waitTicks = waitTicks;
        }
    }

    public static class CratesText {
        public String physicalKeyCountLabel = "Physical key count: {count} (requires {required})";
        public String virtualKeyCountLabel = "Key count: {count}";
        public String openButtonText = "OPEN";
        public String closeButtonText = "CLOSE";
        public String cratePreviewTitle = "Crate Preview";
        public String openingCrateTitle = "Opening {crate}";
    }

    /* ---------------- TOOLTIP BUILDER ---------------- */

    public Message formatItemTooltip(Crate crate, CrateItem item) {
        if (tooltips == null || !tooltips.enabled) {
            return TinyMsg.parse(item.getName());
        }

        List<String> lines = tooltips.itemTooltip;
        if (lines == null || lines.isEmpty()) {
            return TinyMsg.parse(item.getName());
        }

        float chance = Math.max(0.0f, item.getChance());

        String chanceText = String.format(Locale.ENGLISH, "%.2f%%", chance);
        String chanceColor = tooltips.colorByChanceTier
                ? colorChance(chance)
                : "white";

        String joined = String.join("\n", lines);

        String resolved = joined
                .replace("{reward}", item.getName())
                .replace("{itemId}", item.getItemId())
                .replace("{amount}", String.valueOf(item.getAmount()))
                .replace("{chance}", chanceText)
                .replace("{chanceColor}", chanceColor)
                .replace("{crate}", crate != null ? crate.getName() : "unknown");

        return TinyMsg.parse(resolved);
    }

    private static String safe(String s, String def) {
        if (s == null) return def;
        s = s.trim();
        return s.isEmpty() ? def : s;
    }

    private static String colorChance(float chance) {
        if (chance >= 50.0f) return "green";
        if (chance >= 20.0f) return "yellow";
        if (chance >= 5.0f) return "gold";
        if (chance >= 1.0f) return "red";
        return "dark_red";
    }

    /* ---------------- LOAD / SAVE ---------------- */

    public static CrateConfig loadOrCreate(Path path) {
        try {
            CrateConfig defaults = new CrateConfig();

            if (!Files.exists(path)) {
                save(path, defaults);
                return defaults;
            }

            String json = Files.readString(path);
            CrateConfig loaded = GSON.fromJson(json, CrateConfig.class);

            merge(defaults, loaded);
            save(path, loaded);

            return loaded;

        } catch (IOException e) {
            throw new RuntimeException("Failed to load or create CrateConfig", e);
        }
    }

    public static void save(Path path, CrateConfig config) {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(config));
        } catch (IOException e) {
            throw new RuntimeException("Failed to save CrateConfig", e);
        }
    }

    /* ---------------- MERGE DEFAULTS ---------------- */

    private static void merge(Object defaults, Object target) {
        try {
            for (Field field : defaults.getClass().getDeclaredFields()) {

                int mods = field.getModifiers();

                // 🚨 critical fix
                if (Modifier.isStatic(mods) || Modifier.isFinal(mods) || field.isSynthetic()) {
                    continue;
                }

                field.setAccessible(true);

                Object defaultValue = field.get(defaults);
                Object currentValue = field.get(target);

                if (currentValue == null) {
                    field.set(target, defaultValue);
                } else if (!isPrimitive(field.getType())) {
                    merge(defaultValue, currentValue);
                }
            }
        } catch (IllegalAccessException e) {
            throw new RuntimeException("Failed to merge config defaults", e);
        }
    }

    private static boolean isPrimitive(Class<?> type) {
        return type.isPrimitive()
                || type == String.class
                || Number.class.isAssignableFrom(type)
                || type == Boolean.class
                || type.isEnum()
                || List.class.isAssignableFrom(type);
    }
}

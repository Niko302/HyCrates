package com.reliableplugins.crates.model;

import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.console.ConsoleSender;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.reliableplugins.crates.particle.ParticleSettings;
import com.reliableplugins.crates.util.BlockPosition;

import java.util.*;

public class Crate {

    private String name;
    private String crateTitle;
    private Set<BlockPosition> positions = new HashSet<>();
    private float totalPercent;
    private List<CrateItem> items = new ArrayList<>();

    private String physicalKeyId; // Optional physical key item ID
    private Integer physicalKeyCount; // Optional physical key required count

    // not serialized
    private transient final Random random = new Random();

    // New: optional crate idle particle/animation settings (serialized)
    private ParticleSettings particleSettings;

    public Crate() {
        this.positions = new HashSet<>();
        this.items = new ArrayList<>();
        this.totalPercent = 0.0f;
        this.crateTitle = "";
        this.name = "";
        this.physicalKeyId = null;
        this.physicalKeyCount = null;
        this.particleSettings = ParticleSettings.disabledDefault(); // default: no animations
    }

    public Crate(String name) {
        this.name = name;
        this.crateTitle = name;
        this.totalPercent = 0.0f;
        this.positions = new HashSet<>();
        this.items = new ArrayList<>();
        this.physicalKeyId = null;
        this.physicalKeyCount = null;
        this.particleSettings = ParticleSettings.disabledDefault(); // default: no animations
        ensureDefaultItems();
        rebuildChanceTable();
    }

    public String getName() {
        return name;
    }

    public String getCrateTitle() {
        return crateTitle;
    }

    public void setCrateTitle(String crateTitle) {
        this.crateTitle = crateTitle;
    }

    public Set<BlockPosition> getPositions() {
        if (positions == null) positions = new HashSet<>();
        return positions;
    }

    public void addPosition(BlockPosition position) {
        getPositions().add(position);
    }

    public void removePosition(BlockPosition position) {
        getPositions().remove(position);
    }

    public boolean hasPosition(BlockPosition position) {
        return getPositions().contains(position);
    }

    public float getTotalPercent() {
        return totalPercent;
    }

    public void setTotalPercent(float totalPercent) {
        this.totalPercent = totalPercent;
    }

    public List<CrateItem> getItems() {
        if (items == null) items = new ArrayList<>();
        return items;
    }

    public void setItems(List<CrateItem> items) {
        this.items = (items != null ? items : new ArrayList<>());
    }

    /**
     * Adds example items ONLY if crate has no items.
     */
    public void ensureDefaultItems() {
        if (!getItems().isEmpty()) return;

        addExampleItem("Tool_Pickaxe_Crude");
        addExampleItem("Tool_Hatchet_Adamantite");
        addExampleItem("Tool_Trap_Bait");
        addExampleItem("Tool_Growth_Potion");
        addExampleItem("Weapon_Spear_Onyxium");
        addExampleItem("Weapon_Longsword_Adamantite");
        addExampleItem("Weapon_Longsword_Thorium");
        addExampleItem("Weapon_Longsword_Cobalt");
        addExampleItem("Rock_Gem_Emerald");

        // default chance if you want (otherwise everything is 0.0)
        // set all to equal weight for now:
        for (CrateItem item : getItems()) {
            item.setChance(10.0f);
        }

        rebuildChanceTable();
    }

    private void addExampleItem(String itemId) {
        CrateItem item = new CrateItem(
                null,
                itemId,
                itemId,
                1,
                0.0f,
                List.of(),
                List.of(
                "give {player} " + itemId + " --quantity={amount}"
                )
        );

        getItems().add(item);
    }

    /**
     * Rebuilds min/max ranges for each crate item.
     * You MUST call this any time chances change or items change.
     */
    public void rebuildChanceTable() {
        float current = 0.0f;

        for (CrateItem item : getItems()) {
            if (item == null) continue;

            float chance = Math.max(0.0f, item.getChance());

            item.setMin(current);
            current += chance;
            item.setMax(current);
        }

        this.totalPercent = current;
    }

    private boolean isItemAllowed(Player player, CrateItem item) {
        if (item == null) return false;

        var blacklist = item.getBlacklistedPermissions();
        if (blacklist == null || blacklist.isEmpty()) {
            return true;
        }

        // If player has ANY blacklisted permission → block item
        return blacklist.stream()
                .noneMatch(permission -> player.getPlayerRef().hasPermission(permission));
    }


    /**
     * Weighted random crate item selection.
     */
    public CrateItem rollRandomItem(Player player) {
        rebuildChanceTable();

        if (getItems().isEmpty()) return null;

        // Filter items player is allowed to get
        List<CrateItem> allowedItems = getItems().stream()
                .filter(item -> isItemAllowed(player, item))
                .toList();

        // If everything is blocked, fail safely
        if (allowedItems.isEmpty()) {
            return null; // or fallback item
        }

        // Recalculate total percent ONLY for allowed items
        float allowedTotal = 0f;
        for (CrateItem item : allowedItems) {
            allowedTotal += (item.getMax() - item.getMin());
        }

        // Uniform fallback
        if (allowedTotal <= 0f) {
            return allowedItems.get(random.nextInt(allowedItems.size()));
        }

        float r = random.nextFloat() * allowedTotal;
        float cursor = 0f;

        for (CrateItem item : allowedItems) {
            float weight = item.getMax() - item.getMin();
            if (r >= cursor && r < cursor + weight) {
                return item;
            }
            cursor += weight;
        }

        return allowedItems.get(allowedItems.size() - 1); // final safety fallback
    }

    public void giveReward(Player player, CrateItem crateItem) {
        player.getWorld().execute(() -> {

            Deque<String> queue = new ArrayDeque<>();
            String playerName = player.getPlayerRef().getUsername().toLowerCase();

            for (String command : crateItem.getCommands()) {
                String parsedCommand = command
                        .replace("{player}", playerName)
                        .replace("{crate}", this.name)
                        .replace("{amount}", String.valueOf(crateItem.getAmount()));

                queue.add(parsedCommand);
            }

            CommandManager.get().handleCommands(ConsoleSender.INSTANCE, queue);
        });
    }

    public Optional<String> getPhysicalKeyId() {
        return Optional.ofNullable(physicalKeyId);
    }

    public void setPhysicalKeyId(String physicalKeyId) {
        this.physicalKeyId = physicalKeyId;
    }

    public Optional<Integer> getPhysicalKeyCount() {
        return Optional.ofNullable(physicalKeyCount).or(() -> getPhysicalKeyId().isPresent() ? Optional.of(1) : Optional.empty());
    }

    public void setPhysicalKeyCount(Integer physicalKeyCount) {
        this.physicalKeyCount = physicalKeyCount;
    }

    public ParticleSettings getParticleSettings() {
        if (particleSettings == null) particleSettings = ParticleSettings.disabledDefault();
        return particleSettings;
    }

    public void setParticleSettings(ParticleSettings particleSettings) {
        this.particleSettings = (particleSettings != null ? particleSettings : ParticleSettings.disabledDefault());
    }

}


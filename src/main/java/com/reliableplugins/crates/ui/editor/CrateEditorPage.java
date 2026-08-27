package com.reliableplugins.crates.ui.editor;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.Color;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.DropdownEntryInfo;
import com.hypixel.hytale.server.core.ui.LocalizableString;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.reliableplugins.crates.ReliableCratesPlugin;
import com.reliableplugins.crates.model.Crate;
import com.reliableplugins.crates.model.CrateItem;
import com.reliableplugins.crates.particle.CrateAnimationType;
import com.reliableplugins.crates.particle.ParticleSettings;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.util.*;

public class CrateEditorPage extends InteractiveCustomUIPage<CrateEditorPage.EventPayload> {

    /* ===================== UI FILES ===================== */

    private static final String PAGE_LAYOUT = "Pages/ReliableCrates/CrateEditorPage.ui";
    private static final String CRATE_ENTRY_LAYOUT = "Pages/ReliableCrates/CrateListEntry.ui";
    private static final String ITEM_ENTRY_LAYOUT = "Pages/ReliableCrates/NewCrateEditItemEntry.ui";
    private static final String ITEM_EDITOR_LAYOUT = "Pages/ReliableCrates/CrateEditorItemEditor.ui";

    /* ===================== ACTIONS ===================== */

    private static final String ACTION_SELECT_CRATE = "SelectCrate";
    private static final String ACTION_EDIT_ITEM = "EditItem";
    private static final String ACTION_DELETE_ITEM = "DeleteItem";
    private static final String ACTION_ADD_COMMAND = "AddCommand";
    private static final String ACTION_DELETE_COMMAND = "DeleteCommand";
    private static final String ACTION_SAVE_ITEM = "SaveItem";

    private static final String ACTION_ADD_ITEM = "AddItem";
    private static final String ACTION_SET_KEY = "SetKey";
    private static final String ACTION_UNSET_KEY = "UnsetKey";

    // Particle actions
    private static final String ACTION_SAVE_PARTICLES = "SaveParticles";

    /* ===================== EVENT KEYS ===================== */

    private static final String KEY_ACTION = "Action";
    private static final String KEY_CRATEID = "CrateId";
    private static final String KEY_INDEX = "Index";

    private static final String KEY_ITEM_ID_SEARCH = "@ItemIdSearch";
    private static final String KEY_ITEM_ID_SELECTED = "@ItemIdSelected";
    private static final String KEY_REWARD_NAME = "@RewardName";
    private static final String KEY_AMOUNT = "@Amount";
    private static final String KEY_CHANCE = "@Chance";
    private static final String KEY_COMMAND_VALUE = "@CommandValue";

    private static final String KEY_KEY_SEARCH = "@KeySearch";
    private static final String KEY_KEY_SELECTED = "@KeySelected";
    private static final String KEY_KEY_AMOUNT = "@KeyAmount";

    // Particle event keys
    private static final String KEY_PARTICLE_ENABLED = "@ParticleEnabled";
    private static final String KEY_PARTICLE_TYPE = "@ParticleType";
    private static final String KEY_PARTICLE_SCALE = "@ParticleScale";
    private static final String KEY_PARTICLE_COLOR = "@ParticleColor";
    private static final String KEY_PARTICLE_OFFSET_X = "@ParticleOffsetX";
    private static final String KEY_PARTICLE_OFFSET_Y = "@ParticleOffsetY";
    private static final String KEY_PARTICLE_OFFSET_Z = "@ParticleOffsetZ";

    /* ===================== COLORS ===================== */

    private static final String BG_NORMAL = "#141d27";
    private static final String BG_SELECTED = "#2f6b4f";
    private static final String OUTLINE_SELECTED = "#6bff9a";

    private static final String ITEM_BG_NORMAL = "#1a2230";
    private static final String ITEM_BG_SELECTED = "#3a3314";
    private static final String ITEM_OUTLINE = "#e6c96a";

    private static final String OUTLINE_NONE = "#00000000";

    /* ===================== STATE ===================== */

    private final ReliableCratesPlugin plugin;

    private String selectedCrateId;
    private Integer selectedItemIndex;

    // editor cache
    private String cachedItemId = "";
    private String cachedRewardName = "";
    private int cachedAmount = 1;
    private int cachedChance = 0; // chance * 10
    private String cachedItemIdSearch = "";
    private String cachedSelectedItemId = "";

    // physical key cache
    private String cachedKeySearch = "";
    private String cachedSelectedKeyId = "";
    private int cachedKeyAmount = 1;
    // add-item cache
    private String cachedAddItemSearch = "";
    private String cachedAddItemSelected = "";

    private final List<String> cachedCommands = new ArrayList<>();

    // particle settings cache
    private boolean cachedParticleEnabled = false;
    private CrateAnimationType cachedParticleType = CrateAnimationType.NONE;
    private int cachedParticleScale = 15; // scale * 10 (so 1.5 = 15)
    private String cachedParticleColorHex = "#ffffff"; // store as hex string
    private int cachedParticleOffsetX = 0; // offset * 10
    private int cachedParticleOffsetY = 0;
    private int cachedParticleOffsetZ = 0;

    public CrateEditorPage(PlayerRef playerRef, ReliableCratesPlugin plugin) {
        super(playerRef, CustomPageLifetime.CanDismiss, EventPayload.CODEC);
        this.plugin = plugin;
    }

    /* ===================== BUILD ===================== */

    @Override
    public void build(
            @Nonnull Ref<EntityStore> ref,
            @Nonnull UICommandBuilder ui,
            @Nonnull UIEventBuilder events,
            @Nonnull Store<EntityStore> store
    ) {
        ui.append(PAGE_LAYOUT);
        buildCrateList(ui, events);
        rebuildCenter(ui, events);

        // ===== PARTICLE SETTINGS EVENTS =====
        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ParticleEnabledCheckbox",
                EventData.of(KEY_PARTICLE_ENABLED, "#ParticleEnabledCheckbox.Value"),
                false
        );

        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ParticleTypeDropdown",
                EventData.of(KEY_PARTICLE_TYPE, "#ParticleTypeDropdown.Value"),
                false
        );

        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ParticleScaleSlider",
                EventData.of(KEY_PARTICLE_SCALE, "#ParticleScaleSlider.Value"),
                false
        );

        // NOTE: ColorPickerDropdownBox doesn't support ValueChanged, so we read it on save
        // Removed: #ParticleColorPicker ValueChanged binding

        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ParticleOffsetXInput",
                EventData.of(KEY_PARTICLE_OFFSET_X, "#ParticleOffsetXInput.Value"),
                false
        );

        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ParticleOffsetYInput",
                EventData.of(KEY_PARTICLE_OFFSET_Y, "#ParticleOffsetYInput.Value"),
                false
        );

        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ParticleOffsetZInput",
                EventData.of(KEY_PARTICLE_OFFSET_Z, "#ParticleOffsetZInput.Value"),
                false
        );

        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#SaveParticlesButton",
                EventData.of(KEY_ACTION, ACTION_SAVE_PARTICLES)
                        .append(KEY_PARTICLE_COLOR, "#ParticleColorPicker.Color"),
                false
        );

        // ===== PHYSICAL KEY EVENTS =====
        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#KeySearchInput",
                EventData.of(KEY_KEY_SEARCH, "#KeySearchInput.Value"),
                false
        );

        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#KeySelectDropdown",
                EventData.of(KEY_KEY_SELECTED, "#KeySelectDropdown.Value"),
                false
        );

        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#KeyCountInput",
                EventData.of(KEY_KEY_AMOUNT, "#KeyCountInput.Value"),
                false
        );

        // ===== ADD ITEM BAR EVENTS =====
        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ItemSearchInput",
                EventData.of("@AddItemSearch", "#ItemSearchInput.Value"),
                false
        );

        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ItemSelectDropdown",
                EventData.of("@AddItemSelected", "#ItemSelectDropdown.Value"),
                false
        );

        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#AddButton",
                EventData.of(KEY_ACTION, ACTION_ADD_ITEM),
                false
        );

        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#SetKeyButton",
                EventData.of(KEY_ACTION, ACTION_SET_KEY),
                false
        );

        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#UnsetKeyButton",
                EventData.of(KEY_ACTION, ACTION_UNSET_KEY),
                false
        );

    }

    /* ===================== EVENT HANDLING ===================== */

    @Override
    public void handleDataEvent(
            @Nonnull Ref<EntityStore> ref,
            @Nonnull Store<EntityStore> store,
            @Nonnull EventPayload data
    ) {
        if (data == null) return;

        UICommandBuilder ui = new UICommandBuilder();
        UIEventBuilder events = new UIEventBuilder();

        /* ===== LIVE COMMAND UPDATES ===== */
        if (data.commandValue != null && data.index != null) {
            int idx = parseIndex(data.index);
            if (idx >= 0 && idx < cachedCommands.size()) {
                cachedCommands.set(idx, data.commandValue);
            }
        }

        boolean rebuildDropdown = false;
        boolean rebuildKeyDropdown = false;
        boolean rebuildAddDropdown = false;

        /* ===================== LIVE FIELD UPDATES ===================== */

        // ===== PARTICLE SETTINGS LIVE =====
        if (data.particleEnabled != null) {
            cachedParticleEnabled = data.particleEnabled;
        }
        if (data.particleType != null) {
            try {
                cachedParticleType = CrateAnimationType.valueOf(data.particleType);
            } catch (IllegalArgumentException ignored) {
                cachedParticleType = CrateAnimationType.NONE;
            }
        }
        if (data.particleScale != null) {
            cachedParticleScale = clamp(data.particleScale, 1, 100);
            ui.set("#ParticleScaleSlider.Value", cachedParticleScale);
            ui.set("#ParticleScaleLabel.Text", formatScale(cachedParticleScale));
        }
        // Color is read on save action, not live
        if (data.particleOffsetX != null) {
            cachedParticleOffsetX = data.particleOffsetX;
        }
        if (data.particleOffsetY != null) {
            cachedParticleOffsetY = data.particleOffsetY;
        }
        if (data.particleOffsetZ != null) {
            cachedParticleOffsetZ = data.particleOffsetZ;
        }

        // ===== PHYSICAL KEY LIVE =====
        if (data.keySearch != null) {
            cachedKeySearch = data.keySearch;
            rebuildKeyDropdown = true;
        }
        if (data.keySelected != null) {
            cachedSelectedKeyId = data.keySelected;
        }
        if (data.keyAmount != null) {
            cachedKeyAmount = Math.max(1, data.keyAmount);
        }

        // ===== ADD ITEM LIVE =====
        if (data.addItemSearch != null) {
            cachedAddItemSearch = data.addItemSearch;
            rebuildAddDropdown = true;
        }
        if (data.addItemSelected != null) {
            cachedAddItemSelected = data.addItemSelected;
        }

        // ===== ITEM EDITOR LIVE =====
        if (data.itemIdSearch != null) {
            cachedItemIdSearch = data.itemIdSearch;
            rebuildDropdown = true;
        }
        if (data.itemIdSelected != null) {
            cachedSelectedItemId = data.itemIdSelected;
            cachedItemId = cachedSelectedItemId;

            // update preview immediately (only if editor is visible)
            ui.set("#ItemEditorContent #ItemPreviewIcon.ItemId", cachedItemId);
        }
        if (data.rewardName != null) {
            cachedRewardName = data.rewardName;
        }
        if (data.amount != null) {
            cachedAmount = clamp(data.amount, 1, 100);
            ui.set("#ItemEditorContent #AmountSlider.Value", cachedAmount);
            ui.set("#ItemEditorContent #AmountValueLabel.Text", String.valueOf(cachedAmount));
        }
        if (data.chance != null) {
            cachedChance = clamp(data.chance, 0, 1000);
            ui.set("#ItemEditorContent #ChanceSlider.Value", cachedChance);
            ui.set("#ItemEditorContent #ChanceValueLabel.Text", formatChance(cachedChance));
        }

        /* ===================== EARLY RETURNS (ORDER MATTERS) ===================== */
        // IMPORTANT: key dropdown rebuild MUST happen before `action == null` return
        if (rebuildDropdown) {
            buildItemIdDropdown(ui);
            sendUpdate(ui, events, false);
            return;
        }

        if (rebuildKeyDropdown) {
            buildKeyDropdown(ui);
            sendUpdate(ui, events, false);
            return;
        }

        if (rebuildAddDropdown) {
            buildAddItemDropdown(ui);
            sendUpdate(ui, events, false);
            return;
        }

        // typing / value changes without action
        if (data.action == null) {
            sendUpdate(ui, events, false);
            return;
        }

        /* ===================== ACTIONS ===================== */
        switch (data.action) {

            case ACTION_SELECT_CRATE -> {
                selectedCrateId = data.crateId;
                selectedItemIndex = null;

                cachedCommands.clear();
                cachedItemId = "";
                cachedRewardName = "";
                cachedAmount = 1;
                cachedChance = 0;
                cachedItemIdSearch = "";
                cachedSelectedItemId = "";

                // reset key + add-item bars to a clean state
                cachedKeySearch = "";
                cachedSelectedKeyId = "";
                cachedKeyAmount = 1;

                cachedAddItemSearch = "";
                cachedAddItemSelected = "";

                // load particle settings from crate
                loadParticleSettingsFromCrate();

                buildCrateList(ui, events);
                rebuildCenter(ui, events);

                // seed dropdowns so they aren't empty on first open
                buildKeyDropdown(ui);
                buildAddItemDropdown(ui);
                buildParticleTypeDropdown(ui);
            }

            case ACTION_SAVE_PARTICLES -> {
                Crate crate = getSelectedCrate();
                if (crate == null) break;

                // Read color from event data (captured when save button pressed)
                String colorHex = data.particleColor;
                if (colorHex != null && !colorHex.isEmpty()) {
                    cachedParticleColorHex = colorHex;
                }

                ParticleSettings settings = crate.getParticleSettings();
                settings.setEnabled(cachedParticleEnabled);
                settings.setAnimationType(cachedParticleType);
                settings.setScale(cachedParticleScale / 10.0f);
                settings.setColor(hexToColor(cachedParticleColorHex));
                settings.setPositionOffset(new Vector3d(
                        cachedParticleOffsetX / 10.0,
                        cachedParticleOffsetY / 10.0,
                        cachedParticleOffsetZ / 10.0
                ));

                crate.setParticleSettings(settings);
                crate.getParticleSettings().resetAnimation();
                plugin.getCrateManager().saveCrates();
            }

            case ACTION_ADD_ITEM -> {
                Crate crate = getSelectedCrate();
                if (crate == null) break;
                if (cachedAddItemSelected == null || cachedAddItemSelected.isEmpty()) break;

                CrateItem item = new CrateItem();
                item.setItemId(cachedAddItemSelected);
                item.setName(cachedAddItemSelected);
                item.setAmount(1);
                item.setChance(100f);
                item.setCommands(List.of(
                        "give {player} " + cachedAddItemSelected + " --quantity={amount}"
                ));

                crate.getItems().add(item);
                plugin.getCrateManager().saveCrates();

                selectedItemIndex = crate.getItems().size() - 1;
                rebuildCenter(ui, events);
            }

            case ACTION_SET_KEY -> {
                Crate crate = getSelectedCrate();
                if (crate == null) break;
                if (cachedSelectedKeyId == null || cachedSelectedKeyId.isEmpty()) break;

                crate.setPhysicalKeyId(cachedSelectedKeyId);
                crate.setPhysicalKeyCount(cachedKeyAmount);

                plugin.getCrateManager().saveCrates();

                ui.set("#PhysicalKeyLabel.Text",
                        "PHYSICAL KEY: " + cachedSelectedKeyId + " x" + cachedKeyAmount);
            }

            case ACTION_UNSET_KEY -> {
                Crate crate = getSelectedCrate();
                if (crate == null) break;

                crate.setPhysicalKeyId(null);
                crate.setPhysicalKeyCount(0);

                plugin.getCrateManager().saveCrates();

                ui.set("#PhysicalKeyLabel.Text", "PHYSICAL KEY: Disabled");
            }

            case ACTION_EDIT_ITEM -> {
                selectedItemIndex = parseIndex(data.index);
                rebuildCenter(ui, events);
            }

            case ACTION_DELETE_ITEM -> {
                Crate crate = getSelectedCrate();
                if (crate != null && selectedItemIndex != null
                        && selectedItemIndex >= 0
                        && selectedItemIndex < crate.getItems().size()) {

                    crate.getItems().remove((int) selectedItemIndex);
                    plugin.getCrateManager().saveCrates();
                }

                selectedItemIndex = null;
                rebuildCenter(ui, events);
            }

            case ACTION_ADD_COMMAND -> {
                cachedCommands.add("");
                rebuildCommandList(ui, events);
            }

            case ACTION_DELETE_COMMAND -> {
                int idx = parseIndex(data.index);
                if (idx >= 0 && idx < cachedCommands.size()) {
                    cachedCommands.remove(idx);
                }
                rebuildCommandList(ui, events);
            }

            case ACTION_SAVE_ITEM -> {
                Crate crate = getSelectedCrate();
                if (crate == null || selectedItemIndex == null) break;
                if (selectedItemIndex < 0 || selectedItemIndex >= crate.getItems().size()) break;

                CrateItem item = crate.getItems().get(selectedItemIndex);

                item.setItemId(cachedItemId);
                item.setName(cachedRewardName);
                item.setAmount(cachedAmount);
                item.setChance(cachedChance / 10f);
                item.setCommands(new ArrayList<>(cachedCommands));

                plugin.getCrateManager().saveCrates();
            }
        }

        sendUpdate(ui, events, false);
    }

    private void loadParticleSettingsFromCrate() {
        Crate crate = getSelectedCrate();
        if (crate == null) {
            cachedParticleEnabled = false;
            cachedParticleType = CrateAnimationType.NONE;
            cachedParticleScale = 15;
            cachedParticleColorHex = "#ffffff";
            cachedParticleOffsetX = 0;
            cachedParticleOffsetY = 0;
            cachedParticleOffsetZ = 0;
            return;
        }

        ParticleSettings settings = crate.getParticleSettings();
        cachedParticleEnabled = settings.isEnabled();
        cachedParticleType = settings.getAnimationType();
        cachedParticleScale = (int) (settings.getScale() * 10);
        cachedParticleColorHex = colorToHex(settings.getColor());
        cachedParticleOffsetX = (int) (settings.getPositionOffset().x * 10);
        cachedParticleOffsetY = (int) (settings.getPositionOffset().y * 10);
        cachedParticleOffsetZ = (int) (settings.getPositionOffset().z * 10);
    }

    private void buildParticleTypeDropdown(UICommandBuilder ui) {
        List<DropdownEntryInfo> entries = new ArrayList<>();
        for (CrateAnimationType type : CrateAnimationType.values()) {
            entries.add(new DropdownEntryInfo(
                    LocalizableString.fromString(type.name()),
                    type.name()
            ));
        }

        ui.set("#ParticleTypeDropdown.Entries", entries);
        ui.set("#ParticleTypeDropdown.Value", cachedParticleType.name());
    }

    private void buildParticleSettingsUI(UICommandBuilder ui) {
        ui.set("#ParticleEnabledCheckbox.Value", cachedParticleEnabled);

        buildParticleTypeDropdown(ui);

        ui.set("#ParticleScaleSlider.Min", 1);
        ui.set("#ParticleScaleSlider.Max", 100);
        ui.set("#ParticleScaleSlider.Step", 1);
        ui.set("#ParticleScaleSlider.Value", cachedParticleScale);
        ui.set("#ParticleScaleLabel.Text", formatScale(cachedParticleScale));

        ui.set("#ParticleColorPicker.Color", cachedParticleColorHex);

        ui.set("#ParticleOffsetXInput.Value", cachedParticleOffsetX);
        ui.set("#ParticleOffsetYInput.Value", cachedParticleOffsetY);
        ui.set("#ParticleOffsetZInput.Value", cachedParticleOffsetZ);
    }

    private static String formatScale(int v) {
        return String.format(Locale.ENGLISH, "%.1f", v / 10.0);
    }

    private void buildKeyDropdown(UICommandBuilder ui) {
        List<String> allItemIds = getAllItemIds();

        String query = cachedKeySearch == null ? "" : cachedKeySearch.trim().toLowerCase(Locale.ENGLISH);

        List<String> filtered = new ArrayList<>();
        for (String id : allItemIds) {
            if (id == null) continue;
            String lower = id.toLowerCase(Locale.ENGLISH);
            if (query.isEmpty() || lower.contains(query)) {
                filtered.add(id);
            }
        }

        filtered.sort(String.CASE_INSENSITIVE_ORDER);

        if (filtered.isEmpty()) {
            ui.set("#KeySelectDropdown.Entries",
                    List.of(new DropdownEntryInfo(LocalizableString.fromString("(No results)"), "")));
            cachedSelectedKeyId = "";
            ui.set("#KeySelectDropdown.Value", "");
            return;
        }

        if (cachedSelectedKeyId == null || cachedSelectedKeyId.trim().isEmpty()
                || !containsIgnoreCase(filtered, cachedSelectedKeyId)) {
            cachedSelectedKeyId = filtered.get(0);
        }

        List<DropdownEntryInfo> entries = new ArrayList<>(filtered.size());
        for (String id : filtered) {
            entries.add(new DropdownEntryInfo(LocalizableString.fromString(id), id));
        }

        ui.set("#KeySelectDropdown.Entries", entries);
        ui.set("#KeySelectDropdown.Value", cachedSelectedKeyId);
        ui.set("#KeySearchInput.Value", cachedKeySearch == null ? "" : cachedKeySearch);
    }

    private void buildAddItemDropdown(UICommandBuilder ui) {
        List<String> allItemIds = getAllItemIds();

        String query = cachedAddItemSearch == null ? "" : cachedAddItemSearch.trim().toLowerCase(Locale.ENGLISH);

        List<String> filtered = new ArrayList<>();
        for (String id : allItemIds) {
            if (id == null) continue;
            String lower = id.toLowerCase(Locale.ENGLISH);
            if (query.isEmpty() || lower.contains(query)) {
                filtered.add(id);
            }
        }

        filtered.sort(String.CASE_INSENSITIVE_ORDER);

        if (filtered.isEmpty()) {
            ui.set("#ItemSelectDropdown.Entries",
                    List.of(new DropdownEntryInfo(LocalizableString.fromString("(No results)"), "")));
            cachedAddItemSelected = "";
            ui.set("#ItemSelectDropdown.Value", "");
            return;
        }

        if (cachedAddItemSelected == null || cachedAddItemSelected.trim().isEmpty()
                || !containsIgnoreCase(filtered, cachedAddItemSelected)) {
            cachedAddItemSelected = filtered.get(0);
        }

        List<DropdownEntryInfo> entries = new ArrayList<>(filtered.size());
        for (String id : filtered) {
            entries.add(new DropdownEntryInfo(LocalizableString.fromString(id), id));
        }

        ui.set("#ItemSelectDropdown.Entries", entries);
        ui.set("#ItemSelectDropdown.Value", cachedAddItemSelected);
        ui.set("#ItemSearchInput.Value", cachedAddItemSearch == null ? "" : cachedAddItemSearch);
    }

    /* ===================== LEFT COLUMN ===================== */

    private void buildCrateList(UICommandBuilder ui, UIEventBuilder events) {
        ui.clear("#CrateList");

        List<Map.Entry<String, Crate>> crates =
                new ArrayList<>(plugin.getCrateManager().getCrates().entrySet());

        for (int i = 0; i < crates.size(); i++) {
            Map.Entry<String, Crate> entry = crates.get(i);
            String crateId = entry.getKey();

            ui.append("#CrateList", CRATE_ENTRY_LAYOUT);

            String base = "#CrateList[" + i + "]";
            String frame = base + " #Frame";

            ui.set(base + " #CrateName.Text", entry.getValue().getName());

            boolean selected = Objects.equals(crateId, selectedCrateId);

            ui.set(frame + ".Background", selected ? BG_SELECTED : BG_NORMAL);
            ui.set(frame + ".OutlineColor", selected ? OUTLINE_SELECTED : OUTLINE_NONE);
            ui.set(frame + ".OutlineSize", 2);

            events.addEventBinding(
                    CustomUIEventBindingType.Activating,
                    base + " #SelectButton",
                    EventData.of(KEY_ACTION, ACTION_SELECT_CRATE)
                            .append(KEY_CRATEID, crateId),
                    false
            );
        }
    }

    /* ===================== CENTER + RIGHT ===================== */

    private void rebuildCenter(UICommandBuilder ui, UIEventBuilder events) {
        ui.clear("#ItemGrid");

        Crate crate = getSelectedCrate();
        if (crate == null) {
            ui.set("#ItemEditorScroll.Visible", false);
            ui.set("#DeleteItemBar.Visible", false);
            ui.set("#ParticleSettingsPanel.Visible", false);
            return;
        }

        // Show and populate particle settings
        ui.set("#ParticleSettingsPanel.Visible", true);
        loadParticleSettingsFromCrate();
        buildParticleSettingsUI(ui);

        buildItemGrid(ui, events, crate);

        boolean hasSelection = selectedItemIndex != null
                && selectedItemIndex >= 0
                && selectedItemIndex < crate.getItems().size();

        if (hasSelection) {
            ui.set("#ItemEditorScroll.Visible", true);
            ui.set("#DeleteItemBar.Visible", true);
            buildItemEditor(ui, events, crate, selectedItemIndex);
        } else {
            ui.set("#ItemEditorScroll.Visible", false);
            ui.set("#DeleteItemBar.Visible", false);
        }
    }

    private void buildItemGrid(UICommandBuilder ui, UIEventBuilder events, Crate crate) {
        final int ITEMS_PER_ROW = 5;
        int row = -1;

        for (int i = 0; i < crate.getItems().size(); i++) {

            if (i % ITEMS_PER_ROW == 0) {
                row++;
                ui.appendInline("#ItemGrid",
                        "Group { LayoutMode: Left; Anchor: (Height: 104); Padding: (Left: 6, Bottom: 6); }");
            }

            ui.append("#ItemGrid[" + row + "]", ITEM_ENTRY_LAYOUT);

            String base = "#ItemGrid[" + row + "][" + (i % ITEMS_PER_ROW) + "]";
            String frame = base + " #Frame";

            CrateItem item = crate.getItems().get(i);

            ui.set(base + " #Icon.ItemId", item.getItemId());
            ui.set(base + " #RewardNameLabel.Text", item.getName());

            boolean selected = Objects.equals(selectedItemIndex, i);

            ui.set(frame + ".Background", selected ? ITEM_BG_SELECTED : ITEM_BG_NORMAL);
            ui.set(frame + ".OutlineColor", selected ? ITEM_OUTLINE : OUTLINE_NONE);
            ui.set(frame + ".OutlineSize", 2);

            events.addEventBinding(
                    CustomUIEventBindingType.Activating,
                    base + " #SelectButton",
                    EventData.of(KEY_ACTION, ACTION_EDIT_ITEM)
                            .append(KEY_INDEX, String.valueOf(i)),
                    false
            );
        }
    }

    /* ===================== ITEM EDITOR ===================== */

    private void buildItemEditor(UICommandBuilder ui, UIEventBuilder events, Crate crate, int index) {
        ui.clear("#ItemEditorContent");
        ui.append("#ItemEditorContent", ITEM_EDITOR_LAYOUT);

        CrateItem item = crate.getItems().get(index);

        cachedItemId = item.getItemId() != null ? item.getItemId() : "";
        cachedRewardName = item.getName() != null ? item.getName() : "";
        cachedAmount = item.getAmount();
        cachedChance = (int) (item.getChance() * 10.0f);

        // keep dropdown stable
        cachedSelectedItemId = cachedItemId;

        cachedCommands.clear();
        if (item.getCommands() != null) {
            cachedCommands.addAll(item.getCommands());
        }

        // populate visible fields
        ui.set("#ItemEditorContent #ItemPreviewIcon.ItemId", cachedItemId);
        ui.set("#ItemEditorContent #RewardNameInput.Value", cachedRewardName);

        // sliders config (like old working UI)
        ui.set("#ItemEditorContent #AmountSlider.Min", 1);
        ui.set("#ItemEditorContent #AmountSlider.Max", 100);
        ui.set("#ItemEditorContent #AmountSlider.Step", 1);
        ui.set("#ItemEditorContent #AmountSlider.Value", cachedAmount);
        ui.set("#ItemEditorContent #AmountValueLabel.Text", String.valueOf(cachedAmount));

        ui.set("#ItemEditorContent #ChanceSlider.Min", 0);
        ui.set("#ItemEditorContent #ChanceSlider.Max", 1000);
        ui.set("#ItemEditorContent #ChanceSlider.Step", 1);
        ui.set("#ItemEditorContent #ChanceSlider.Value", cachedChance);
        ui.set("#ItemEditorContent #ChanceValueLabel.Text", formatChance(cachedChance));

        // dropdown build
        buildItemIdDropdown(ui);

        // commands
        rebuildCommandList(ui, events);

        /* ===== EVENT BINDINGS ===== */

        // item search typing
        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ItemEditorContent #ItemIdSearchInput",
                EventData.of(KEY_ITEM_ID_SEARCH, "#ItemEditorContent #ItemIdSearchInput.Value"),
                false
        );

        // dropdown selection
        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ItemEditorContent #ItemIdDropdown",
                EventData.of(KEY_ITEM_ID_SELECTED, "#ItemEditorContent #ItemIdDropdown.Value"),
                false
        );

        // reward name typing
        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ItemEditorContent #RewardNameInput",
                EventData.of(KEY_REWARD_NAME, "#ItemEditorContent #RewardNameInput.Value"),
                false
        );

        // sliders
        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ItemEditorContent #AmountSlider",
                EventData.of(KEY_AMOUNT, "#ItemEditorContent #AmountSlider.Value"),
                false
        );

        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ItemEditorContent #ChanceSlider",
                EventData.of(KEY_CHANCE, "#ItemEditorContent #ChanceSlider.Value"),
                false
        );

        // add command
        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#ItemEditorContent #AddCommandButton",
                EventData.of(KEY_ACTION, ACTION_ADD_COMMAND),
                false
        );

        // save item
        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#ItemEditorContent #SaveItemButton",
                EventData.of(KEY_ACTION, ACTION_SAVE_ITEM),
                false
        );

        // delete item (fixed bottom bar)
        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#DeleteItemButton",
                EventData.of(KEY_ACTION, ACTION_DELETE_ITEM),
                false
        );
    }

    private void rebuildCommandList(UICommandBuilder ui, UIEventBuilder events) {
        final String list = "#CommandList";

        ui.clear(list);

        if (cachedCommands.isEmpty()) {
            ui.appendInline(list,
                    "Label { Text: \"(No commands added)\"; Style: (FontSize: 11, TextColor: #9fb3c8); }");
            return;
        }

        for (int i = 0; i < cachedCommands.size(); i++) {
            ui.appendInline(list, """
                Group {
                  LayoutMode: Top;

                  Group {
                    LayoutMode: Left;
                    Anchor: (Height: 34);

                    Group {
                      FlexWeight: 1;
                      Anchor: (Height: 34);
                      Background: (Color: #1b2a3a(0.95));
                      Padding: (Left: 8, Right: 8, Top: 6, Bottom: 6);

                      TextField #CommandInput {
                        FlexWeight: 1;
                        Value: "%s";
                        Style: (FontSize: 11, TextColor: #ffffff);
                      }
                    }

                    Group { Anchor: (Width: 5); }

                    Button #DeleteBtn {
                      Anchor: (Width: 28, Height: 34);
                      Background: (Color: #6b2f2f(0.95));
                      LayoutMode: Center;

                      Label {
                        Text: "X";
                        Style: (
                          FontSize: 12,
                          RenderBold: true,
                          TextColor: #ffb2b2,
                          HorizontalAlignment: Center,
                          VerticalAlignment: Center
                        );
                      }
                    }
                  }

                  Group { Anchor: (Height: 6); }
                }
                """.formatted(escapeUi(cachedCommands.get(i))));

            events.addEventBinding(
                    CustomUIEventBindingType.ValueChanged,
                    "#CommandList[" + i + "] #CommandInput",
                    EventData.of(KEY_COMMAND_VALUE,
                                    "#CommandList[" + i + "] #CommandInput.Value")
                            .append(KEY_INDEX, String.valueOf(i)),
                    false
            );

            events.addEventBinding(
                    CustomUIEventBindingType.Activating,
                    "#CommandList[" + i + "] #DeleteBtn",
                    EventData.of(KEY_ACTION, ACTION_DELETE_COMMAND)
                            .append(KEY_INDEX, String.valueOf(i)),
                    false
            );
        }
    }

    /* ===================== ITEM ID DROPDOWN ===================== */

    private void buildItemIdDropdown(UICommandBuilder ui) {
        List<String> allItemIds = getAllItemIds();

        String query = cachedItemIdSearch == null ? "" : cachedItemIdSearch.trim().toLowerCase(Locale.ENGLISH);

        List<String> filtered = new ArrayList<>();
        for (String id : allItemIds) {
            if (id == null) continue;

            String lower = id.toLowerCase(Locale.ENGLISH);
            if (query.isEmpty() || lower.contains(query)) {
                filtered.add(id);
            }
        }

        filtered.sort(String.CASE_INSENSITIVE_ORDER);

        if (filtered.isEmpty()) {
            ui.set("#ItemEditorContent #ItemIdDropdown.Entries",
                    List.of(new DropdownEntryInfo(LocalizableString.fromString("(No results)"), "")));
            cachedSelectedItemId = "";
            ui.set("#ItemEditorContent #ItemIdDropdown.Value", "");
            return;
        }

        if (cachedSelectedItemId == null || cachedSelectedItemId.trim().isEmpty()
                || !containsIgnoreCase(filtered, cachedSelectedItemId)) {
            cachedSelectedItemId = filtered.get(0);
        }

        List<DropdownEntryInfo> entries = new ArrayList<>(filtered.size());
        for (String id : filtered) {
            entries.add(new DropdownEntryInfo(LocalizableString.fromString(id), id));
        }

        ui.set("#ItemEditorContent #ItemIdDropdown.Entries", entries);
        ui.set("#ItemEditorContent #ItemIdDropdown.Value", cachedSelectedItemId);

        // keep search box value stable too
        ui.set("#ItemEditorContent #ItemIdSearchInput.Value", cachedItemIdSearch == null ? "" : cachedItemIdSearch);
    }

    private static boolean containsIgnoreCase(List<String> list, String value) {
        for (String s : list) {
            if (s != null && s.equalsIgnoreCase(value)) return true;
        }
        return false;
    }

    private List<String> getAllItemIds() {
        Map<String, Item> itemsMap = ReliableCratesPlugin.ITEMS;
        if (itemsMap == null || itemsMap.isEmpty()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(itemsMap.keySet());
    }

    /* ===================== HELPERS ===================== */

    private static String colorToHex(Color color) {
        if (color == null) return "#ffffff";
        int r = color.red & 0xFF;
        int g = color.green & 0xFF;
        int b = color.blue & 0xFF;
        return String.format("#%02x%02x%02x", r, g, b);
    }

    private static Color hexToColor(String hex) {
        if (hex == null || hex.isEmpty()) {
            return new Color((byte) 255, (byte) 255, (byte) 255);
        }
        try {
            String clean = hex.startsWith("#") ? hex.substring(1) : hex;
            if (clean.length() < 6) {
                return new Color((byte) 255, (byte) 255, (byte) 255);
            }
            int r = Integer.parseInt(clean.substring(0, 2), 16);
            int g = Integer.parseInt(clean.substring(2, 4), 16);
            int b = Integer.parseInt(clean.substring(4, 6), 16);
            return new Color((byte) r, (byte) g, (byte) b);
        } catch (Exception e) {
            return new Color((byte) 255, (byte) 255, (byte) 255);
        }
    }

    private static int parseIndex(String s) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return -1;
        }
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static String escapeUi(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String formatChance(int v) {
        return String.format(Locale.ENGLISH, "%.1f%%", v / 10.0);
    }

    private Crate getSelectedCrate() {
        return selectedCrateId == null
                ? null
                : plugin.getCrateManager().getCrates().get(selectedCrateId);
    }

    /* ===================== PAYLOAD ===================== */

    public static class EventPayload {
        public String action;
        public String crateId;
        public String index;

        public String itemIdSearch;
        public String itemIdSelected;
        public String rewardName;
        public Integer amount;
        public Integer chance;
        public String commandValue;

        public String keySearch;
        public String keySelected;
        public Integer keyAmount;
        public String addItemSearch;
        public String addItemSelected;

        // Particle settings
        public Boolean particleEnabled;
        public String particleType;
        public Integer particleScale;
        public String particleColor; // Changed from Color to String (hex)
        public Integer particleOffsetX;
        public Integer particleOffsetY;
        public Integer particleOffsetZ;

        public static final BuilderCodec<EventPayload> CODEC =
                BuilderCodec.builder(EventPayload.class, EventPayload::new)
                        .addField(new KeyedCodec<>("Action", Codec.STRING),
                                (d, v) -> d.action = v, d -> d.action)
                        .addField(new KeyedCodec<>("CrateId", Codec.STRING),
                                (d, v) -> d.crateId = v, d -> d.crateId)
                        .addField(new KeyedCodec<>("Index", Codec.STRING),
                                (d, v) -> d.index = v, d -> d.index)
                        .addField(new KeyedCodec<>("@CommandValue", Codec.STRING),
                                (d, v) -> d.commandValue = v, d -> d.commandValue)
                        .addField(new KeyedCodec<>("@ItemIdSearch", Codec.STRING),
                                (d, v) -> d.itemIdSearch = v, d -> d.itemIdSearch)
                        .addField(new KeyedCodec<>("@ItemIdSelected", Codec.STRING),
                                (d, v) -> d.itemIdSelected = v, d -> d.itemIdSelected)
                        .addField(new KeyedCodec<>("@RewardName", Codec.STRING),
                                (d, v) -> d.rewardName = v, d -> d.rewardName)
                        .addField(new KeyedCodec<>("@Amount", Codec.INTEGER),
                                (d, v) -> d.amount = v, d -> d.amount)
                        .addField(new KeyedCodec<>("@Chance", Codec.INTEGER),
                                (d, v) -> d.chance = v, d -> d.chance)
                        .addField(new KeyedCodec<>("@KeySearch", Codec.STRING),
                                (d, v) -> d.keySearch = v, d -> d.keySearch)
                        .addField(new KeyedCodec<>("@KeySelected", Codec.STRING),
                                (d, v) -> d.keySelected = v, d -> d.keySelected)
                        .addField(new KeyedCodec<>("@KeyAmount", Codec.INTEGER),
                                (d, v) -> d.keyAmount = v, d -> d.keyAmount)
                        .addField(new KeyedCodec<>("@AddItemSearch", Codec.STRING),
                                (d, v) -> d.addItemSearch = v, d -> d.addItemSearch)
                        .addField(new KeyedCodec<>("@AddItemSelected", Codec.STRING),
                                (d, v) -> d.addItemSelected = v, d -> d.addItemSelected)

                        // Particle settings
                        .addField(new KeyedCodec<>("@ParticleEnabled", Codec.BOOLEAN),
                                (d, v) -> d.particleEnabled = v, d -> d.particleEnabled)
                        .addField(new KeyedCodec<>("@ParticleType", Codec.STRING),
                                (d, v) -> d.particleType = v, d -> d.particleType)
                        .addField(new KeyedCodec<>("@ParticleScale", Codec.INTEGER),
                                (d, v) -> d.particleScale = v, d -> d.particleScale)
                        .addField(new KeyedCodec<>("@ParticleColor", Codec.STRING),  // Changed to STRING
                                (d, v) -> d.particleColor = v, d -> d.particleColor)
                        .addField(new KeyedCodec<>("@ParticleOffsetX", Codec.INTEGER),
                                (d, v) -> d.particleOffsetX = v, d -> d.particleOffsetX)
                        .addField(new KeyedCodec<>("@ParticleOffsetY", Codec.INTEGER),
                                (d, v) -> d.particleOffsetY = v, d -> d.particleOffsetY)
                        .addField(new KeyedCodec<>("@ParticleOffsetZ", Codec.INTEGER),
                                (d, v) -> d.particleOffsetZ = v, d -> d.particleOffsetZ)

                        .build();
    }
}